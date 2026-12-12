package br.com.crowrvo.loki.dev.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class DataLog {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
	private static final Pattern DIGITS = Pattern.compile("\\d+(?:[.,]\\d+)*");
	private static final int KEEP_DAYS = 14, SHAPES_MAX = 20_000;
	private static final long DIFF_MS = 5_000, ACTION_BAR_SAMPLE_MS = 60_000;

	private static BufferedWriter out;
	private static LocalDate day;
	private static boolean dirty;
	private static final Set<String> shapes = new HashSet<>();
	private static final Map<String, Set<String>> snapshots = new HashMap<>();
	private static final Map<String, Long> snapshotAt = new HashMap<>();
	private static String actionBarShape = "";
	private static long actionBarAt;
	private static String held = "";
	private static int tick;

	public static void register() {
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) ->
				log("CHAT", (sender != null ? sender.name() + ": " : "") + RawText.toLegacy(message)));
		ClientSendMessageEvents.COMMAND.register(command -> log("SENT", "/" + command));
		ClientSendMessageEvents.CHAT.register(message -> log("SENT", message));
		ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) ->
				log("JOIN", mc.getCurrentServer() != null ? mc.getCurrentServer().ip : "singleplayer"));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> {
			log("LEAVE", "");
			snapshots.clear();
		});
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((mc, level) -> log("WORLD", level.dimension().identifier().toString()));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) ->
				log("SCREEN", screen.getClass().getSimpleName() + " " + RawText.toLegacy(screen.getTitle())));
		WorldInfo.listen(r -> {
			if (r.moved()) log("AREA", r.area());
			lines("TAB", r.tab(), r.moved());
			lines("FOOTER", r.footer(), r.moved());
			lines("SIDEBAR", r.sidebar(), r.moved());
		});
		ClientTickEvents.END_CLIENT_TICK.register(DataLog::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> close());
	}

	private static boolean on() {
		return LokiClient.CONFIG != null && LokiClient.CONFIG.dev.dataLog;
	}

	public static void game(Component message, boolean overlay) {
		if (!on()) return;
		String text = RawText.toLegacy(message);
		if (!overlay) {
			log("GAME", text);
			message.visitUnbounded((style, part) -> {
				if (style.getClickEvent() != null && !part.isBlank()) log("CLICK", part + " -> " + style.getClickEvent());
				return java.util.Optional.empty();
			}, net.minecraft.network.chat.Style.EMPTY);
			return;
		}
		String shape = DIGITS.matcher(text).replaceAll("#");
		long now = System.currentTimeMillis();
		if (shape.equals(actionBarShape) && now - actionBarAt < ACTION_BAR_SAMPLE_MS) return;
		actionBarShape = shape;
		actionBarAt = now;
		log("ACTIONBAR", text);
	}

	public static void title(String kind, Component text) {
		if (text != null) log(kind, RawText.toLegacy(text));
	}

	public static void lines(String source, List<String> lines, boolean full) {
		if (!on()) return;
		long now = System.currentTimeMillis();
		if (!full && now - snapshotAt.getOrDefault(source, 0L) < DIFF_MS) return;
		Set<String> current = new LinkedHashSet<>(lines);
		Set<String> before = snapshots.getOrDefault(source, Set.of());
		if (full) {
			log(source, "--- " + current.size() + " lines");
			current.forEach(l -> log(source, "  " + l));
		} else {
			for (String l : current) if (!before.contains(l)) log(source, "+ " + l);
			for (String l : before) if (!current.contains(l)) log(source, "- " + l);
		}
		snapshots.put(source, current);
		snapshotAt.put(source, now);
	}

	public static void once(String category, String text) {
		if (!on() || shapes.size() > SHAPES_MAX) return;
		if (shapes.add(category + DIGITS.matcher(text).replaceAll("#"))) log(category, text);
	}

	public static void log(String category, String text) {
		if (!on()) return;
		try {
			writer().write(LocalTime.now().format(TIME) + " " + category + " " + text.replace("\n", "\\n") + "\n");
			dirty = true;
		} catch (IOException e) {
			LOG.warn("Data log write failed", e);
			close();
		}
	}

	private static void tick(Minecraft mc) {
		if (!on()) {
			close();
			return;
		}
		Player p = mc.player;
		if (p != null) {
			heldItem(p.getMainHandItem());
			if (++tick % 20 == 0 && mc.level != null) {
				for (Entity e : mc.level.entitiesForRendering()) {
					if (e != p && e.hasCustomName() && e.distanceToSqr(p) < 48 * 48) {
						once("NAMETAG", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath() + " " + RawText.toLegacy(e.getCustomName()));
					}
				}
			}
		}
		if (dirty) {
			try {
				out.flush();
			} catch (IOException e) {
				LOG.warn("Data log flush failed", e);
			}
			dirty = false;
		}
	}

	private static void heldItem(ItemStack stack) {
		String name = stack.isEmpty() ? "" : RawText.toLegacy(stack.getHoverName());
		if (name.equals(held)) return;
		held = name;
		if (stack.isEmpty()) return;
		String id = SkyItems.idOf(stack);
		log("HELD", name + (id != null ? " [" + id + "]" : ""));
		ItemLore lore = stack.get(DataComponents.LORE);
		if (id != null && lore != null && shapes.add("LORE" + id)) {
			lore.lines().forEach(l -> log("LORE", "  " + RawText.toLegacy(l)));
		}
	}

	private static BufferedWriter writer() throws IOException {
		LocalDate today = LocalDate.now();
		if (out != null && today.equals(day)) return out;
		close();
		Path dir = FabricLoader.getInstance().getGameDir().resolve("logs/loki");
		Files.createDirectories(dir);
		prune(dir, today);
		day = today;
		out = Files.newBufferedWriter(dir.resolve(today + ".log"), StandardCharsets.UTF_8,
				StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		return out;
	}

	private static void prune(Path dir, LocalDate today) {
		try (Stream<Path> files = Files.list(dir)) {
			files.filter(f -> {
				String n = f.getFileName().toString();
				return n.matches("\\d{4}-\\d{2}-\\d{2}\\.log") && LocalDate.parse(n.substring(0, 10)).isBefore(today.minusDays(KEEP_DAYS));
			}).forEach(f -> f.toFile().delete());
		} catch (IOException e) {
			LOG.warn("Could not prune data logs", e);
		}
	}

	private static void close() {
		if (out == null) return;
		try {
			out.close();
		} catch (IOException ignored) {
		}
		out = null;
	}

	private DataLog() {}
}
