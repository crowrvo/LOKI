package br.com.crowrvo.loki.profiles.ui;

import br.com.crowrvo.loki.profiles.domain.ProfileBook;
import br.com.crowrvo.loki.profiles.domain.ProfileCard;
import br.com.crowrvo.loki.profiles.infra.ProfileNotes;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.ui.MenuRedesigns;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

import java.util.ArrayList;
import java.util.List;

final class ProfileDetailScreen implements MenuRedesigns.View {
	private static final int W = 360, H = 230;
	static String last;

	private final AbstractContainerScreen<?> screen;
	private final String profile;
	private final List<ProfilesScreen.Button> buttons = new ArrayList<>();
	private MenuSlot back, enter, delete;
	private long readAt;

	ProfileDetailScreen(AbstractContainerScreen<?> screen, String profile) {
		this.screen = screen;
		this.profile = profile;
		last = profile;
	}

	private void read() {
		long now = System.currentTimeMillis();
		if (now - readAt < 500) return;
		readAt = now;
		back = enter = delete = null;
		for (MenuSlot s : Menus.slots(screen)) {
			switch (TabWidgets.strip(s.name()).strip()) {
				case "Go Back" -> back = s;
				case "Switch to Profile" -> enter = s;
				case "Delete Profile" -> delete = s;
				default -> {}
			}
		}
	}

	private String cooldown() {
		if (delete == null) return null;
		for (String line : delete.lore()) {
			String plain = TabWidgets.strip(line).strip();
			if (plain.contains("cooldown") || plain.startsWith("Cannot")) return plain;
		}
		return null;
	}

