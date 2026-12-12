import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ArtSprites {
	static final Path IN = Path.of("art/pieces");
	static final Path OUT = Path.of("src/main/resources/assets/loki/textures/gui/sprites");

	public static void main(String[] args) throws IOException {
		Files.createDirectories(OUT);
		tiled("h1_0", "button", 3);
		tiled("h1_1", "button_hover", 3);
		tiled("h1_2", "button_selected", 3);
		inset();
		cloth();
		tiled("s1_4", "field", 5);
		BufferedImage frame = read("s1_5");
		write(hollow(frame, frame.getWidth() / 2, frame.getHeight() / 2), "frame", 6);
		tiled("s1_6", "frame_purple", 6);
		panel();
		logo();
		hud();
	}

	static void panel() throws IOException {
		BufferedImage src = read("panel_0");
		int w = src.getWidth(), h = src.getHeight(), border = 22;
		int crestW = 32, crestH = border, cx = w / 2 - crestW / 2;

		BufferedImage crest = new BufferedImage(crestW, crestH, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < crestH; y++) for (int x = 0; x < crestW; x++) crest.setRGB(x, y, src.getRGB(cx + x, y));
		ImageIO.write(crest, "png", OUT.resolve("panel_crest.png").toFile());

		BufferedImage panel = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) panel.setRGB(x, y, src.getRGB(x, y));
		int plain = border + 2;
		for (int y = 0; y < crestH; y++) for (int x = 0; x < crestW; x++) panel.setRGB(cx + x, y, src.getRGB(plain + x % 8, y));
		write(panel, "panel", border);
	}

	static void inset() throws IOException {
		BufferedImage img = read("s1_3");
		int border = 6, w = img.getWidth(), h = img.getHeight();
		for (int y = border; y < h - border; y++) for (int x = border; x < w - border; x++) img.setRGB(x, y, 0);
		write(img, "inset", border);
	}

	static void cloth() throws IOException {
		int s = 32;
		BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
		java.util.Random noise = new java.util.Random(4);
		for (int y = 0; y < s; y++) {
			for (int x = 0; x < s; x++) {
				int v = ((x / 2 + y / 2) % 2 == 0 ? 4 : -3) + ((x + y) % 4 == 0 ? -5 : 0) + noise.nextInt(4) - 2;
				img.setRGB(x, y, 0xFF000000 | clamp(62 + v) << 16 | clamp(13 + v / 2) << 8 | clamp(18 + v / 2));
			}
		}
		ImageIO.write(img, "png", OUT.resolve("cloth.png").toFile());
		Files.writeString(OUT.resolve("cloth.png.mcmeta"), """
				{
				  "gui": {
				    "scaling": { "type": "tile", "width": %d, "height": %d }
				  }
				}
				""".formatted(s, s));
	}

	static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}

	static void logo() throws IOException {
		BufferedImage src = ImageIO.read(Path.of("art/px/logo_16.png").toFile());
		int w = src.getWidth(), h = src.getHeight();
		int emblemEnd = 0;
		while (emblemEnd < w && !emptyColumn(src, emblemEnd)) emblemEnd++;
		int wordStart = emblemEnd;
		while (wordStart < w && emptyColumn(src, wordStart)) wordStart++;
		int gap = 4, outW = emblemEnd + gap + (w - wordStart);
		BufferedImage out = new BufferedImage(outW, h, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < emblemEnd; x++) out.setRGB(x, y, src.getRGB(x, y));
			for (int x = wordStart; x < w; x++) out.setRGB(emblemEnd + gap + x - wordStart, y, src.getRGB(x, y));
		}
		clean(out);
		ImageIO.write(out, "png", OUT.resolve("logo.png").toFile());
		System.out.println("logo " + outW + "x" + h);
	}

	static boolean emptyColumn(BufferedImage img, int x) {
		for (int y = 0; y < img.getHeight(); y++) if ((img.getRGB(x, y) >>> 24) != 0) return false;
		return true;
	}

	static void hud() throws IOException {
		bars(hollow(read("hud_0"), 68, 6), "hud_bar", 12, 3, 12, 3);
		bars(hollow(read("hud_1"), 68, 3), "hud_bar_thin", 8, 2, 9, 2);
		String[] icons = {"icon_health", "icon_mana", "icon_defense", "icon_xp", "icon_air", "icon_food"};
		for (int i = 0; i < icons.length; i++) plain(read("hud_" + (i + 2)), icons[i]);
		plain(hollow(read("hud_8"), 11, 11), "hud_socket");
		vitalityIcon();
		plain(read("hotbar_0"), "hotbar_slot");
		plain(read("hotbar_1"), "hotbar_selected");
		plain(read("hotbar_1").getSubimage(0, 0, 22, 7), "hotbar_gem");
		wideSocket(hollow(read("hud_8"), 11, 11));
		plain(read("hotbar_2"), "hotbar_cap_left");
		plain(read("hotbar_3"), "hotbar_cap_right");
	}

	static void vitalityIcon() throws IOException {
		if (Files.exists(IN.resolve("vitality_0.png"))) {
			plain(read("vitality_0"), "icon_vitality");
			return;
		}
		BufferedImage img = read("hud_2");
		for (int y = 0; y < img.getHeight(); y++) {
			for (int x = 0; x < img.getWidth(); x++) {
				int c = img.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
				if (r > 120 && r > g * 2 && r > b * 2) img.setRGB(x, y, (c & 0xFF000000) | r << 16 | g << 8 | Math.min(255, b + r * 3 / 5));
			}
		}
		plain(img, "icon_vitality");
	}

	static void wideSocket(BufferedImage img) throws IOException {
		bars(img, "hud_socket_wide", 10, 10, 10, 10);
	}

	static void plain(BufferedImage img, String name) throws IOException {
		clean(img);
		ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
	}

	static void bars(BufferedImage img, String name, int left, int top, int right, int bottom) throws IOException {
		clean(img);
		ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
		Files.writeString(OUT.resolve(name + ".png.mcmeta"), """
				{
				  "gui": {
				    "scaling": {
				      "type": "nine_slice", "width": %d, "height": %d, "stretch_inner": false,
				      "border": { "left": %d, "top": %d, "right": %d, "bottom": %d }
				    }
				  }
				}
				""".formatted(img.getWidth(), img.getHeight(), left, top, right, bottom));
	}

	static void tiled(String piece, String name, int border) throws IOException {
		write(read(piece), name, border);
	}

	static BufferedImage read(String piece) throws IOException {
		return ImageIO.read(IN.resolve(piece + ".png").toFile());
	}

	static void clean(BufferedImage img) {
		for (int pass = 0; pass < 2; pass++) {
			for (int y = 0; y < img.getHeight(); y++) {
				for (int x = 0; x < img.getWidth(); x++) {
					int c = img.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
					if ((c >>> 24) != 0 && g > 70 && g > r + 20 && g > b + 20 && touchesClear(img, x, y)) img.setRGB(x, y, 0);
				}
			}
		}
	}

	static boolean touchesClear(BufferedImage img, int x, int y) {
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			int nx = x + d[0], ny = y + d[1];
			if (nx < 0 || ny < 0 || nx >= img.getWidth() || ny >= img.getHeight() || (img.getRGB(nx, ny) >>> 24) == 0) return true;
		}
		return false;
	}

	static void write(BufferedImage img, String name, int border) throws IOException {
		clean(img);
		ImageIO.write(img, "png", OUT.resolve(name + ".png").toFile());
		Files.writeString(OUT.resolve(name + ".png.mcmeta"), """
				{
				  "gui": {
				    "scaling": { "type": "nine_slice", "width": %d, "height": %d, "border": %d, "stretch_inner": false }
				  }
				}
				""".formatted(img.getWidth(), img.getHeight(), border));
	}

	static BufferedImage hollow(BufferedImage img, int x, int y) {
		java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
		queue.add(new int[]{x, y});
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			if (p[0] < 0 || p[1] < 0 || p[0] >= img.getWidth() || p[1] >= img.getHeight()) continue;
			int c = img.getRGB(p[0], p[1]);
			if (c >>> 24 != 255 || Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) >= 60) continue;
			img.setRGB(p[0], p[1], 0);
			queue.add(new int[]{p[0] + 1, p[1]});
			queue.add(new int[]{p[0] - 1, p[1]});
			queue.add(new int[]{p[0], p[1] + 1});
			queue.add(new int[]{p[0], p[1] - 1});
		}
		return img;
	}
}
