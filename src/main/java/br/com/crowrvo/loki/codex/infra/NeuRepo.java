package br.com.crowrvo.loki.codex.infra;

import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.domain.NeuData;
import br.com.crowrvo.loki.codex.domain.PetLeveling;
import br.com.crowrvo.loki.codex.domain.PetStats;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class NeuRepo {
	private static final String URL = "https://github.com/NotEnoughUpdates/NotEnoughUpdates-REPO/archive/refs/heads/master.zip";
	private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("loki");
	private static final Path ZIP = DIR.resolve("neu-repo.zip");
	private static final long MAX_ZIP_BYTES = 200L * 1024 * 1024;

	public static final Map<String, NeuData.Item> ITEMS = new LinkedHashMap<>();
	public static final List<NeuData.Recipe> RECIPES = new ArrayList<>();
	public static volatile Codex CODEX = Codex.EMPTY;
	private static final Map<String, String> CONSTANTS = new java.util.concurrent.ConcurrentHashMap<>();

	public static String constant(String name) {
		return CONSTANTS.get(name);
	}
	private static CompletableFuture<Void> loading;

	public static synchronized CompletableFuture<Void> load() {
		if (loading == null) loading = CompletableFuture.runAsync(NeuRepo::loadNow);
		return loading;
	}

	private static void loadNow() {
		try {
			download();
			parse();
			System.out.println("[loki] NEU repo: " + ITEMS.size() + " items, " + RECIPES.size() + " recipes");
			CompletableFuture.runAsync(() -> WikiRepo.update(CODEX));
		} catch (Exception e) {
			System.err.println("[loki] NEU repo failed: " + e);
		}
	}

	private static void download() throws Exception {
		if (Files.exists(ZIP) && Files.getLastModifiedTime(ZIP).toInstant().isAfter(Instant.now().minus(Duration.ofDays(1)))) return;
		Files.createDirectories(DIR);
		HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(15)).build();
		HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofMinutes(3)).build();
		Path tmp = DIR.resolve("neu-repo.zip.part");
		try {
			HttpResponse<InputStream> res = http.send(req, HttpResponse.BodyHandlers.ofInputStream());
			if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
			try (InputStream in = res.body(); var out = Files.newOutputStream(tmp)) {
				byte[] buf = new byte[65536];
				long total = 0;
				for (int n; (n = in.read(buf)) > 0; ) {
					total += n;
					if (total > MAX_ZIP_BYTES) throw new IllegalStateException("repo too large");
					out.write(buf, 0, n);
				}
			}
			try (ZipFile check = new ZipFile(tmp.toFile())) {
				if (check.stream().noneMatch(e -> e.getName().contains("/items/") && e.getName().endsWith(".json"))) throw new IllegalStateException("no items in repo");
			}
			Files.move(tmp, ZIP, StandardCopyOption.REPLACE_EXISTING);
		} catch (Exception e) {
			Files.deleteIfExists(tmp);
			if (!Files.exists(ZIP)) throw e;
		}
	}

	private static void parse() throws Exception {
		Map<String, NeuData.Item> items = new LinkedHashMap<>();
		List<NeuData.Recipe> recipes = new ArrayList<>();
		try (ZipFile zip = new ZipFile(ZIP.toFile())) {
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements()) {
				ZipEntry e = entries.nextElement();
				String n = e.getName();
				if (!e.isDirectory() && n.endsWith("constants/petnums.json")) {
					try (var r = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
						PetStats.parse(JsonParser.parseReader(r).getAsJsonObject());
					}
					continue;
				}
				if (!e.isDirectory() && (n.endsWith("constants/hotmlayout.json") || n.endsWith("constants/hotflayout.json") || n.endsWith("constants/misc.json") || n.endsWith("constants/fairy_souls.json") || n.endsWith("constants/essencecosts.json") || n.endsWith("constants/reforgestones.json") || n.endsWith("constants/bestiary.json") || n.endsWith("constants/rift_guide.json"))) {
					CONSTANTS.put(n.substring(n.lastIndexOf('/') + 1, n.length() - 5), new String(zip.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8));
					continue;
				}
				if (!e.isDirectory() && n.endsWith("constants/pets.json")) {
					try (var r = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
						PetLeveling.parse(JsonParser.parseReader(r).getAsJsonObject());
					}
					continue;
				}
				if (e.isDirectory() || !n.endsWith(".json") || !n.contains("/items/")) continue;
				try (var r = new InputStreamReader(zip.getInputStream(e), StandardCharsets.UTF_8)) {
					JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
					NeuData.read(o, items, recipes);
				} catch (Exception ex) {
				}
			}
		}
		synchronized (NeuRepo.class) {
			ITEMS.clear();
			ITEMS.putAll(items);
			RECIPES.clear();
			RECIPES.addAll(recipes);
		}
		Discovered.load().forEach(NeuRepo::addMissing);
		Set<String> crafted = new HashSet<>();
		for (NeuData.Recipe r : RECIPES) if (r.type() == NeuData.Type.CRAFTING) crafted.add(r.output().id());
		for (NeuData.Recipe r : LearnedRecipes.load()) {
			if (r.type() == NeuData.Type.NPC_SHOP) swapShop(r);
			else if (!crafted.contains(r.output().id())) RECIPES.add(r);
		}
		reindex();
	}

	static synchronized void addRecipe(NeuData.Recipe recipe) {
		RECIPES.add(recipe);
		reindex();
	}

	static synchronized void replaceShop(NeuData.Recipe recipe) {
		swapShop(recipe);
		reindex();
	}

	private static void swapShop(NeuData.Recipe recipe) {
		for (int i = 0; i < RECIPES.size(); i++) {
			NeuData.Recipe r = RECIPES.get(i);
			if (r.type() == NeuData.Type.NPC_SHOP && r.extra().equals(recipe.extra()) && r.output().id().equals(recipe.output().id())) {
				RECIPES.set(i, recipe);
				return;
			}
		}
		RECIPES.add(recipe);
	}

	static synchronized boolean addMissing(NeuData.Item item) {
		return ITEMS.putIfAbsent(item.id(), item) == null;
	}

	static synchronized void replaceDiscovered(NeuData.Item item) {
		NeuData.Item current = ITEMS.get(item.id());
		if (current == null || !current.nbt().isEmpty()) return;
		ITEMS.put(item.id(), item);
		reindex();
	}

	static synchronized void reindex() {
		CODEX = new Codex(new LinkedHashMap<>(ITEMS), new ArrayList<>(RECIPES));
	}

	public static boolean loaded() {
		return !CODEX.isEmpty();
	}

	private NeuRepo() {}
}
