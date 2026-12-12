import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

// art/raw/shop_<npc>.png (GPT, 2:3, green #00FF00 background) -> sprites/shop/npc_<npc>.png, 84x126.
// The NPC name is the NEU id in lower case without _npc (GOLEMSMITH_GERTRUDE_NPC -> golemsmith_gertrude).
public class ShopPortraits {
	static final int W = 84, H = 126;
	static final Path OUT = Path.of("src/main/resources/assets/loki/textures/gui/sprites/shop");

	public static void main(String[] args) throws Exception {
		Files.createDirectories(OUT);
		File[] raws = new File("art/raw").listFiles((d, n) -> n.startsWith("shop_") && n.endsWith(".png"));
		if (raws == null) return;
		for (File raw : raws) {
			String name = raw.getName().substring(5, raw.getName().length() - 4);
			BufferedImage src = ImageIO.read(raw);
			File grid = File.createTempFile("shop_", ".png");
			Pixelate.main(new String[] {raw.getPath(), grid.getPath(), Double.toString(src.getWidth() / (double) W)});
			BufferedImage px = ImageIO.read(grid);
			grid.delete();
			BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
			int ox = (W - px.getWidth()) / 2, oy = H - px.getHeight();
			for (int y = 0; y < px.getHeight(); y++) {
				for (int x = 0; x < px.getWidth(); x++) {
					int c = px.getRGB(x, y), tx = x + ox, ty = y + oy;
					if (tx < 0 || ty < 0 || tx >= W || ty >= H || c >>> 24 == 0 || green(c)) continue;
					out.setRGB(tx, ty, c);
				}
			}
			File dest = OUT.resolve("npc_" + name + ".png").toFile();
			ImageIO.write(out, "png", dest);
			System.out.println(raw.getName() + " -> " + dest + " (" + px.getWidth() + "x" + px.getHeight() + ")");
		}
	}

	static boolean green(int c) {
		int r = c >> 16 & 0xFF, g = c >> 8 & 0xFF, b = c & 0xFF;
		return g > 150 && g > r * 2 && g > b * 2;
	}
}
