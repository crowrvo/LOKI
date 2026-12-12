import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Slice {
	record Box(int x0, int y0, int x1, int y1) {
		int cy() { return (y0 + y1) / 2; }
	}

	public static void main(String[] args) throws Exception {
		BufferedImage img = ImageIO.read(new File(args[0]));
		int w = img.getWidth(), h = img.getHeight();
		boolean[] seen = new boolean[w * h];
		List<Box> boxes = new ArrayList<>();
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				if (seen[y * w + x] || alpha(img, x, y) == 0) continue;
				int x0 = x, y0 = y, x1 = x, y1 = y, count = 0;
				ArrayDeque<int[]> queue = new ArrayDeque<>();
				queue.add(new int[]{x, y});
				seen[y * w + x] = true;
				while (!queue.isEmpty()) {
					int[] p = queue.poll();
					count++;
					x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]);
					y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]);
					for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
						int nx = p[0] + d[0], ny = p[1] + d[1];
						if (nx < 0 || ny < 0 || nx >= w || ny >= h || seen[ny * w + nx] || alpha(img, nx, ny) == 0) continue;
						seen[ny * w + nx] = true;
						queue.add(new int[]{nx, ny});
					}
				}
				if (count >= 30) boxes.add(new Box(x0, y0, x1, y1));
			}
		}
		boxes.sort(Comparator.comparingInt(Box::cy));
		List<List<Box>> rows = new ArrayList<>();
		for (Box b : boxes) {
			if (rows.isEmpty() || Math.abs(rows.getLast().getFirst().cy() - b.cy()) > 8) rows.add(new ArrayList<>());
			rows.getLast().add(b);
		}
		int n = 0;
		for (List<Box> row : rows) {
			row.sort(Comparator.comparingInt(Box::x0));
			for (Box b : row) {
				BufferedImage piece = img.getSubimage(b.x0, b.y0, b.x1 - b.x0 + 1, b.y1 - b.y0 + 1);
				ImageIO.write(piece, "png", new File(args[1], args[2] + "_" + n + ".png"));
				System.out.println(args[2] + "_" + n + " " + piece.getWidth() + "x" + piece.getHeight());
				n++;
			}
		}
	}

	static int alpha(BufferedImage img, int x, int y) {
		return img.getRGB(x, y) >>> 24;
	}
}
