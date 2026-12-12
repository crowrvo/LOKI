import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MirrorSprites {
	static final String OUT = "src/main/resources/assets/loki/textures/gui/sprites/hall/";

	record Box(int x0, int y0, int x1, int y1, int area) {}

	public static void main(String[] args) throws Exception {
		BufferedImage src = ImageIO.read(new File(args.length > 0 ? args[0] : "art/raw/hall_mirror.png"));
		int bg = src.getRGB(4, 4);
		List<Box> boxes = objects(src, bg);
		boxes.sort(Comparator.comparingInt(Box::x0));
		write(reduce(src, boxes.get(0), 24, 44, bg), OUT + "mirror.png");
		write(reduce(src, boxes.get(1), 17, 17, bg), OUT + "icon_small_mirror.png");
	}

	static void write(BufferedImage img, String path) throws Exception {
		ImageIO.write(img, "png", new File(path));
		System.out.println(path + " " + img.getWidth() + "x" + img.getHeight());
	}

	static boolean isBg(int argb, int bg) {
		return dist(argb, bg) < 90 || green(argb);
	}

	static boolean green(int c) {
		int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		return g > 90 && g > r + 25 && g > b + 15;
	}

	static boolean glass(int c) {
		int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		return r > 170 && b > 170 && g < 140;
	}

	static int dist(int a, int b) {
		int dr = (a >> 16 & 255) - (b >> 16 & 255), dg = (a >> 8 & 255) - (b >> 8 & 255), db = (a & 255) - (b & 255);
		return (int) Math.sqrt(dr * dr + dg * dg + db * db);
	}

	static List<Box> objects(BufferedImage src, int bg) {
		int w = src.getWidth(), h = src.getHeight();
		boolean[] seen = new boolean[w * h];
		List<Box> out = new ArrayList<>();
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			if (seen[y * w + x] || isBg(src.getRGB(x, y), bg)) continue;
			int x0 = x, y0 = y, x1 = x, y1 = y, area = 0;
			ArrayDeque<int[]> q = new ArrayDeque<>();
			q.add(new int[]{x, y});
			seen[y * w + x] = true;
			while (!q.isEmpty()) {
				int[] p = q.poll();
				area++;
				x0 = Math.min(x0, p[0]); y0 = Math.min(y0, p[1]); x1 = Math.max(x1, p[0]); y1 = Math.max(y1, p[1]);
				for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
					int nx = p[0] + d[0], ny = p[1] + d[1];
					if (nx < 0 || ny < 0 || nx >= w || ny >= h || seen[ny * w + nx] || isBg(src.getRGB(nx, ny), bg)) continue;
					seen[ny * w + nx] = true;
					q.add(new int[]{nx, ny});
				}
			}
			if (area > 2000) out.add(new Box(x0, y0, x1, y1, area));
		}
		out.sort(Comparator.comparingInt(Box::area).reversed());
		return out.subList(0, 2);
	}

	static BufferedImage reduce(BufferedImage src, Box b, int tw, int th, int bg) {
		BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
		double sw = (b.x1() - b.x0() + 1) / (double) tw, sh = (b.y1() - b.y0() + 1) / (double) th;
		for (int ty = 0; ty < th; ty++) for (int tx = 0; tx < tw; tx++) {
			int ax = (int) (b.x0() + tx * sw), bx = (int) (b.x0() + (tx + 1) * sw), ay = (int) (b.y0() + ty * sh), by = (int) (b.y0() + (ty + 1) * sh);
			int empty = 0, total = 0;
			Map<Integer, int[]> buckets = new HashMap<>();
			for (int y = ay; y < by; y++) for (int x = ax; x < bx; x++) {
				int c = src.getRGB(x, y);
				total++;
				if (isBg(c, bg) || glass(c)) {
					empty++;
					continue;
				}
				int key = (c >> 21 & 7) << 6 | (c >> 13 & 7) << 3 | (c >> 5 & 7);
				int[] acc = buckets.computeIfAbsent(key, k -> new int[4]);
				acc[0]++; acc[1] += c >> 16 & 255; acc[2] += c >> 8 & 255; acc[3] += c & 255;
			}
			if (empty * 2 >= total || buckets.isEmpty()) continue;
			int[] best = buckets.values().stream().max(Comparator.comparingDouble(MirrorSprites::weight)).get();
			out.setRGB(tx, ty, 0xFF000000 | best[1] / best[0] << 16 | best[2] / best[0] << 8 | best[3] / best[0]);
		}
		return out;
	}

	static double weight(int[] acc) {
		int r = acc[1] / acc[0], g = acc[2] / acc[0], b = acc[3] / acc[0];
		boolean gold = r > 140 && g > 90 && b < 100 && r > b + 60;
		boolean gem = b > 120 && r > 90 && g < 90;
		return acc[0] * (gold ? 2.2 : gem ? 1.8 : 1);
	}
}
