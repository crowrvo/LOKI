import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public class Unpack {
	static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz!#$%&()*+,/:;";

	public static void main(String[] args) throws Exception {
		String[] parts = Files.readString(Path.of(args[0])).strip().replace("\"", "").split("[|]");
		String[] size = parts[0].split("x");
		int w = Integer.parseInt(size[0]), h = Integer.parseInt(size[1]);
		int[] palette = new int[parts[1].length() / 6];
		for (int i = 0; i < palette.length; i++) palette[i] = 0xFF000000 | Integer.parseInt(parts[1].substring(i * 6, i * 6 + 6), 16);
		BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		String px = parts[2];
		int p = 0;
		for (int i = 0; i < px.length(); ) {
			char c = px.charAt(i++);
			int j = i;
			while (j < px.length() && Character.isDigit(px.charAt(j))) j++;
			int run = j > i ? Integer.parseInt(px.substring(i, j)) : 1;
			i = j;
			int argb = c == '.' ? 0 : palette[ALPHABET.indexOf(c)];
			for (int k = 0; k < run; k++, p++) img.setRGB(p % w, p / w, argb);
		}
		if (p != w * h) throw new IllegalStateException("decoded " + p + " pixels, expected " + w * h);
		ImageIO.write(img, "png", new File(args[1]));
	}
}
