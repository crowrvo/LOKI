package br.com.crowrvo.loki.dialogue.ui;

import br.com.crowrvo.loki.shared.ui.Mouse;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.dialogue.domain.Conversation;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.chat.tabs.infra.TabManager;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.dialogue.infra.Speakers;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.LoggerFactory;

public final class DialogueBox {
	private static final int W = HudElement.DIALOGUE.width, H = HudElement.DIALOGUE.height, PORTRAIT = 54, TOP = 6, OPTION_H = 14;
	private static final double NEAR_NPC = 8, NEAR_SPOT = 6;
	private static final Conversation conversation = new Conversation();
	private static final ArrayDeque<Pending> QUEUE = new ArrayDeque<>();
	private static final List<Button> buttons = new ArrayList<>();
	private static final Map<String, ClickEvent.Custom> CUSTOM = new HashMap<>();
	private static Speakers.Speaker speaker;
	private static Vec3 anchor;

	private record Pending(long at, Component message) {}

	private record Carded(String text, long at) {}

	private static Carded carded;

	private record Button(int x, int y, int w, int h, Conversation.Option option) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	public static void register() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) hear(message);
		});
		ClientTickEvents.START_CLIENT_TICK.register(DialogueBox::keys);
		ClientTickEvents.END_CLIENT_TICK.register(DialogueBox::tick);
		TabManager.quietInAll(text -> carded != null && carded.text().equals(text) && System.currentTimeMillis() - carded.at() < 1_000);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("loki", "dialogue"), (g, delta) -> render(g));
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof ChatScreen) ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !Mouse.left(e) || !click(e.x(), e.y()));
		});
	}

	public static void test() {
		long now = System.currentTimeMillis();
		String[] lines = {"§e[NPC] §r§aGolemsmith Gertrude§r§f: §rAh, a new face at the §6Golemforge§f!",
				"§e[NPC] §r§aGolemsmith Gertrude§r§f: §rBring me a §aReassembled Golemheart§f and §f64 Iron Ingots§f, and I'll wake an §6Iron Golem§f for you.",
				"§e[NPC] §r§aGolemsmith Gertrude§r§f: §rDo you have them with you?"};
		for (int i = 0; i < lines.length; i++) QUEUE.add(new Pending(now + i * 2_500L, RawText.fromLegacy(lines[i], '§')));
		Component prompt = Component.literal("Select an option: ").withColor(0xFFFF55)
				.append(Component.literal("[Not yet] ").withStyle(s -> s.withColor(0x55FF55).withClickEvent(new ClickEvent.RunCommand("/loki test dialogue"))))
				.append(Component.literal("[What is a Golemheart?]").withStyle(s -> s.withColor(0xFF5555).withClickEvent(new ClickEvent.RunCommand("/loki test dialogue"))));
		QUEUE.add(new Pending(now + lines.length * 2_500L, prompt));
	}

	private static void hear(Component message) {
		if (!enabled()) return;
		long now = System.currentTimeMillis();
		if (heard(message, now)) carded = new Carded(ChatFormatting.stripFormatting(message.getString()), now);
	}

	private static boolean heard(Component message, long now) {
		String legacy = RawText.toLegacy(message);
		if (Conversation.prompt(TabWidgets.strip(legacy))) {
			List<Conversation.Option> options = options(message);
			if (options.isEmpty()) LoggerFactory.getLogger("loki").warn("NPC options without commands: {}", message);
			conversation.offer(options, now);
			return !conversation.options().isEmpty();
		}
		Conversation.Line line = Conversation.parse(legacy, now);
		if (line == null) return false;
		Minecraft mc = Minecraft.getInstance();
		if (!conversation.add(line) && speaker != null) return true;
		speaker = Speakers.find(line.speaker());
		anchor = line.phone() ? null : speaker.at() != null ? speaker.at() : mc.player == null ? null : mc.player.position();
		if (anchor != null && mc.player != null && mc.player.position().distanceToSqr(anchor) > NEAR_NPC * NEAR_NPC) close();
		return conversation.last() != null;
	}

	private static List<Conversation.Option> options(Component message) {
		List<Conversation.Option> out = new ArrayList<>();
		CUSTOM.clear();
		boolean[] open = {false};
		message.visit((Style style, String text) -> {
			String command = switch (style.getClickEvent()) {
				case ClickEvent.RunCommand run -> run.command();
				case ClickEvent.SuggestCommand suggest -> suggest.command();
				case ClickEvent.Custom custom -> {
					String key = "custom:" + custom.id() + custom.payload().map(Object::toString).orElse("");
					CUSTOM.put(key, custom);
					yield key;
				}
				case null, default -> null;
			};
			if (text.isBlank()) return Optional.empty();
			if (command == null) {
				if (!open[0] || out.isEmpty()) return Optional.empty();
				command = out.getLast().command();
			}
			String label = text.strip();
			boolean continues = !out.isEmpty() && out.getLast().command().equals(command);
			if (!continues) open[0] = label.startsWith("[");
			if (label.endsWith("]")) open[0] = false;
			label = label.replaceAll("^\\[|]$", "");
			if (continues) {
				var last = out.removeLast();
				out.add(new Conversation.Option(last.label() + label, command));
			} else out.add(new Conversation.Option(label, command));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

	private static boolean click(double mx, double my) {
		for (Button b : buttons) {
			if (!b.contains(mx, my)) continue;
			choose(b.option());
			return true;
		}
		return false;
	}

	private static void keys(Minecraft mc) {
		List<Conversation.Option> options = conversation.options();
		if (options.isEmpty() || speaker == null || mc.gui.screen() != null || !enabled()) return;
		KeyMapping[] slots = mc.options.keyHotbarSlots;
		for (int i = 0; i < Math.min(options.size(), slots.length); i++) {
			if (!slots[i].consumeClick()) continue;
			while (slots[i].consumeClick()) ;
			choose(options.get(i));
			return;
		}
	}

	private static void choose(Conversation.Option option) {
		String command = option.command();
		conversation.choose();
		buttons.clear();
		UiSounds.play(SoundEvents.UI_BUTTON_CLICK.value(), 1f, 0.4f);
		ClickEvent.Custom custom = CUSTOM.get(command);
		var player = Minecraft.getInstance().player;
		if (custom == null) HypixelCommands.sendToServer(command.startsWith("/") ? command.substring(1) : command);
		else if (player != null) player.connection.send(new ServerboundCustomClickActionPacket(custom.id(), custom.payload()));
	}

	private static String key(int i) {
		KeyMapping[] slots = Minecraft.getInstance().options.keyHotbarSlots;
		return i >= slots.length || slots[i].isUnbound() ? null : slots[i].getTranslatedKeyMessage().getString();
	}

	private static boolean enabled() {
		return LokiClient.CONFIG.hud.npcDialogue && LokiClient.CONFIG.hud.enabled;
	}

	private static void tick(Minecraft mc) {
		while (!QUEUE.isEmpty() && QUEUE.getFirst().at() <= System.currentTimeMillis()) hear(QUEUE.removeFirst().message());
		if (conversation.last() == null) return;
		var screen = mc.gui.screen();
		boolean away = anchor != null && mc.player != null
				&& mc.player.position().distanceToSqr(anchor) > Math.pow(speaker != null && speaker.at() != null ? NEAR_NPC : NEAR_SPOT, 2);
		if (mc.player == null || !enabled() || screen != null && !(screen instanceof ChatScreen) || away || conversation.over(System.currentTimeMillis())) close();
	}

	private static void close() {
		conversation.clear();
		buttons.clear();
		speaker = null;
		anchor = null;
	}

	private static void render(GuiGraphicsExtractor g) {
		Conversation.Line last = conversation.last();
		buttons.clear();
		if (last == null || speaker == null) {
			HudLayouts.forget(HudElement.DIALOGUE);
			return;
		}
		long now = System.currentTimeMillis();
		Font font = Theme.font();
		List<Conversation.Option> options = conversation.options();
		boolean chat = Minecraft.getInstance().gui.screen() instanceof ChatScreen;
		int textH = H - TOP, optionsH = options.isEmpty() ? 0 : options.size() * (OPTION_H + 2) + (chat ? 2 : 12);
		int[] xy = HudPiece.begin(g, HudElement.DIALOGUE, W, H + optionsH);
		int x = xy[0], y = xy[1] + TOP, h = textH + optionsH;
		Theme.inset(g, x, y, W, h);
		portrait(g, x + 5, y + (textH - PORTRAIT) / 2 - 1);

		Component name = Theme.title(last.color() + last.speaker() + (last.phone() ? " §b✆" : ""));
		int nw = font.width(name) + 16, nx = x + PORTRAIT + 12;
		Theme.nameplate(g, nx, y - 8, nw, 1f);
		g.text(font, name, nx + 8, y - 4, Theme.WHITE, true);

		int tx = nx + 2, tw = x + W - 8 - tx, ty = y + 12, rowsFit = (textH - 16) / 10;
		List<FormattedCharSequence> rows = new ArrayList<>();
		List<Conversation.Line> lines = conversation.lines();
		for (int i = 0; i < lines.size(); i++) {
			Conversation.Line l = lines.get(i);
			String text = i < lines.size() - 1 ? "§7" + l.plain() : "§f" + cut(l.text(), Theme.hudMotion() ? Conversation.typed(l, now) : Integer.MAX_VALUE);
			rows.addAll(font.split(RawText.fromLegacy(text, '§'), tw));
		}
		for (int i = Math.max(0, rows.size() - rowsFit); i < rows.size(); i++) {
			g.text(font, rows.get(i), tx, ty, Theme.WHITE, true);
			ty += 10;
		}
		if (!options.isEmpty()) options(g, font, options, x, y + textH, chat, xy);
		HudPiece.end(g);
	}

	private static void options(GuiGraphicsExtractor g, Font font, List<Conversation.Option> options, int x, int y, boolean chat, int[] origin) {
		float s = HudLayouts.scale(HudElement.DIALOGUE);
		double mx = Mouse.x(), my = Mouse.y();
		int bx = x + 8, bw = W - 16, by = y;
		for (int i = 0; i < options.size(); i++) {
			Conversation.Option o = options.get(i);
			int sx = Math.round(origin[0] + (bx - origin[0]) * s), sy = Math.round(origin[1] + (by - origin[1]) * s);
			Button b = new Button(sx, sy, Math.round(bw * s), Math.round(OPTION_H * s), o);
			boolean hover = chat && b.contains(mx, my);
			Theme.button(g, bx, by, bw, OPTION_H, hover, false);
			String key = key(i);
			String label = (key == null ? "" : "§6" + key + " §8│ ") + (i == 0 ? "§a" : i == 1 ? "§c" : "§e") + o.label();
			g.text(font, fit(font, RawText.fromLegacy(label, '§'), bw - 12), bx + 6, by + 3, Theme.WHITE, true);
			if (chat) buttons.add(b);
			by += OPTION_H + 2;
		}
		if (!chat) {
			Component hint = RawText.fromLegacy("§8Press the key or open the chat to choose", '§');
			g.text(font, hint, x + (W - font.width(hint)) / 2, by + 1, Theme.WHITE, true);
		}
	}

	private static void portrait(GuiGraphicsExtractor g, int x, int y) {
		Theme.frame(g, x, y, PORTRAIT, PORTRAIT);
		int ix = x + 2, iy = y + 2, size = PORTRAIT - 4;
		String sprite = speaker.npc() == null ? null : "shop/npc_" + speaker.npc().toLowerCase(Locale.ROOT).replaceAll("_npc$", "");
		if (sprite != null && Theme.hasSprite(sprite)) {
			g.enableScissor(ix, iy, ix + size, iy + size);
			Theme.glyph(g, sprite, ix + (size - 84) / 2, iy - 4, 84, 126);
			g.disableScissor();
		} else if (speaker.body() != null) {
			PlayerFaceExtractor.extractRenderState(g, speaker.body().getSkin(), ix + 5, iy + 5, size - 10);
		} else {
			Theme.glyph(g, "codex_npc", ix + (size - 32) / 2, iy + (size - 32) / 2, 32);
		}
	}

	private static Component fit(Font font, Component c, int w) {
		if (font.width(c) <= w) return c;
		String s = RawText.toLegacy(c);
		while (s.length() > 1 && font.width(RawText.fromLegacy(s + "…", '§')) > w) s = s.substring(0, s.length() - 1);
		return RawText.fromLegacy(s + "…", '§');
	}

	private static String cut(String legacy, int visible) {
		StringBuilder out = new StringBuilder();
		int seen = 0;
		for (int i = 0; i < legacy.length() && seen < visible; i++) {
			char c = legacy.charAt(i);
			out.append(c);
			if (c == '§' && i + 1 < legacy.length()) out.append(legacy.charAt(++i));
			else seen++;
		}
		return out.toString();
	}

	private DialogueBox() {}
}
