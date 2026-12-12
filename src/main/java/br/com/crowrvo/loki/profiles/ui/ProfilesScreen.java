package br.com.crowrvo.loki.profiles.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chronicle.domain.Durations;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ProfilesScreen {
	static final int BUTTON_H = 20;
	private static String target;

	public static void register() {
		MenuRedesigns.register(screen -> {
			if (!LokiClient.CONFIG.menus.profiles) return null;
			String title = Menus.title(screen);
			if (title.equals("Profile Management")) return new View(screen);
			if (title.startsWith("Profile: ")) return new ProfileDetailScreen(screen, title.substring(9).strip());
			if (title.startsWith("Delete profile?")) return new ProfileDeleteScreen(screen, title);
			return null;
		});
	}

	public static void goTo(String profile) {
		target = profile;
	}

	record Button(int x, int y, int w, int h, int slot, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && my >= y && mx < x + w && my < y + h;
		}
	}

	static boolean button(GuiGraphicsExtractor g, Font font, String sprite, int x, int y, int w, String label, int mx, int my, boolean enabled) {
		boolean hover = enabled && mx >= x && my >= y && mx < x + w && my < y + BUTTON_H;
		Theme.glyph(g, "hall/" + sprite, x, y, w, BUTTON_H);
		if (hover) g.fill(x + 3, y + 3, x + w - 3, y + BUTTON_H - 3, 0x30FFE8A0);
		if (!enabled) g.fill(x + 2, y + 2, x + w - 2, y + BUTTON_H - 2, 0x90000000);
		Component text = RawText.fromLegacy(label, '§');
		g.text(font, text, x + (w - font.width(text)) / 2, y + 6, enabled ? Theme.WHITE : Theme.GRAY, true);
		return hover;
	}

	static void crest(GuiGraphicsExtractor g, ProfileBook.Note note, int cx, int y, int scale) {
		Theme.glyph(g, "hall/crest_" + note.crest, cx - 12 * scale, y, 24 * scale, 30 * scale);
	}

	private static final int CARD_CORNER_W = 13, CARD_CORNER_H = 21;

	static void frame(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
		if (Theme.plain()) {
			Theme.box(g, x, y, w, h, name.contains("current") ? Theme.GOLD : name.contains("locked") || name.contains("empty") ? Theme.DARK_GRAY : 0);
			return;
		}
		int cw = CARD_CORNER_W, ch = CARD_CORNER_H, mid = switch (name) {
			case "profile_card_empty" -> 14;
			case "profile_card_locked" -> 15;
			default -> 17;
		};
		String p = "hall/" + name;
		Theme.glyph(g, p + "_fill", x + cw, y + ch, w - cw * 2, h - ch * 2);
		Theme.glyph(g, p + "_left", x, y + ch, cw, h - ch * 2);
		Theme.glyph(g, p + "_right", x + w - cw, y + ch, cw, h - ch * 2);
		int mx = x + (w - mid) / 2;
		Theme.glyph(g, p + "_top_fill", x + cw, y, w - cw * 2, ch);
		Theme.glyph(g, p + "_top", mx, y, mid, ch);
		Theme.glyph(g, p + "_bottom_fill", x + cw, y + h - ch, w - cw * 2, ch);
		Theme.glyph(g, p + "_bottom", mx, y + h - ch, mid, ch);
		Theme.glyph(g, p + "_tl", x, y, cw, ch);
		Theme.glyph(g, p + "_tr", x + w - cw, y, cw, ch);
		Theme.glyph(g, p + "_bl", x, y + h - ch, cw, ch);
		Theme.glyph(g, p + "_br", x + w - cw, y + h - ch, cw, ch);
	}

	private static final List<EquipmentSlot> ARMOR = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
	private static final Map<String, ItemStack> BY_NAME = new HashMap<>();

	static ItemStack itemByName(String legacy) {
		String plain = TabWidgets.strip(legacy).replaceAll("[^A-Za-z0-9' -]", "").strip();
		return BY_NAME.computeIfAbsent(plain, name -> {
			String[] words = name.split(" ");
			for (int i = 0; i < words.length; i++) {
				String id = NeuRepo.CODEX.idByName(String.join(" ", java.util.Arrays.copyOfRange(words, i, words.length)));
				if (id != null) return SkyItems.stack(id);
			}
			return ItemStack.EMPTY;
		}).copy();
	}

	public static ItemStack skillIcon(String skill) {
		return new ItemStack(switch (skill) {
			case "Combat" -> Items.STONE_SWORD;
			case "Mining" -> Items.STONE_PICKAXE;
			case "Farming" -> Items.GOLDEN_HOE;
			case "Foraging" -> Items.JUNGLE_SAPLING;
			case "Fishing" -> Items.FISHING_ROD;
			case "Enchanting" -> Items.ENCHANTING_TABLE;
			case "Alchemy" -> Items.BREWING_STAND;
			case "Taming" -> Items.BONE;
			case "Carpentry" -> Items.CRAFTING_TABLE;
			case "Runecrafting" -> Items.MAGMA_CREAM;
			case "Social" -> Items.EMERALD;
			case "Hunting" -> Items.LEAD;
			default -> Items.BOOK;
		});
	}

	static char modeColor(String mode) {
		return switch (mode) {
			case "Ironman" -> 'f';
			case "Stranded" -> 'b';
			case "Bingo" -> 'd';
			default -> '7';
		};
	}

	static String cardSprite(ProfileCard c) {
		return switch (c.kind()) {
			case EMPTY -> "profile_card_empty";
			case LOCKED -> "profile_card_locked";
			case PROFILE -> switch (c.mode()) {
				case "Ironman" -> "profile_card_ironman";
				case "Stranded" -> "profile_card_stranded";
				case "Bingo" -> "profile_card_bingo";
				default -> c.current() ? "profile_card_current" : "profile_card";
			};
		};
	}

	static Component fit(Font font, String legacy, int w) {
		Component c = RawText.fromLegacy(legacy, '§');
		if (font.width(c) <= w) return c;
		return Component.literal(font.plainSubstrByWidth(TabWidgets.strip(legacy), w - font.width("…")) + "…").withColor(Theme.GRAY);
	}

	static String ago(long at) {
		return at <= 0 ? "never" : Durations.format((System.currentTimeMillis() - at) / 1000) + " ago";
	}

	static final class View implements MenuRedesigns.View {
		static final int CARD_H = 222;
		final AbstractContainerScreen<?> screen;
		final List<ProfileCard> cards = new ArrayList<>();
		final List<Button> buttons = new ArrayList<>();
		MenuSlot back, close;
		ItemStack hoverStack = ItemStack.EMPTY;
		ProfileCard.Skill hoverSkill;
		long readAt;

		View(AbstractContainerScreen<?> screen) {
			this.screen = screen;
		}

		private void read() {
			long now = System.currentTimeMillis();
			if (now - readAt < 500 && !cards.isEmpty()) return;
			readAt = now;
			cards.clear();
			ProfileBook book = ProfileNotes.book();
			boolean changed = false;
			for (MenuSlot s : Menus.slots(screen)) {
				String name = TabWidgets.strip(s.name()).strip();
				if (name.equals("Go Back")) back = s;
				else if (name.equals("Close")) close = s;
				ProfileCard card = ProfileCard.parse(s.slot(), s.name(), s.lore());
				if (card == null) continue;
				cards.add(card);
				changed |= book.remember(card);
				if (card.current()) {
					book.note(card.name()).seenAt = now;
					changed = true;
				}
			}
			if (changed) ProfileNotes.save();
		}

		@Override
		public void render(GuiGraphicsExtractor g, int mx, int my) {
			read();
			buttons.clear();
			Font font = Theme.font();
			int sw = g.guiWidth(), sh = g.guiHeight();
			Theme.glyph(g, "planks", 0, 0, sw, sh);
			g.fill(0, 0, sw, sh, 0xA0000000);
			Component title = Theme.title("§6§lHall of Profiles");
			g.text(font, title, (sw - font.width(title)) / 2, 10, Theme.WHITE, true);
			int n = Math.max(1, cards.size());
			int cw = Math.min(124, (sw - 20) / n - 6), gap = 6;
			int total = n * cw + (n - 1) * gap, x = (sw - total) / 2, y = Math.max(24, (sh - CARD_H - BUTTON_H - 10) / 2);
			int ch = Math.min(CARD_H, sh - y - BUTTON_H - 14);
			ProfileCard tip = null;
			hoverStack = ItemStack.EMPTY;
			hoverSkill = null;
			for (ProfileCard c : cards) {
				boolean hover = mx >= x && my >= y && mx < x + cw && my < y + ch;
				card(g, font, c, x, y, cw, ch, hover, mx, my);
				if (c.name() != null && c.name().equals(target)) {
					double t = Theme.menuMotion() ? System.currentTimeMillis() / 400.0 : 0;
					int a = (int) (0x30 + 0x30 * Math.sin(t));
					g.fill(x + 4, y + 2, x + cw - 4, y + ch - 6, a << 24 | 0xFFD860);
					centered(g, font, Theme.title("§eClick to switch"), x + cw / 2, y - 10);
				}
				if (hover) tip = c;
				buttons.add(new Button(x, y, cw, ch, c.slot(), null));
				x += cw + gap;
			}
			int by = sh - BUTTON_H - 6;
			if (back != null && button(g, font, "button_back", sw / 2 - 86, by, 80, "Back", mx, my, true)) tip = null;
			if (back != null) buttons.add(new Button(sw / 2 - 86, by, 80, BUTTON_H, back.slot(), null));
			if (close != null) {
				button(g, font, "button_back", sw / 2 + 6, by, 80, "§cClose", mx, my, true);
				buttons.add(new Button(sw / 2 + 6, by, 80, BUTTON_H, close.slot(), null));
			}
			if (!hoverStack.isEmpty()) g.setTooltipForNextFrame(Minecraft.getInstance().font, hoverStack, mx, my);
			else if (hoverSkill != null) g.setComponentTooltipForNextFrame(Minecraft.getInstance().font, List.of(Component.literal(hoverSkill.name() + " " + hoverSkill.level()).withColor(Theme.GREEN)), mx, my);
			if (tip != null && tip.kind() == ProfileCard.Kind.LOCKED) {
				g.setTooltipForNextFrame(Minecraft.getInstance().font, Menus.stack(screen, tip.slot()), mx, my);
			}
		}

		private void card(GuiGraphicsExtractor g, Font font, ProfileCard c, int x, int y, int w, int h, boolean hover, int mx, int my) {
			String sprite = cardSprite(c);
			frame(g, sprite, x, y + (hover ? -2 : 0), w, h);
			if (hover) g.fill(x + 4, y + 2, x + w - 4, y + h - 6, 0x18FFE8A0);
			int cx = x + w / 2, iw = w - 20, ty = y + 16 + (hover ? -2 : 0);
			if (c.kind() == ProfileCard.Kind.EMPTY) {
				Theme.glyph(g, "hall/profile_card_empty_icon", cx - 8, y + h / 2 - 34, 17, 18);
				centered(g, font, Theme.title("§eNew Profile"), cx, y + h / 2 - 10);
				centered(g, font, fit(font, "§7Start a solo adventure", iw), cx, y + h / 2 + 2);
				return;
			}
			if (c.kind() == ProfileCard.Kind.LOCKED) {
				Theme.glyph(g, "hall/profile_card_locked_icon", cx - 9, y + h / 2 - 40, 19, 26);
				centered(g, font, Theme.title("§8Locked Slot"), cx, y + h / 2 - 10);
				if (c.cost() != null) centered(g, font, fit(font, c.cost(), iw), cx, y + h / 2 + 2);
				return;
			}
			ProfileBook book = ProfileNotes.book();
			ProfileBook.Note note = book.note(c.name());
			crest(g, note, cx, ty, 1);
			ty += 33;
			centered(g, font, Theme.title("§" + note.color + c.name()), cx, ty);
			ty += 10;
			if (!note.nick.isEmpty()) {
				centered(g, font, fit(font, "§7\"" + note.nick + "\"", iw), cx, ty);
				ty += 10;
			}
			String mode = c.mode().isEmpty() ? "§7Classic" : "§" + modeColor(c.mode()) + c.mode();
			centered(g, font, fit(font, mode + (c.age() != null ? " §8· §5" + c.ageShort() : ""), iw), cx, ty);
			ty += 12;
			int ax = cx - 36;
			for (int i = 0; i < 4; i++) {
				ItemStack stack = armor(c, i);
				Theme.slot(g, ax + 1, ty + 1);
				g.item(stack, ax + 1, ty + 1);
				if (!stack.isEmpty() && mx >= ax && my >= ty && mx < ax + 18 && my < ty + 18) hoverStack = stack;
				ax += 18;
			}
			ty += 21;
			int perRow = Math.max(1, Math.min(6, iw / 16)), rowW = perRow * 16;
			for (int i = 0; i < c.skills().size(); i++) {
				ProfileCard.Skill s = c.skills().get(i);
				int sx = cx - rowW / 2 + i % perRow * 16, sy = ty + i / perRow * 25;
				g.item(skillIcon(s.name()), sx, sy);
				String level = String.valueOf(s.level());
				g.text(font, level, sx + 8 - font.width(level) / 2, sy + 16, s.level() >= 50 ? Theme.GOLD : Theme.YELLOW, true);
				if (mx >= sx && my >= sy && mx < sx + 16 && my < sy + 25) hoverSkill = s;
			}
			ty += (c.skills().size() + perRow - 1) / perRow * 25 + 2;
			int ix = x + 12;
			List<String> lines = new ArrayList<>();
			lines.add(String.format("§7Skill avg §e%.1f", c.skillAverage()));
			if (c.collection() != null) lines.add("§7Coll. §e" + c.collection() + " §7Rec. §e" + c.recipes());
			if (c.purse() != null) lines.add("§6⛁ " + c.purse());
			if (!c.coop().isEmpty()) lines.add("§bCo-op §7" + c.coop().size());
			lines.add(c.current() ? "§a● Playing" : "§8seen " + ago(note.seenAt));
			for (String line : lines) {
				if (ty > y + h - 20) break;
				g.text(font, fit(font, line, iw), ix, ty, Theme.WHITE, true);
				ty += 10;
			}
		}

		private static ItemStack armor(ProfileCard c, int index) {
			var player = Minecraft.getInstance().player;
			if (c.current() && player != null) return player.getItemBySlot(ARMOR.get(index));
			return index < c.armor().size() ? itemByName(c.armor().get(index)) : ItemStack.EMPTY;
		}

		private static void centered(GuiGraphicsExtractor g, Font font, Component c, int cx, int y) {
			g.text(font, c, cx - font.width(c) / 2, y, Theme.WHITE, true);
		}

		@Override
		public boolean allowClick(MouseButtonEvent event) {
			for (Button b : buttons) {
				if (!b.contains(event.x(), event.y())) continue;
				Menus.click(screen, b.slot(), 0, ContainerInput.PICKUP);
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
			target = null;
			ProfileNotes.save();
		}
	}

	private ProfilesScreen() {}
}
