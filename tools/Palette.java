import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Palette {
	static final Path SPRITES = Path.of("src/main/resources/assets/loki/textures/gui/sprites");
	static final Path PREVIEW = Path.of("art/preview");
	static final Path TXT = Path.of("art/palette.txt");
	static final int[] ACCENTS = {
			0x1E6B2A, 0x2FB34A, 0x8BE36A, 0x7A1420, 0xC8283C, 0xFF6A6A, 0x1E3E8A, 0x2F6BD8, 0x7FB0FF,
			0x5A2A8A, 0x9B59E8, 0xD0A0FF, 0x1E7A88, 0x35C8D8, 0xAEEBFF, 0x555555, 0xAAAAAA, 0xFFFFFF};

	public static void main(String[] args) throws IOException {
		int size = args.length > 0 ? Integer.parseInt(args[0]) : 24;
		List<Path> files;
		try (Stream<Path> s = Files.walk(SPRITES)) {
			files = s.filter(f -> f.toString().endsWith(".png")).sorted().toList();
		}
		Map<Integer, Integer> histogram = new HashMap<>();
		for (Path f : files) {
			BufferedImage img = ImageIO.read(f.toFile());
			for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
				int c = img.getRGB(x, y);
				if (c >>> 24 >= 128 && distance(nearest(ACCENTS, c & 0xFFFFFF), c & 0xFFFFFF) > 6000) histogram.merge(c & 0xFFFFFF, 1, Integer::sum);
			}
		}
		int[] palette = Files.exists(TXT) ? read() : IntStream.concat(IntStream.of(medianCut(histogram, size)), IntStream.of(ACCENTS)).toArray();
		if (!Files.exists(TXT)) write(palette);
		swatches(palette);

		double error = 0;
		long pixels = 0;
		for (Path f : files) {
			BufferedImage img = ImageIO.read(f.toFile());
			BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
			for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
				int c = img.getRGB(x, y);
				if (c >>> 24 == 0) continue;
				int q = nearest(palette, c & 0xFFFFFF);
				error += Math.sqrt(distance(q, c & 0xFFFFFF));
				pixels++;
				out.setRGB(x, y, c & 0xFF000000 | q);
			}
			Path target = PREVIEW.resolve(SPRITES.relativize(f));
			Files.createDirectories(target.getParent());
			ImageIO.write(out, "png", target.toFile());
		}
		System.out.printf("%d cores distintas hoje -> %d na paleta; erro médio %.1f (0-441) em %d sprites; prévia em %s%n",
				histogram.size(), palette.length, error / Math.max(1, pixels), files.size(), PREVIEW);
	}

	record Box(List<int[]> colors) {
		int channel() {
			int best = 0, range = -1;
			for (int ch = 0; ch < 3; ch++) {
				int lo = 255, hi = 0;
				for (int[] c : colors) {
					lo = Math.min(lo, c[ch]);
					hi = Math.max(hi, c[ch]);
				}
				if (hi - lo > range) {
					range = hi - lo;
					best = ch;
				}
			}
			return range <= 0 ? -1 : best;
		}

		long weight() {
			long w = 0;
			for (int[] c : colors) w += c[3];
			return w;
		}
	}

	static int[] medianCut(Map<Integer, Integer> histogram, int size) {
		List<int[]> all = new ArrayList<>();
		histogram.forEach((rgb, n) -> all.add(new int[] {rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, n}));
		List<Box> boxes = new ArrayList<>(List.of(new Box(all)));
		while (boxes.size() < size) {
			Box pick = boxes.stream().filter(b -> b.colors.size() > 1 && b.channel() >= 0)
					.max(Comparator.comparingLong(Box::weight)).orElse(null);
			if (pick == null) break;
			int ch = pick.channel();
			List<int[]> sorted = new ArrayList<>(pick.colors);
			sorted.sort(Comparator.comparingInt(c -> c[ch]));
			long half = pick.weight() / 2, acc = 0;
			int cut = 1;
			for (int i = 0; i < sorted.size() - 1; i++) {
				acc += sorted.get(i)[3];
				if (acc >= half) {
					cut = i + 1;
					break;
				}
			}
			boxes.remove(pick);
			boxes.add(new Box(sorted.subList(0, cut)));
			boxes.add(new Box(sorted.subList(cut, sorted.size())));
		}
		return boxes.stream().mapToInt(b -> {
			long r = 0, g = 0, bl = 0, w = b.weight();
			for (int[] c : b.colors) {
				r += (long) c[0] * c[3];
				g += (long) c[1] * c[3];
				bl += (long) c[2] * c[3];
			}
			return (int) (r / w) << 16 | (int) (g / w) << 8 | (int) (bl / w);
		}).sorted().toArray();
	}

	static int nearest(int[] palette, int rgb) {
		int best = palette[0];
		long bestD = Long.MAX_VALUE;
		for (int p : palette) {
			long d = distance(p, rgb);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	static long distance(int a, int b) {
		long dr = (a >> 16 & 255) - (b >> 16 & 255), dg = (a >> 8 & 255) - (b >> 8 & 255), db = (a & 255) - (b & 255);
		return 2 * dr * dr + 4 * dg * dg + 3 * db * db;
	}

	static int[] read() throws IOException {
		return Files.readAllLines(TXT).stream().map(String::trim).filter(l -> l.matches("#?[0-9a-fA-F]{6}"))
				.mapToInt(l -> Integer.parseInt(l.replace("#", ""), 16)).toArray();
	}

	static void write(int[] palette) throws IOException {
		StringBuilder sb = new StringBuilder();
		for (int p : palette) sb.append(String.format("#%06X%n", p));
		Files.writeString(TXT, sb.toString());
	}

	static void swatches(int[] palette) throws IOException {
		int cell = 16, cols = 8, rows = (palette.length + cols - 1) / cols;
		BufferedImage img = new BufferedImage(cols * cell, rows * cell, BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < palette.length; i++) {
			for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) img.setRGB(i % cols * cell + x, i / cols * cell + y, 0xFF000000 | palette[i]);
		}
		ImageIO.write(img, "png", Path.of("art/palette.png").toFile());
	}
}
