import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

public class Pixelate {
	public static void main(String[] args) throws Exception {
		BufferedImage src = ImageIO.read(new File(args[0]));
		int w = src.getWidth(), h = src.getHeight();
		double[] colEdges = new double[w], rowEdges = new double[h];
		for (int y = 1; y < h; y++) {
			for (int x = 1; x < w; x++) {
				int c = src.getRGB(x, y);
				colEdges[x] += diff(c, src.getRGB(x - 1, y));
				rowEdges[y] += diff(c, src.getRGB(x, y - 1));
			}
		}
		double period = args.length > 2 ? Double.parseDouble(args[2]) : period(colEdges, rowEdges);
		double px = phase(colEdges, period), py = phase(rowEdges, period);
		System.out.printf("period %.3f, phase %.2f/%.2f%n", period, px, py);

		int cols = (int) Math.floor((w - px) / period), rows = (int) Math.floor((h - py) / period);
		BufferedImage out = new BufferedImage(cols, rows, BufferedImage.TYPE_INT_ARGB);
		int minX = cols, minY = rows, maxX = -1, maxY = -1;
		for (int j = 0; j < rows; j++) {
			for (int i = 0; i < cols; i++) {
				out.setRGB(i, j, cellMedian(src, px + i * period, py + j * period, period));
			}
		}
		keyOutBackground(out);
		for (int j = 0; j < rows; j++) {
			for (int i = 0; i < cols; i++) {
				if ((out.getRGB(i, j) >>> 24) == 0) continue;
				minX = Math.min(minX, i);
				minY = Math.min(minY, j);
				maxX = Math.max(maxX, i);
				maxY = Math.max(maxY, j);
			}
		}
		BufferedImage trimmed = out.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
		ImageIO.write(trimmed, "png", new File(args[1]));
		System.out.println("size " + trimmed.getWidth() + "x" + trimmed.getHeight());
	}

	static double period(double[] a, double[] b) {
		double best = 0;
		double[] score = new double[2000];
		for (int k = 0; k < score.length; k++) {
			double p = 3 + k * 0.01;
			score[k] = strength(a, p) + strength(b, p);
			best = Math.max(best, score[k]);
		}
		for (int k = 0; k < score.length; k++) {
			boolean peak = (k == 0 || score[k] >= score[k - 1]) && (k == score.length - 1 || score[k] >= score[k + 1]);
			if (peak && score[k] > best * 0.8) return 3 + k * 0.01;
		}
		return 3;
	}

	static double strength(double[] e, double p) {
		double re = 0, im = 0, total = 0;
		for (int x = 0; x < e.length; x++) {
			double t = 2 * Math.PI * x / p;
			re += e[x] * Math.cos(t);
			im += e[x] * Math.sin(t);
			total += e[x];
		}
		return Math.hypot(re, im) / total;
	}

	static double phase(double[] e, double p) {
		double re = 0, im = 0;
		for (int x = 0; x < e.length; x++) {
			double t = 2 * Math.PI * x / p;
			re += e[x] * Math.cos(t);
			im += e[x] * Math.sin(t);
		}
		double a = Math.atan2(im, re);
		if (a < 0) a += 2 * Math.PI;
		return a / (2 * Math.PI) * p;
	}

	static int cellMedian(BufferedImage img, double x0, double y0, double p) {
		int ax = (int) Math.ceil(x0 + p * 0.25), bx = (int) Math.floor(x0 + p * 0.75);
		int ay = (int) Math.ceil(y0 + p * 0.25), by = (int) Math.floor(y0 + p * 0.75);
		int n = Math.max(1, (bx - ax + 1) * (by - ay + 1));
		int[] r = new int[n], g = new int[n], b = new int[n];
		int k = 0;
		for (int y = ay; y <= by && y < img.getHeight(); y++) {
			for (int x = ax; x <= bx && x < img.getWidth(); x++) {
				int c = img.getRGB(x, y);
				r[k] = c >> 16 & 255;
				g[k] = c >> 8 & 255;
				b[k] = c & 255;
				k++;
			}
		}
		if (k == 0) return img.getRGB(Math.min(img.getWidth() - 1, (int) x0), Math.min(img.getHeight() - 1, (int) y0));
		return 0xFF000000 | median(r, k) << 16 | median(g, k) << 8 | median(b, k);
	}

	static int median(int[] v, int n) {
		int[] s = Arrays.copyOf(v, n);
		Arrays.sort(s);
		return s[n / 2];
	}

	static void keyOutBackground(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
		for (int x = 0; x < w; x++) { queue.add(new int[]{x, 0}); queue.add(new int[]{x, h - 1}); }
		for (int y = 0; y < h; y++) { queue.add(new int[]{0, y}); queue.add(new int[]{w - 1, y}); }
		while (!queue.isEmpty()) {
			int[] p = queue.poll();
			int x = p[0], y = p[1];
			if (x < 0 || y < 0 || x >= w || y >= h) continue;
			int c = img.getRGB(x, y);
			if ((c >>> 24) == 0 || !isKey(c)) continue;
			img.setRGB(x, y, 0);
			queue.add(new int[]{x + 1, y}); queue.add(new int[]{x - 1, y});
			queue.add(new int[]{x, y + 1}); queue.add(new int[]{x, y - 1});
		}
	}

	static boolean isKey(int c) {
		int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
		return g > 90 && g > r + 25 && g > b + 25;
	}

	static double diff(int a, int b) {
		return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255));
	}
}
