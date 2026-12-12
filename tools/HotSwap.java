import com.sun.jdi.Bootstrap;
import com.sun.jdi.ReferenceType;
import com.sun.jdi.VirtualMachine;
import com.sun.jdi.connect.AttachingConnector;
import com.sun.jdi.connect.Connector;
import com.sun.jdi.event.ClassPrepareEvent;
import com.sun.jdi.event.Event;
import com.sun.jdi.event.EventSet;
import com.sun.jdi.event.VMDeathEvent;
import com.sun.jdi.event.VMDisconnectEvent;
import com.sun.jdi.request.ClassPrepareRequest;
import com.sun.jdi.request.EventRequest;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

public class HotSwap {
	static final String PREFIX = "br.com.crowrvo.loki.";
	static final int JDWP = 5005, CONTROL = 5006;

	static VirtualMachine vm;
	static Path classes;
	static final Map<String, byte[]> running = new ConcurrentHashMap<>();

	public static void main(String[] args) throws Exception {
		if (args.length < 2) {
			System.err.println("usage: java tools/HotSwap.java <modsDir> <classesDir>");
			System.exit(2);
		}
		classes = Path.of(args[1]);
		File jar = loadedJar(new File(args[0]));
		readJar(jar);
		try {
			vm = attach();
		} catch (IOException e) {
			System.out.println("no game listening for JDWP on 127.0.0.1:" + JDWP + " (" + e.getMessage() + ")");
			System.exit(1);
		}
		System.out.printf("attached to %s (%s), baseline %s, %d classes%n",
				vm.name(), vm.version(), jar.getName(), running.size());

		ClassPrepareRequest prepare = vm.eventRequestManager().createClassPrepareRequest();
		prepare.addClassFilter(PREFIX + "*");
		prepare.setSuspendPolicy(EventRequest.SUSPEND_EVENT_THREAD);
		prepare.enable();

		ServerSocket control = new ServerSocket(CONTROL, 4, InetAddress.getLoopbackAddress());
		Thread server = new Thread(() -> serve(control), "control");
		server.setDaemon(true);
		server.start();

		events();
		control.close();
		System.out.println("game closed");
	}

	static File loadedJar(File mods) {
		File[] jars = mods.listFiles((d, n) -> n.matches("loki-.*\\.jar"));
		if (jars == null || jars.length == 0) throw new IllegalStateException("no loki jar in " + mods);
		return Arrays.stream(jars).min(Comparator.comparing(File::getName)).orElseThrow();
	}

	static void readJar(File jar) throws IOException {
		try (ZipFile zip = new ZipFile(jar)) {
			for (var e : zip.stream().toList()) {
				String n = e.getName();
				if (!n.endsWith(".class")) continue;
				try (var in = zip.getInputStream(e)) {
					running.put(n.substring(0, n.length() - 6).replace('/', '.'), in.readAllBytes());
				}
			}
		}
	}

	static VirtualMachine attach() throws Exception {
		AttachingConnector socket = Bootstrap.virtualMachineManager().attachingConnectors().stream()
				.filter(c -> c.name().equals("com.sun.jdi.SocketAttach")).findFirst().orElseThrow();
		Map<String, Connector.Argument> a = socket.defaultArguments();
		a.get("hostname").setValue("127.0.0.1");
		a.get("port").setValue(String.valueOf(JDWP));
		return socket.attach(a);
	}

	static void events() throws InterruptedException {
		while (true) {
			EventSet set = vm.eventQueue().remove();
			for (Event e : set) {
				if (e instanceof VMDisconnectEvent || e instanceof VMDeathEvent) return;
				if (e instanceof ClassPrepareEvent p) onLoad(p.referenceType());
			}
			set.resume();
		}
	}

	static synchronized void onLoad(ReferenceType type) {
		byte[] fresh = compiled(type.name());
		if (fresh == null || Arrays.equals(fresh, running.get(type.name()))) return;
		try {
			vm.redefineClasses(Map.of(type, fresh));
			running.put(type.name(), fresh);
			System.out.println("loaded new " + type.name());
		} catch (Throwable t) {
			System.out.println("stale " + type.name() + ": " + reason(t));
		}
	}

	static void serve(ServerSocket control) {
		while (!control.isClosed()) {
			try (Socket s = control.accept(); var out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8)) {
				String report = push();
				System.out.print(report);
				out.print(report);
			} catch (IOException ignored) {
			}
		}
	}

	static synchronized String push() {
		StringWriter sw = new StringWriter();
		PrintWriter out = new PrintWriter(sw);
		Map<ReferenceType, byte[]> batch = new LinkedHashMap<>();
		Map<ReferenceType, String> names = new HashMap<>();
		List<String> pending = new ArrayList<>(), added = new ArrayList<>(), mixins = new ArrayList<>();

		try (Stream<Path> files = Files.walk(classes)) {
			for (Path f : files.filter(p -> p.toString().endsWith(".class")).toList()) {
				String rel = classes.relativize(f).toString().replace(File.separatorChar, '/');
				String name = rel.substring(0, rel.length() - 6).replace('/', '.');
				byte[] bytes = Files.readAllBytes(f);
				byte[] old = running.get(name);
				if (Arrays.equals(bytes, old)) continue;
				if (name.contains(".mixin.")) mixins.add(name);
				else if (old == null) added.add(name);
				else {
					List<ReferenceType> loaded = vm.classesByName(name);
					if (loaded.isEmpty()) pending.add(name);
					for (ReferenceType t : loaded) {
						batch.put(t, bytes);
						names.put(t, name);
					}
				}
			}
		} catch (IOException e) {
			return "error reading classes: " + e + "\n";
		}

		int swapped = 0;
		try {
			vm.redefineClasses(batch);
			swapped = batch.size();
			batch.forEach((t, b) -> running.put(names.get(t), b));
		} catch (Throwable all) {
			for (var e : batch.entrySet()) {
				try {
					vm.redefineClasses(Map.of(e.getKey(), e.getValue()));
					running.put(names.get(e.getKey()), e.getValue());
					swapped++;
				} catch (Throwable t) {
					out.println("REJECTED " + names.get(e.getKey()) + ": " + reason(t));
				}
			}
		}

		out.printf("hotswap: %d class(es) swapped%n", swapped);
		if (!pending.isEmpty()) out.println("not loaded yet, will swap on load: " + pending.size());
		for (String n : added) out.println("NEW CLASS (restart needed): " + n);
		for (String n : mixins) out.println("MIXIN CHANGED (restart needed): " + n);
		return sw.toString();
	}

	static byte[] compiled(String name) {
		Path f = classes.resolve(name.replace('.', '/') + ".class");
		try {
			return Files.exists(f) ? Files.readAllBytes(f) : null;
		} catch (IOException e) {
			return null;
		}
	}

	static String reason(Throwable t) {
		String m = t.getMessage();
		return t.getClass().getSimpleName() + (m == null ? "" : " " + m);
	}
}

