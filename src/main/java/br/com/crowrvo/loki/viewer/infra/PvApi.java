package br.com.crowrvo.loki.viewer.infra;

import br.com.crowrvo.loki.viewer.domain.PvPack;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class PvApi {
	public static final String WORKER = "https://loki.crowrvo.com.br";
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
	private static final long FRESH_MS = 5 * 60_000;
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(8))
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();
	private static final String VERSION = FabricLoader.getInstance().getModContainer("loki")
			.map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("dev");
	private static final Map<String, Cached> CACHE = new ConcurrentHashMap<>();

	public record Result(String name, UUID uuid, SkyPlayer player) {}

	private record Cached(long at, CompletableFuture<Result> future) {}

	public static boolean validName(String name) {
		return name != null && NAME.matcher(name).matches();
	}

	public static CompletableFuture<Result> load(String name) {
		String key = name.toLowerCase();
		Cached cached = CACHE.get(key);
		long now = System.currentTimeMillis();
		if (cached != null && now - cached.at < FRESH_MS && !cached.future.isCompletedExceptionally()) return cached.future;
		CompletableFuture<Result> future = resolve(name).thenCompose(id -> profiles(plain(id.uuid))
				.thenApply(body -> new Result(id.name, id.uuid, SkyPlayer.parse(body))));
		CACHE.put(key, new Cached(now, future));
		return future;
	}

	private record Id(String name, UUID uuid) {}

	private static CompletableFuture<Id> resolve(String name) {
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		PlayerInfo online = connection == null ? null : connection.getPlayerInfoIgnoreCase(name);
		if (online != null && online.getProfile().id().version() == 4)
			return CompletableFuture.completedFuture(new Id(online.getProfile().name(), online.getProfile().id()));
		return get("https://api.mojang.com/users/profiles/minecraft/" + name).thenApply(json -> {
			String id = json.get("id").getAsString();
			UUID uuid = UUID.fromString(id.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
			return new Id(json.get("name").getAsString(), uuid);
		});
	}

	private static CompletableFuture<JsonObject> profiles(String uuid) {
		String key = key();
		if (key.isEmpty()) return CompletableFuture.failedFuture(new IllegalStateException("This LOKI build has no viewer key"));
		HttpRequest request = HttpRequest.newBuilder(URI.create(WORKER + "/pv/" + uuid))
				.timeout(Duration.ofSeconds(15))
				.header("User-Agent", "LOKI/" + VERSION + " (Minecraft SkyBlock client mod)")
				.GET().build();
		return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenApply(res -> {
			check(res.statusCode());
			return JsonParser.parseString(PvPack.open(res.body(), key)).getAsJsonObject();
		});
	}

	private static String key() {
		try (InputStream in = PvApi.class.getResourceAsStream("/loki/pv.key")) {
			return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
		} catch (IOException e) {
			return "";
		}
	}

	private static void check(int status) {
		if (status == 404 || status == 204) throw new IllegalStateException("Player not found");
		if (status == 429) throw new IllegalStateException("Too many lookups, try again in a minute");
		if (status != 200) throw new IllegalStateException("Lookup failed (" + status + ")");
	}

	private static CompletableFuture<JsonObject> get(String url) {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(15))
				.header("User-Agent", "LOKI (Minecraft SkyBlock client mod)")
				.GET().build();
		return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(res -> {
			check(res.statusCode());
			return JsonParser.parseString(res.body()).getAsJsonObject();
		});
	}

	private static String plain(UUID uuid) {
		return uuid.toString().replace("-", "");
	}

	private PvApi() {}
}