	@Override
	public void render(GuiGraphicsExtractor g, int mx, int my) {
		read();
		buttons.clear();
		Font font = Theme.font();
		int sw = g.guiWidth(), sh = g.guiHeight();
		Theme.glyph(g, "planks", 0, 0, sw, sh);
		g.fill(0, 0, sw, sh, 0xA0000000);
		int w = Math.min(W, sw - 10), h = Math.min(H, sh - 10), x = (sw - w) / 2, y = (sh - h) / 2;
		Theme.glyph(g, "hall/card", x, y, w, h);
		ProfileBook book = ProfileNotes.book();
		ProfileBook.Note note = book.note(profile);
		ProfileCard card = note.card;

		int lx = x + 14, lw = 96, cx = lx + lw / 2;
		Theme.glyph(g, "hall/pedestal", cx - 36, y + 74, 73, 38);
		ProfilesScreen.crest(g, note, cx, y + 16, 2);
		boolean crestHover = mx >= cx - 24 && my >= y + 16 && mx < cx + 24 && my < y + 76;
		if (crestHover) g.fill(cx - 24, y + 16, cx + 24, y + 76, 0x20FFE8A0);
		buttons.add(new ProfilesScreen.Button(cx - 24, y + 16, 48, 60, -1, () -> book.cycleCrest(profile, 1)));
		int ty = y + 116;
		centered(g, font, Theme.title("§" + note.color + profile), cx, ty);
		ty += 11;
		if (!note.nick.isEmpty()) {
			centered(g, font, ProfilesScreen.fit(font, "§7\"" + note.nick + "\"", lw), cx, ty);
			ty += 10;
		}
		int sx = cx - ProfileBook.COLORS.length() * 3;
		for (int i = 0; i < ProfileBook.COLORS.length(); i++) {
			char c = ProfileBook.COLORS.charAt(i);
			int bx = sx + i * 6, color = colorOf(c);
			g.fill(bx, ty, bx + 5, ty + 5, color);
			if (c == note.color) g.fill(bx, ty + 6, bx + 5, ty + 7, 0xFFF2C94C);
			int step = i - ProfileBook.COLORS.indexOf(note.color);
			buttons.add(new ProfilesScreen.Button(bx, ty, 5, 5, -1, () -> book.cycleColor(profile, step)));
		}
		ty += 10;
		centered(g, font, ProfilesScreen.fit(font, "§8/loki profile nick <name>", lw + 10), cx, ty);
		if (card != null) {
			ty += 12;
			centered(g, font, ProfilesScreen.fit(font, card.mode().isEmpty() ? "§7Classic" : "§7" + card.mode(), lw), cx, ty);
			if (card.age() != null) centered(g, font, ProfilesScreen.fit(font, "§5" + card.age(), lw), cx, ty + 10);
		}

		int rx = lx + lw + 12, rw = x + w - 14 - rx, ry = y + 14;
		if (card == null) {
			g.text(font, ProfilesScreen.fit(font, "§7Open §e/profiles §7once to read this profile.", rw), rx, ry, Theme.WHITE, true);
		} else {
			g.text(font, Theme.title("§6Skills"), rx, ry, Theme.WHITE, true);
			g.text(font, RawText.fromLegacy(String.format("§7avg §e%.1f", card.skillAverage()), '§'), rx + rw - 50, ry, Theme.WHITE, true);
			ry += 11;
			int colW = (rw - 6) / 2;
			for (int i = 0; i < card.skills().size(); i++) {
				ProfileCard.Skill s = card.skills().get(i);
				int kx = rx + i % 2 * (colW + 6), ky = ry + i / 2 * 12;
				int max = s.name().equals("Runecrafting") || s.name().equals("Social") ? 25 : 60;
				g.text(font, ProfilesScreen.fit(font, "§7" + s.name() + " §e" + s.level(), colW), kx, ky, Theme.WHITE, true);
				g.fill(kx, ky + 9, kx + colW, ky + 10, 0xFF3A2A1C);
				g.fill(kx, ky + 9, kx + colW * Math.min(max, s.level()) / max, ky + 10, s.level() >= max ? Theme.GOLD_FILL : Theme.XP_FILL);
			}
			ry += (card.skills().size() + 1) / 2 * 12 + 4;
			if (!card.armor().isEmpty()) {
				g.text(font, Theme.title("§6Armor"), rx, ry, Theme.WHITE, true);
				ry += 11;
				for (String piece : card.armor()) {
					g.text(font, ProfilesScreen.fit(font, piece, rw), rx, ry, Theme.WHITE, true);
					ry += 9;
				}
				ry += 3;
			}
			List<String> info = new ArrayList<>();
			if (card.collection() != null) info.add("§7Collections §e" + card.collection() + "  §7Recipes §e" + card.recipes());
			if (card.purse() != null) info.add("§7Purse §6" + card.purse());
			if (!card.coop().isEmpty()) info.add("§bCo-op: " + String.join("§7, ", card.coop()));
			info.add(card.current() ? "§a● You are playing on this profile" : "§8Last seen " + ProfilesScreen.ago(note.seenAt));
			for (String line : info) {
				if (ry > y + h - 40) break;
				g.text(font, ProfilesScreen.fit(font, line, rw), rx, ry, Theme.WHITE, true);
				ry += 10;
			}
		}

		int by = y + h - ProfilesScreen.BUTTON_H - 10, bw = Math.min(96, (w - 40) / 3);
		int bx = x + (w - bw * 3 - 12) / 2;
		if (back != null) slotButton(g, font, "button_back", bx, by, bw, "Back", back, mx, my, true);
		if (enter != null) slotButton(g, font, "button_enter", bx + bw + 6, by, bw, "§aEnter", enter, mx, my, true);
		else if (card != null && card.current()) ProfilesScreen.button(g, font, "button_enter", bx + bw + 6, by, bw, "§7Playing", mx, my, false);
		if (delete != null) {
			String cooldown = cooldown();
			boolean hover = slotButton(g, font, "button_delete", bx + (bw + 6) * 2, by, bw, "§cDelete", delete, mx, my, cooldown == null);
			if (cooldown != null && mx >= bx + (bw + 6) * 2 && mx < bx + (bw + 6) * 2 + bw && my >= by && my < by + ProfilesScreen.BUTTON_H && !hover) {
				g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, List.of(Component.literal(cooldown).withColor(Theme.RED)), mx, my);
			}
		}
	}

	private boolean slotButton(GuiGraphicsExtractor g, Font font, String sprite, int x, int y, int w, String label, MenuSlot slot, int mx, int my, boolean enabled) {
		boolean hover = ProfilesScreen.button(g, font, sprite, x, y, w, label, mx, my, enabled);
		if (enabled) buttons.add(new ProfilesScreen.Button(x, y, w, ProfilesScreen.BUTTON_H, slot.slot(), null));
		if (hover) g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, slot.slot()), mx, my);
		return hover;
	}

	private static int colorOf(char code) {
		return switch (code) {
			case '6' -> Theme.GOLD;
			case 'e' -> Theme.YELLOW;
			case 'c' -> Theme.RED;
			case 'b' -> Theme.AQUA;
			case 'a' -> Theme.GREEN;
			case '9' -> 0xFF5555FF;
			case 'd' -> Theme.LIGHT_PURPLE;
			case '5' -> 0xFFAA00AA;
			default -> Theme.WHITE;
		};
	}

	private static void centered(GuiGraphicsExtractor g, Font font, Component c, int cx, int y) {
		g.text(font, c, cx - font.width(c) / 2, y, Theme.WHITE, true);
	}

	@Override
	public boolean allowClick(MouseButtonEvent event) {
		for (ProfilesScreen.Button b : buttons) {
			if (!b.contains(event.x(), event.y())) continue;
			if (b.action() != null) {
				b.action().run();
				ProfileNotes.save();
			} else {
				Menus.click(screen, b.slot(), 0, ContainerInput.PICKUP);
			}
			break;
		}
		return false;
	}

	@Override
	public boolean allowScroll(double amount) {
		return false;
	}

	@Override
	public void close() {
		ProfileNotes.save();
	}
}
