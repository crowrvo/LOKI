package br.com.crowrvo.loki.codex.infra;

import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.domain.WikiText;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class WikiRepo {
	private static final String API = "https://hypixelskyblock.minecraft.wiki/api.php";
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/wiki.json");
	private static final long MAX_AGE_MS = Duration.ofDays(7).toMillis();
	private static final int BATCH = 50;

	private record Page(String text, long at) {}

	private static final Map<String, Page> PAGES = new ConcurrentHashMap<>();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();

	public static String obtaining(String wiki) {
		Page p = wiki.isEmpty() ? null : PAGES.get(wiki);
		return p == null || p.text.isEmpty() ? null : p.text;
	}

	public static boolean fetched(String wiki) {
		return PAGES.containsKey(wiki);
	}

	public static CompletableFuture<String> search(String query) {
		return CompletableFuture.supplyAsync(() -> {
			try {
				var found = JsonParser.parseString(body(request(API + "?action=opensearch&namespace=0&limit=1&redirects=resolve&format=json&search="
						+ enc(query)).GET().build())).getAsJsonArray().get(1).getAsJsonArray();
				if (found.isEmpty()) return null;
				String title = found.get(0).getAsString();
				if (!PAGES.containsKey(title)) {
					fetch(List.of(title));
					save();
				}
				return obtaining(title) != null ? title : null;
			} catch (Exception e) {
				System.err.println("[loki] wiki search failed: " + e);
				return null;
			}
		});
	}

	static void update(Codex codex) {
		load();
		long now = System.currentTimeMillis();
		List<String> stale = new ArrayList<>();
		for (String wiki : codex.unexplainedPages()) {
			Page p = PAGES.get(wiki);
			if (p == null || now - p.at > MAX_AGE_MS) stale.add(wiki);
		}
		if (stale.isEmpty()) return;
		System.out.println("[loki] wiki: fetching obtaining info for " + stale.size() + " pages");
		for (int i = 0; i < stale.size(); i += BATCH) {
			try {
				fetch(stale.subList(i, Math.min(stale.size(), i + BATCH)));
				save();
			} catch (Exception e) {
				System.err.println("[loki] wiki batch failed: " + e);
				return;
			}
		}
	}

	private static void fetch(List<String> wikis) throws Exception {
		Map<String, String> base = new LinkedHashMap<>(), fragment = new HashMap<>();
		for (String w : wikis) {
			int hash = w.indexOf('#');
			base.put(w, hash < 0 ? w : w.substring(0, hash));
			if (hash >= 0) fragment.put(w, w.substring(hash + 1));
		}
		JsonObject query = get("action=query&prop=revisions&rvprop=content&rvslots=main&redirects=1&format=json&formatversion=2&titles="
				+ enc(String.join("|", new java.util.LinkedHashSet<>(base.values())))).getAsJsonObject("query");
		Map<String, String> moved = new HashMap<>(), movedFragment = new HashMap<>(), content = new HashMap<>();
		for (String key : List.of("normalized", "redirects")) {
			if (!query.has(key)) continue;
			for (JsonElement e : query.getAsJsonArray(key)) {
				JsonObject r = e.getAsJsonObject();
				moved.put(r.get("from").getAsString(), r.get("to").getAsString());
				if (r.has("tofragment")) movedFragment.put(r.get("from").getAsString(), r.get("tofragment").getAsString());
			}
		}
		for (JsonElement e : query.getAsJsonArray("pages")) {
			JsonObject p = e.getAsJsonObject();
			if (p.has("revisions")) content.put(p.get("title").getAsString(),
					p.getAsJsonArray("revisions").get(0).getAsJsonObject().getAsJsonObject("slots").getAsJsonObject("main").get("content").getAsString());
		}
		Thread.sleep(1000);

		List<String> keys = new ArrayList<>(), sections = new ArrayList<>(), titles = new ArrayList<>();
		long now = System.currentTimeMillis();
		for (String w : wikis) {
			String title = base.get(w), frag = fragment.get(w);
			for (int hops = 0; moved.containsKey(title) && hops < 3; hops++) {
				if (frag == null) frag = movedFragment.getOrDefault(title, title);
				title = moved.get(title);
			}
			String section = WikiText.section(content.get(title), frag);
			if (section == null) {
				PAGES.put(w, new Page("", now));
				continue;
			}
			keys.add(w);
			sections.add(section);
			titles.add(base.get(w));
		}
		if (keys.isEmpty()) return;
		String form = "action=parse&format=json&formatversion=2&contentmodel=wikitext&prop=text&disableeditsection=1&disablelimitreport=1&title="
				+ WikiText.PAGE + "&text=" + enc(WikiText.batch(sections));
		JsonObject parsed = post(form).getAsJsonObject("parse");
		List<String> texts = WikiText.split(parsed.get("text").getAsString(), titles);
		for (int i = 0; i < keys.size(); i++) PAGES.put(keys.get(i), new Page(texts.get(i) == null ? "" : texts.get(i), now));
		Thread.sleep(1000);
	}

	private static JsonObject get(String params) throws Exception {
		return send(request(API + "?" + params).GET().build());
	}

	private static JsonObject post(String form) throws Exception {
		return send(request(API).header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(form)).build());
	}

	private static HttpRequest.Builder request(String url) {
		return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60))
				.header("User-Agent", "LOKI (Minecraft SkyBlock client mod)");
	}

	private static JsonObject send(HttpRequest req) throws Exception {
		return JsonParser.parseString(body(req)).getAsJsonObject();
	}

	private static String body(HttpRequest req) throws Exception {
		HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
		return res.body();
	}

	private static String enc(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	private static void load() {
		if (!PAGES.isEmpty() || !Files.exists(FILE)) return;
		try {
			JsonObject pages = JsonParser.parseString(Files.readString(FILE, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("pages");
			for (var e : pages.entrySet()) PAGES.put(e.getKey(), new Gson().fromJson(e.getValue(), Page.class));
		} catch (Exception e) {
			System.err.println("[loki] could not read wiki cache: " + e);
		}
	}

	private static void save() {
		try {
			JsonObject pages = new JsonObject();
			PAGES.forEach((k, v) -> pages.add(k, new Gson().toJsonTree(v)));
			JsonObject root = new JsonObject();
			root.add("pages", pages);
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, root.toString(), StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.err.println("[loki] could not save wiki cache: " + e);
		}
	}

	private WikiRepo() {}
}
