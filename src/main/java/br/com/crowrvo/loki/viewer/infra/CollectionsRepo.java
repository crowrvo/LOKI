package br.com.crowrvo.loki.viewer.infra;

import br.com.crowrvo.loki.viewer.domain.Collections;
import br.com.crowrvo.loki.viewer.domain.Collections.Category;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class CollectionsRepo {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/collections.json");
	private static final String URL = "https://api.hypixel.net/v2/resources/skyblock/collections";
	private static final Duration MAX_AGE = Duration.ofDays(3);
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final AtomicBoolean loading = new AtomicBoolean();
	private static volatile List<Category> categories;
	private static volatile long retryAt;

	public static List<Category> categories() {
		if (categories == null && System.currentTimeMillis() >= retryAt && loading.compareAndSet(false, true)) Thread.ofVirtual().start(CollectionsRepo::load);
		return categories == null ? List.of() : categories;
	}

	private static void load() {
		try {
			boolean fresh = Files.exists(FILE) && Files.getLastModifiedTime(FILE).toInstant().isAfter(java.time.Instant.now().minus(MAX_AGE));
			if (Files.exists(FILE)) categories = parse(Files.readString(FILE, StandardCharsets.UTF_8));
			if (fresh) return;
			HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(30)).header("User-Agent", "LOKI").build();
			HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
			if (res.statusCode() != 200) throw new IllegalStateException("status " + res.statusCode());
			List<Category> parsed = parse(res.body());
			if (parsed.isEmpty()) return;
			categories = parsed;
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, res.body(), StandardCharsets.UTF_8);
		} catch (Exception e) {
			retryAt = System.currentTimeMillis() + 60_000;
			LOG.warn("[LOKI] collections: {}", e.toString());
		} finally {
			loading.set(false);
		}
	}

	private static List<Category> parse(String json) {
		return Collections.parse(JsonParser.parseString(json).getAsJsonObject());
	}

	private CollectionsRepo() {}
}
