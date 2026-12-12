import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class HallSprites {
	static final Path OUT = Path.of("src/main/resources/assets/loki/textures/gui/sprites/hall");
	static final Path TEXTURES = Path.of("src/main/resources/assets/loki/textures/gui/hall");

	static final String[] UI = {"card", "banner", "plate", "plate_hover", "medallion", "tab", "tab_on", "plate_purple"};
	static final String[] PROFILES = {"crest_wolf", "crest_raven", "crest_serpent", "profile_card", "profile_card_current",
			"profile_card_locked", "profile_card_empty", "crest_axe", "crest_rune", "crest_tree", "crest_longship", "crest_hammer",
			"crest_eagle", "pedestal", "crest_boar", "crest_sun", "crest_dragon", "button_delete", "button_back", "button_enter"};
	static final String[][] ICONS = {
			{"recipe_book", "leveling", "quests", "bags", "crafting_table", "loadouts"},
			{"bank", "advent", "profile", "cookie", "close", "codex"},
			{"crafts", "chronicle", "hud", "config", "slayer", "dungeons"}};
	static final String[][] PETS = {
			{"wolf", "wolf_up", "elephant", "ender_dragon"},
			{"golden_dragon", "griffin", "black_cat", "tiger"},
			{"rabbit", "bee", "sheep", "mooshroom_cow"}};

	record Nine(int left, int top, int right, int bottom) {}

	public static void main(String[] args) throws Exception {
		Files.createDirectories(OUT);
		Files.createDirectories(TEXTURES);
		Files.copy(Path.of("art/raw/hall_bg.png"), TEXTURES.resolve("hall_bg.png"), StandardCopyOption.REPLACE_EXISTING);
		Files.copy(Path.of("art/raw/hall_rift_bg.png"), TEXTURES.resolve("hall_rift_bg.png"), StandardCopyOption.REPLACE_EXISTING);

		List<Piece> ui = pieces(ImageIO.read(new File("art/raw/hall_ui_small.png")));
		for (int i = 0; i < UI.length; i++) {
			BufferedImage img = ui.get(i).img;
			unkey(img);
			Nine nine = switch (UI[i]) {
				case "plate", "plate_hover" -> new Nine(6, 4, 6, 4);
				case "plate_purple" -> new Nine(7, 5, 7, 5);
				case "card" -> new Nine(11, 11, 11, 11);
				case "banner" -> new Nine(17, 13, 17, 18);
				default -> null;
			};
			write(img, UI[i], nine);
			if (UI[i].equals("banner")) banner(img);
		}

		List<Piece> profiles = pieces(ImageIO.read(new File("art/raw/hall_profiles.png")));
		for (int i = 0; i < PROFILES.length; i++) {
			BufferedImage img = profiles.get(i).img;
			if (!PROFILES[i].equals("button_enter")) unkey(img);
			Nine nine = PROFILES[i].startsWith("profile_card") ? new Nine(9, 9, 9, 9)
					: PROFILES[i].startsWith("button") ? new Nine(13, 7, 13, 7) : null;
			write(img, PROFILES[i], nine);
			if (PROFILES[i].startsWith("profile_card")) card(img, PROFILES[i]);
			if (PROFILES[i].equals("profile_card")) {
				card(tint(img, 0.86, 0.92, 1.06, true), "profile_card_ironman");
				card(tint(img, 0.62, 0.96, 0.98, true), "profile_card_stranded");
				card(tint(img, 0.96, 0.62, 1.08, true), "profile_card_bingo");
			}
			if (PROFILES[i].equals("button_enter")) write(ruby(img), "button_delete", new Nine(13, 7, 13, 7));
		}

		grid("art/raw/hall_icons.png", ICONS, "icon_", 32);
		grid("art/raw/hall_icons_small.png", ICONS, "icon_small_", 16);
		grid("art/raw/hall_pets.png", PETS, "pet_", 0);
	}

	static void grid(String file, String[][] names, String prefix, int canvas) throws IOException {
		BufferedImage sheet = ImageIO.read(new File(file));
		double cw = sheet.getWidth() / (double) names[0].length, ch = sheet.getHeight() / (double) names.length;
		for (Piece p : pieces(sheet)) {
			int col = (int) ((p.x + p.img.getWidth() / 2.0) / cw), row = (int) ((p.y + p.img.getHeight() / 2.0) / ch);
			BufferedImage img = p.img;
			unkey(img);
			if (canvas > 0) img = pad(img, Math.max(canvas, Math.max(img.getWidth(), img.getHeight())));
			write(img, prefix + names[row][col], null);
		}
	}

	record Piece(int x, int y, BufferedImage img) {}

	static List<Piece> pieces(BufferedImage src) {
		int w = src.getWidth(), h = src.getHeight();
		boolean[] seen = new boolean[w * h];
		List<Piece> out = new ArrayList<>();
		for (int start = 0; start < w * h; start++) {
			if (seen[start] || src.getRGB(start % w, start / w) >>> 24 == 0) continue;
			List<Integer> part = new ArrayList<>();
			ArrayDeque<Integer> queue = new ArrayDeque<>();
			queue.add(start);
			seen[start] = true;
			int x0 = w, y0 = h, x1 = 0, y1 = 0;
			while (!queue.isEmpty()) {
				int p = queue.poll(), x = p % w, y = p / w;
				part.add(p);
				x0 = Math.min(x0, x);
				y0 = Math.min(y0, y);
				x1 = Math.max(x1, x);
				y1 = Math.max(y1, y);
				for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
					int nx = x + dx, ny = y + dy;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
					int n = ny * w + nx;
					if (seen[n] || src.getRGB(nx, ny) >>> 24 == 0) continue;
					seen[n] = true;
					queue.add(n);
				}
			}
			if (part.size() < 30) continue;
			BufferedImage img = new BufferedImage(x1 - x0 + 1, y1 - y0 + 1, BufferedImage.TYPE_INT_ARGB);
			for (int p : part) img.setRGB(p % w - x0, p / w - y0, src.getRGB(p % w, p / w));
			out.add(new Piece(x0, y0, img));
		}
		return out;
	}

	static final int BANNER_TOP = 14, BANNER_BODY_END = 58, BANNER_SIDE = 17, BANNER_GEM_X = 21, BANNER_GEM_W = 9;

	static void banner(BufferedImage img) throws IOException {
		int w = img.getWidth(), h = img.getHeight(), mid = w - BANNER_SIDE * 2, bottom = h - BANNER_BODY_END;
		write(img.getSubimage(0, 0, BANNER_SIDE, BANNER_TOP), "banner_top_left", null);
		tile(img.getSubimage(BANNER_SIDE, 0, mid, BANNER_TOP), "banner_top_mid");
		write(img.getSubimage(w - BANNER_SIDE, 0, BANNER_SIDE, BANNER_TOP), "banner_top_right", null);
		tile(copy(img.getSubimage(0, 20, BANNER_SIDE, 2)), "banner_left");
		tile(copy(img.getSubimage(w - BANNER_SIDE, 20, BANNER_SIDE, 2)), "banner_right");
		BufferedImage cloth = new BufferedImage(mid, 2, BufferedImage.TYPE_INT_ARGB);
		for (int x = 0; x < mid; x++) {
			int[] column = new int[BANNER_BODY_END - BANNER_TOP];
			for (int y = BANNER_TOP; y < BANNER_BODY_END; y++) column[y - BANNER_TOP] = img.getRGB(BANNER_SIDE + x, y);
			java.util.Arrays.sort(column, 0, column.length);
			int median = column[column.length / 2];
			cloth.setRGB(x, 0, median);
			cloth.setRGB(x, 1, median);
		}
		tile(cloth, "banner_cloth");
		int gemEnd = BANNER_GEM_X + BANNER_GEM_W;
		write(img.getSubimage(0, BANNER_BODY_END, BANNER_GEM_X, bottom), "banner_bottom_left", null);
		write(img.getSubimage(BANNER_GEM_X, BANNER_BODY_END, BANNER_GEM_W, bottom), "banner_bottom_gem", null);
		write(img.getSubimage(gemEnd, BANNER_BODY_END, w - gemEnd, bottom), "banner_bottom_right", null);
		BufferedImage fill = copy(img.getSubimage(BANNER_GEM_X - 1, BANNER_BODY_END, 1, bottom));
		boolean hem = false, cut = false;
		for (int y = 0; y < bottom; y++) {
			int c = fill.getRGB(0, y), luma = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
			if (luma > 120) hem = true;
			else if (hem && luma < 50 && y > 0 && cut | (fill.getRGB(0, y - 1) >>> 24) > 0) {
				if (cut) fill.setRGB(0, y, 0);
				cut = true;
			}
		}
		tile(fill, "banner_bottom_fill");
	}

	static final int CARD_CORNER_W = 13, CARD_CORNER_H = 21, CARD_SIDE_ROW = 25, CARD_FILL_TOP = 22, CARD_FILL_H = 14;

	static void card(BufferedImage img, String name) throws IOException {
		int w = img.getWidth(), h = img.getHeight(), cw = CARD_CORNER_W, ch = CARD_CORNER_H, mid = w - cw * 2;
		write(img.getSubimage(0, 0, cw, ch), name + "_tl", null);
		write(img.getSubimage(w - cw, 0, cw, ch), name + "_tr", null);
		write(img.getSubimage(0, h - ch, cw, ch), name + "_bl", null);
		write(img.getSubimage(w - cw, h - ch, cw, ch), name + "_br", null);
		write(img.getSubimage(cw, 0, mid, ch), name + "_top", null);
		write(img.getSubimage(cw, h - ch, mid, ch), name + "_bottom", null);
		tile(copy(img.getSubimage(cw, 0, 1, ch)), name + "_top_fill");
		tile(copy(img.getSubimage(cw, h - ch, 1, ch)), name + "_bottom_fill");
		tile(copy(img.getSubimage(0, CARD_SIDE_ROW, cw, 2)), name + "_left");
		tile(copy(img.getSubimage(w - cw, CARD_SIDE_ROW, cw, 2)), name + "_right");
		BufferedImage fill = copy(img.getSubimage(cw, CARD_FILL_TOP, mid, CARD_FILL_H));
		tile(fill, name + "_fill");
		if (name.endsWith("_empty") || name.endsWith("_locked")) {
			int[] wood = new int[mid * CARD_FILL_H];
			fill.getRGB(0, 0, mid, CARD_FILL_H, wood, 0, mid);
			int r = 0, g = 0, b = 0;
			for (int c : wood) {
				r += c >> 16 & 255;
				g += c >> 8 & 255;
				b += c & 255;
			}
			r /= wood.length;
			g /= wood.length;
			b /= wood.length;
			int top = CARD_FILL_TOP + CARD_FILL_H, bottom = h - ch;
			int minX = w, maxX = -1, minY = h, maxY = -1;
			for (int y = top; y < bottom; y++) for (int x = cw - 3; x < w - cw + 3; x++) {
				int c = img.getRGB(x, y), d = Math.abs((c >> 16 & 255) - r) + Math.abs((c >> 8 & 255) - g) + Math.abs((c & 255) - b);
				if (d < 70) continue;
				minX = Math.min(minX, x);
				maxX = Math.max(maxX, x);
				minY = Math.min(minY, y);
				maxY = Math.max(maxY, y);
			}
			BufferedImage icon = copy(img.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1));
			for (int y = 0; y < icon.getHeight(); y++) for (int x = 0; x < icon.getWidth(); x++) {
				int c = icon.getRGB(x, y), d = Math.abs((c >> 16 & 255) - r) + Math.abs((c >> 8 & 255) - g) + Math.abs((c & 255) - b);
				if (d < 70) icon.setRGB(x, y, 0);
			}
			write(icon, name + "_icon", null);
		}
	}

	static BufferedImage tint(BufferedImage src, double r, double g, double b, boolean contrast) {
		BufferedImage out = copy(src);
		for (int y = 0; y < out.getHeight(); y++) for (int x = 0; x < out.getWidth(); x++) {
			int c = out.getRGB(x, y);
			if ((c >>> 24) == 0) continue;
			double l = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10.0;
			if (contrast) l = Math.min(255, Math.pow(l / 255, 0.85) * 255 * 1.08);
			out.setRGB(x, y, c & 0xFF000000 | channel(l * r) << 16 | channel(l * g) << 8 | channel(l * b));
		}
		return out;
	}

	static BufferedImage ruby(BufferedImage src) {
		BufferedImage out = copy(src);
		for (int y = 0; y < out.getHeight(); y++) for (int x = 0; x < out.getWidth(); x++) {
			int c = out.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
			if ((c >>> 24) == 0) continue;
			if (g > r) {
				int t = r;
				r = g;
				g = t;
			} else if ((r * 3 + g * 6 + b) / 10 < 90) {
				r = channel(r * 1.2);
				g = channel(g * 0.5);
				b = channel(b * 0.55);
			}
			out.setRGB(x, y, c & 0xFF000000 | r << 16 | g << 8 | b);
		}
		return out;
	}

	static int channel(double v) {
		return (int) Math.max(0, Math.min(255, Math.round(v)));
	}

	static BufferedImage copy(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		out.getGraphics().drawImage(src, 0, 0, null);
		return out;
	}

	static void tile(BufferedImage img, String name) throws IOException {
		ImageIO.write(copy(img), "png", OUT.resolve(name + ".png").toFile());
		Files.writeString(OUT.resolve(name + ".png.mcmeta"), """
				{
				  "gui": {
				    "scaling": { "type": "tile", "width": %d, "height": %d }
				  }
				}
				""".formatted(img.getWidth(), img.getHeight()));
	}

	static void unkey(BufferedImage img) {
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
			int c = img.getRGB(x, y), r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
			if (g > 160 && r < 110 && b < 110 && g > r * 2 && g > b * 2) img.setRGB(x, y, 0);
		}
	}

	static BufferedImage pad(BufferedImage src, int size) {
		BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		out.getGraphics().drawImage(src, (size - src.getWidth()) / 2, (size - src.getHeight()) / 2, null);
		return out;
	}

	static void write(BufferedImage img, String name, Nine nine) throws IOException {
		ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
		Path meta = OUT.resolve(name + ".png.mcmeta");
		if (nine == null) {
			Files.deleteIfExists(meta);
			return;
		}
		Files.writeString(meta, """
				{
				  "gui": {
				    "scaling": { "type": "nine_slice", "width": %d, "height": %d, "stretch_inner": false,
				      "border": { "left": %d, "top": %d, "right": %d, "bottom": %d } }
				  }
				}
				""".formatted(img.getWidth(), img.getHeight(), nine.left, nine.top, nine.right, nine.bottom));
	}
}
