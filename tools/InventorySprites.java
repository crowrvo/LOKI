import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class InventorySprites {
	static final String OUT = "src/main/resources/assets/loki/textures/gui/sprites";
	static final Object[][] PIECES = {
			{"inv_slot", 18, 18}, {"inv_result", 26, 26}, {"inv_arrow", 22, 12}, {"inv_helmet", 18, 18},
			{"inv_chestplate", 18, 18}, {"inv_leggings", 18, 18}, {"inv_boots", 18, 18}, {"inv_shield", 18, 18},
			{"codex_crafting", 16, 16}, {"codex_forge", 16, 16}, {"codex_npc", 16, 16}, {"codex_drops", 16, 16},
			{"codex_prev", 12, 10}, {"codex_next", 12, 10}, {"codex_back", 12, 11}, {"codex_search", 11, 12}};

	public static void main(String[] args) throws Exception {
		BufferedImage img = ImageIO.read(new File("art/raw/inventory.png"));
		int cw = img.getWidth() / 4, ch = img.getHeight() / 4;
		ImageIO.write(resize(ImageIO.read(new File("art/raw/planks.png")), 56, 56), "png", new File(OUT, "planks.png"));
		BufferedImage slot = resize(ImageIO.read(new File(OUT, "hotbar_slot.png")), 18, 18);
		for (int y = 3; y < 15; y++) for (int x = 3; x < 15; x++) slot.setRGB(x, y, 0);
		for (int i = 0; i < PIECES.length; i++) {
			String name = (String) PIECES[i][0];
			if (name.equals("inv_slot")) {
				ImageIO.write(slot, "png", new File(OUT, name + ".png"));
				continue;
			}
			BufferedImage cell = copy(img.getSubimage(i % 4 * cw, i / 4 * ch, cw, ch));
			unkey(cell);
			BufferedImage piece = trim(despeck(cell));
			if (MARKERS.contains(name)) {
				ImageIO.write(engrave(slot, piece), "png", new File(OUT, name + ".png"));
				continue;
			}
			ImageIO.write(resize(piece, (int) PIECES[i][1], (int) PIECES[i][2]), "png", new File(OUT, name + ".png"));
		}
		notice();
	}

	static void notice() throws Exception {
		BufferedImage img = copy(ImageIO.read(new File("art/raw/notice.png")));
		unkey(img);
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
			int c = img.getRGB(x, y), r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
			if (g > r + 8 && g > b + 8) img.setRGB(x, y, 0);
		}
		var parts = parts(img);
		parts.sort((a, b) -> b[2] * b[3] - a[2] * a[3]);
		int[] note = null, header = null;
		var small = new ArrayList<int[]>();
		for (int[] p : parts) {
			if (header == null && p[2] > p[3] * 4) header = p;
			else if (note == null) note = p;
			else small.add(p);
		}
		int[] seal = small.get(0), nail = small.get(1);
		int hw = header[2] * 20 / header[3];
		ImageIO.write(resize(sub(img, header), hw, 20), "png", new File(OUT, "notice_header.png"));
		ImageIO.write(sub(img, note), "png", new File(OUT, "notice_note.png"));
		ImageIO.write(resize(sub(img, seal), 20, 20 * seal[3] / seal[2]), "png", new File(OUT, "notice_seal.png"));
		ImageIO.write(resize(sub(img, nail), 9, 9), "png", new File(OUT, "notice_nail.png"));
		System.out.printf("note %dx%d, header %dx20%n", note[2], note[3], hw);
	}

	static BufferedImage sub(BufferedImage img, int[] box) {
		return img.getSubimage(box[0], box[1], box[2], box[3]);
	}

	static java.util.List<int[]> parts(BufferedImage src) {
		int w = src.getWidth(), h = src.getHeight();
		boolean[] seen = new boolean[w * h];
		var out = new ArrayList<int[]>();
		for (int start = 0; start < w * h; start++) {
			if (seen[start] || src.getRGB(start % w, start / w) >>> 24 == 0) continue;
			int x0 = w, y0 = h, x1 = 0, y1 = 0, n = 0;
			var queue = new ArrayDeque<Integer>();
			queue.add(start);
			seen[start] = true;
			while (!queue.isEmpty()) {
				int p = queue.poll(), x = p % w, y = p / w;
				n++;
				x0 = Math.min(x0, x);
				y0 = Math.min(y0, y);
				x1 = Math.max(x1, x);
				y1 = Math.max(y1, y);
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int nx = x + d[0], ny = y + d[1], q = ny * w + nx;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h || seen[q] || src.getRGB(nx, ny) >>> 24 == 0) continue;
					seen[q] = true;
					queue.add(q);
				}
			}
			if (n >= 30) out.add(new int[] {x0, y0, x1 - x0 + 1, y1 - y0 + 1});
		}
		return out;
	}

	static final java.util.Set<String> MARKERS = java.util.Set.of("inv_helmet", "inv_chestplate", "inv_leggings", "inv_boots", "inv_shield");
	static final int ENGRAVING = 0xC8A060;

	static BufferedImage engrave(BufferedImage slot, BufferedImage tile) {
		int w = tile.getWidth(), h = tile.getHeight(), x0 = w * 15 / 100, y0 = h * 15 / 100;
		int iw = w - 2 * x0, ih = h - 2 * y0;
		int[] lums = new int[iw * ih];
		for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) lums[y * iw + x] = lum(tile.getRGB(x0 + x, y0 + y));
		int[] sorted = lums.clone();
		java.util.Arrays.sort(sorted);
		int cut = sorted[sorted.length / 2] + 40;
		BufferedImage out = copy(slot);
		int n = 14;
		for (int ty = 0; ty < n; ty++) for (int tx = 0; tx < n; tx++) {
			int hit = 0, total = 0;
			for (int y = ty * ih / n; y < (ty + 1) * ih / n; y++) for (int x = tx * iw / n; x < (tx + 1) * iw / n; x++) {
				total++;
				if (lums[y * iw + x] > cut) hit++;
			}
			if (total == 0 || hit == 0) continue;
			double a = Math.min(1, hit * 1.3 / total) * 0.6;
			int base = out.getRGB(2 + tx, 2 + ty);
			if (base >>> 24 == 0) base = CLOTH;
			out.setRGB(2 + tx, 2 + ty, 0xFF000000 | mix(base >> 16 & 255, ENGRAVING >> 16 & 255, a) << 16
					| mix(base >> 8 & 255, ENGRAVING >> 8 & 255, a) << 8 | mix(base & 255, ENGRAVING & 255, a));
		}
		return out;
	}

	static final int CLOTH = 0xFF3E0D12;

	static int mix(int a, int b, double t) {
		return (int) Math.round(a + (b - a) * t);
	}

	static int lum(int c) {
		return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
	}

	static BufferedImage copy(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		out.getGraphics().drawImage(src, 0, 0, null);
		return out;
	}

	static void unkey(BufferedImage img) {
		for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
			int c = img.getRGB(x, y), r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
			if (g > 90 && g > r + 25 && g > b + 25) img.setRGB(x, y, 0);
		}
	}

	static BufferedImage resize(BufferedImage src, int w, int h) {
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		double sx = src.getWidth() / (double) w, sy = src.getHeight() / (double) h;
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			Map<Integer, Integer> votes = new HashMap<>();
			int clear = 0, total = 0;
			for (int yy = (int) (y * sy); yy < Math.max((int) (y * sy) + 1, (int) ((y + 1) * sy)); yy++) {
				for (int xx = (int) (x * sx); xx < Math.max((int) (x * sx) + 1, (int) ((x + 1) * sx)); xx++) {
					int c = src.getRGB(Math.min(xx, src.getWidth() - 1), Math.min(yy, src.getHeight() - 1));
					total++;
					if (c >>> 24 == 0) clear++;
					else votes.merge(c, 1, Integer::sum);
				}
			}
			if (clear * 2 > total || votes.isEmpty()) continue;
			long r = 0, g = 0, b = 0, n = 0;
			for (var e : votes.entrySet()) {
				int c = e.getKey(), k = e.getValue();
				r += (c >> 16 & 0xFF) * k;
				g += (c >> 8 & 0xFF) * k;
				b += (c & 0xFF) * k;
				n += k;
			}
			out.setRGB(x, y, 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n));
		}
		return out;
	}

	static BufferedImage despeck(BufferedImage src) {
		int w = src.getWidth(), h = src.getHeight();
		BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		boolean[] seen = new boolean[w * h];
		for (int start = 0; start < w * h; start++) {
			if (seen[start] || src.getRGB(start % w, start / w) >>> 24 == 0) continue;
			var part = new ArrayList<Integer>();
			var queue = new ArrayDeque<Integer>();
			queue.add(start);
			seen[start] = true;
			while (!queue.isEmpty()) {
				int p = queue.poll(), x = p % w, y = p / w;
				part.add(p);
				for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int nx = x + d[0], ny = y + d[1], n = ny * w + nx;
					if (nx < 0 || ny < 0 || nx >= w || ny >= h || seen[n] || src.getRGB(nx, ny) >>> 24 == 0) continue;
					seen[n] = true;
					queue.add(n);
				}
			}
			if (part.size() >= 8) for (int p : part) out.setRGB(p % w, p / w, src.getRGB(p % w, p / w));
		}
		return out;
	}

	static BufferedImage trim(BufferedImage src) {
		int x0 = src.getWidth(), y0 = src.getHeight(), x1 = -1, y1 = -1;
		for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) if (src.getRGB(x, y) >>> 24 != 0) {
			x0 = Math.min(x0, x);
			y0 = Math.min(y0, y);
			x1 = Math.max(x1, x);
			y1 = Math.max(y1, y);
		}
		return src.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
	}
}
