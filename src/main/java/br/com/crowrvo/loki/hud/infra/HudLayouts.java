package br.com.crowrvo.loki.hud.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.domain.HudLayout;
import br.com.crowrvo.loki.hud.domain.HudLayout.Pos;
import br.com.crowrvo.loki.shared.skyblock.MenusConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public final class HudLayouts {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type POSITIONS = new TypeToken<LinkedHashMap<String, Pos>>() {}.getType();
	private static final List<String> BUILT_IN = List.of("default", "compact", "classic");
	private static final int COMPACT_BELOW = 930;
	private static final int LAYOUT_VERSION = 15;
	private static final Map<String, Map<String, Pos>> builtIn = new LinkedHashMap<>();
	private static final Map<HudElement, int[]> drawn = new EnumMap<>(HudElement.class);

	public static Pos pos(HudElement e) {
		Pos p = LokiClient.CONFIG.hud.layout.positions.get(e.name());
		if (p == null) p = preset("default").get(e.name());
		return p != null ? p : new Pos();
	}

	public static float scale(HudElement e) {
		return HudLayout.scale(pos(e));
	}

	public static int[] place(HudElement e, int w, int h, int sw, int sh) {
		float s = scale(e);
		int[] xy = HudLayout.place(pos(e), Math.round(w * s), Math.round(h * s), sw, sh);
		drawn.put(e, new int[]{xy[0], xy[1], w, h});
		return xy;
	}

	public static int[] box(HudElement e, int sw, int sh) {
		int[] b = drawn.get(e);
		float s = scale(e);
		int w = Math.round((b != null ? b[2] : e.width) * s), h = Math.round((b != null ? b[3] : e.height) * s);
		int[] xy = HudLayout.place(pos(e), w, h, sw, sh);
		return new int[]{xy[0], xy[1], w, h};
	}

	public static void move(HudElement e, Pos p) {
		LokiClient.CONFIG.hud.layout.positions.put(e.name(), p);
	}

	public static int bottomLeftTop(int sw, int sh) {
		int top = 0;
		for (var e : drawn.entrySet()) {
			int[] b = e.getValue();
			if (e.getKey() != HudElement.CHARACTER && b[0] < sw / 3 && b[1] > sh / 2) top = Math.max(top, sh - b[1]);
		}
		return top;
	}

	public static void forget(HudElement e) {
		drawn.remove(e);
	}

	public static List<String> presets() {
		List<String> out = new ArrayList<>(BUILT_IN);
		Path dir = userDir();
		if (Files.isDirectory(dir)) {
			try (Stream<Path> files = Files.list(dir)) {
				files.map(f -> f.getFileName().toString()).filter(n -> n.endsWith(".json"))
						.map(n -> n.substring(0, n.length() - 5)).filter(n -> !out.contains(n)).sorted().forEach(out::add);
			} catch (IOException e) {
				LOG.warn("Could not list HUD presets", e);
			}
		}
		return out;
	}

	public static boolean isBuiltIn(String name) {
		return BUILT_IN.contains(name);
	}

	public static Map<String, Pos> preset(String name) {
		if (isBuiltIn(name)) return builtIn.computeIfAbsent(LokiClient.CONFIG.menus.skin == MenusConfig.Skin.SAGA ? "saga/" + name : name, HudLayouts::readBuiltIn);
		Path file = userDir().resolve(name + ".json");
		try (Reader r = Files.newBufferedReader(file)) {
			Map<String, Pos> map = GSON.fromJson(r, POSITIONS);
			return map != null ? map : Map.of();
		} catch (IOException | RuntimeException e) {
			LOG.warn("Could not read HUD preset {}", file, e);
			return Map.of();
		}
	}

	private static Map<String, Pos> readBuiltIn(String name) {
		var resource = net.minecraft.client.Minecraft.getInstance().getResourceManager()
				.getResource(net.minecraft.resources.Identifier.fromNamespaceAndPath("loki", "hud_presets/" + name + ".json"));
		try (InputStream in = resource.isPresent() ? resource.get().open() : HudLayouts.class.getResourceAsStream("/assets/loki/hud_presets/" + name + ".json")) {
			if (in == null) return name.startsWith("saga/") ? readBuiltIn(name.substring(5)) : Map.of();
			Map<String, Pos> map = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), POSITIONS);
			return map != null ? map : Map.of();
		} catch (IOException e) {
			return Map.of();
		}
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player != null && mc.player.tickCount % 20 == 0) fit(mc.getWindow().getGuiScaledWidth());
		});
	}

	public static String fitting(int screenWidth) {
		return screenWidth < COMPACT_BELOW ? "compact" : "default";
	}

	private static void fit(int screenWidth) {
		var hud = LokiClient.CONFIG.hud;
		boolean outdated = hud.layoutVersion < LAYOUT_VERSION;
		boolean adaptive = hud.preset.equals("default") || hud.preset.equals("compact");
		String want = fitting(screenWidth);
		boolean saga = LokiClient.CONFIG.menus.skin == MenusConfig.Skin.SAGA, current = preset(hud.preset).entrySet().containsAll(hud.layout.positions.entrySet());
		boolean otherSkin = !current && isBuiltIn(hud.preset) && builtIn.computeIfAbsent(saga ? hud.preset : "saga/" + hud.preset, HudLayouts::readBuiltIn).entrySet().containsAll(hud.layout.positions.entrySet());
		if (!outdated && !otherSkin && (!adaptive || hud.preset.equals(want) || !current)) return;
		apply(adaptive || !isBuiltIn(hud.preset) ? want : hud.preset);
		hud.layoutVersion = LAYOUT_VERSION;
		LokiClient.CONFIG.save();
	}

	public static void apply(String name) {
		var hud = LokiClient.CONFIG.hud;
		builtIn.remove(name);
		builtIn.remove("saga/" + name);
		hud.layout.positions.clear();
		hud.layout.positions.putAll(preset(name));
		hud.preset = name;
	}

	public static void save(String name) throws IOException {
		Map<String, Pos> out = new LinkedHashMap<>();
		for (HudElement e : HudElement.values()) out.put(e.name(), pos(e));
		Files.createDirectories(userDir());
		Files.writeString(userDir().resolve(name + ".json"), GSON.toJson(out, POSITIONS));
		LokiClient.CONFIG.hud.preset = name;
	}

	public static String sanitize(String name) {
		return name.strip().replaceAll("[^A-Za-z0-9_-]", "_");
	}

	private static Path userDir() {
		return FabricLoader.getInstance().getConfigDir().resolve("loki/hud_presets");
	}

	private HudLayouts() {}
}
