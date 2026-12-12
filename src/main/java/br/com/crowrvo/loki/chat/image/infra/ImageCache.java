package br.com.crowrvo.loki.chat.image.infra;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import br.com.crowrvo.loki.shared.render.Textures;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.util.Iterator;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class ImageCache {
	public enum State { LOADING, READY, FAILED }

	public static final class Entry {
		public volatile State state = State.LOADING;
		public Identifier texture;
		public int width, height;
	}

	private static final int MAX_ENTRIES = 32;
	private static final int MAX_BYTES = 8 * 1024 * 1024;
	private static final int MAX_SIDE = 512;
	private static final long MAX_SOURCE_PIXELS = 50_000_000L;
	private static final AtomicInteger COUNTER = new AtomicInteger();
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(8))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();

	private static final Map<String, Entry> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, ImageCache.Entry> eldest) {
			if (size() <= MAX_ENTRIES) return false;
			ImageCache.Entry e = eldest.getValue();
			if (e.texture != null) Textures.release(e.texture);
			return true;
		}
	};

	public static Entry get(String url) {
		Entry e = CACHE.get(url);
		if (e != null) return e;
		Entry created = new Entry();
		CACHE.put(url, created);
		fetch(url, created);
		return created;
	}

	private static void fetch(String url, Entry entry) {
		HttpRequest req;
		try {
			URI uri = URI.create(url);
			if (!"https".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("https only");
			req = HttpRequest.newBuilder(uri)
					.timeout(Duration.ofSeconds(10))
					.header("User-Agent", "loki-mod")
					.GET().build();
		} catch (IllegalArgumentException ex) {
			entry.state = State.FAILED;
			return;
		}
		HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofInputStream()).thenAccept(res -> {
			try (InputStream in = res.body()) {
				if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
				byte[] data = in.readNBytes(MAX_BYTES + 1);
				if (data.length > MAX_BYTES) throw new IllegalStateException("image too large");
				byte[] png = toPng(data);
				Minecraft.getInstance().execute(() -> upload(entry, png));
			} catch (Exception ex) {
				entry.state = State.FAILED;
			}
		}).exceptionally(ex -> {
			entry.state = State.FAILED;
			return null;
		});
	}

	private static byte[] toPng(byte[] data) throws Exception {
		BufferedImage src;
		try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
			Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
			if (!readers.hasNext()) throw new IllegalStateException("unsupported format");
			ImageReader reader = readers.next();
			try {
				reader.setInput(iis, true, true);
				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				if (width <= 0 || height <= 0 || (long) width * height > MAX_SOURCE_PIXELS) {
					throw new IllegalStateException("image dimensions too large");
				}
				ImageReadParam param = reader.getDefaultReadParam();
				int step = Math.max(1, Math.max(width, height) / (MAX_SIDE * 2));
				param.setSourceSubsampling(step, step, 0, 0);
				src = reader.read(0, param);
			} finally {
				reader.dispose();
			}
		}
		double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(src.getWidth(), src.getHeight()));
		int w = Math.max(1, (int) (src.getWidth() * scale));
		int h = Math.max(1, (int) (src.getHeight() * scale));
		BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = dst.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(src, 0, 0, w, h, null);
		g.dispose();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(dst, "png", out);
		return out.toByteArray();
	}

	private static void upload(Entry entry, byte[] png) {
		if (!CACHE.containsValue(entry)) return;
		try {
			NativeImage img = NativeImage.read(png);
			Identifier id = Identifier.fromNamespaceAndPath("loki", "img/" + COUNTER.incrementAndGet());
			entry.width = img.getWidth();
			entry.height = img.getHeight();
			Textures.put(id, img);
			entry.texture = id;
			entry.state = State.READY;
		} catch (Exception ex) {
			entry.state = State.FAILED;
		}
	}

	private ImageCache() {}
}
