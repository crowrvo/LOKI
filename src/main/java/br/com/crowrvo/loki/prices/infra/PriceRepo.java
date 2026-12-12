package br.com.crowrvo.loki.prices.infra;

import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.prices.domain.Prices;
import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PriceRepo {
	private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
	private static final String LOWEST_BIN = "https://sky.coflnet.com/api/prices/neu";
	private static final long BAZAAR_TTL = Duration.ofMinutes(5).toMillis(), BIN_TTL = Duration.ofMinutes(10).toMillis();
	private static final long RETRY = Duration.ofMinutes(1).toMillis();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/prices.json");
	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final AtomicBoolean LOADING = new AtomicBoolean();

	private static volatile Prices prices;
	private static volatile long triedAt;

	public static Prices prices() {
		if (prices == null) {
			synchronized (PriceRepo.class) {
				if (prices == null) prices = read();
			}
		}
		refresh();
		return prices;
	}

	public static Prices.Quote quote(ItemStack stack) {
		return prices().quote(keys(stack));
	}

	public static double cost(String id) {
		return prices().cost(id);
	}

	public static Prices.Quote quote(String id) {
		return prices().quote(id);
	}

	public static List<String> keys(ItemStack stack) {
		String id = SkyItems.idOf(stack);
		if (id == null) return List.of();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
		return Prices.keys(id, tag.getStringOr("petInfo", null), ints(tag.getCompoundOrEmpty("enchantments")), ints(tag.getCompoundOrEmpty("runes")));
	}

	private static Map<String, Integer> ints(CompoundTag tag) {
		Map<String, Integer> out = new HashMap<>();
		for (String k : tag.keySet()) out.put(k, tag.getIntOr(k, 0));
		return out;
	}

	private static void refresh() {
		long now = System.currentTimeMillis();
		Prices p = prices;
		boolean bazaar = now - p.bazaarAt() > BAZAAR_TTL, bin = now - p.binAt() > BIN_TTL;
		if (!bazaar && !bin || now - triedAt < RETRY || !LOADING.compareAndSet(false, true)) return;
		triedAt = now;
		CompletableFuture.runAsync(() -> {
			try {
				if (bazaar) prices = prices.withBazaar(Prices.parseBazaar(get(BAZAAR)), System.currentTimeMillis());
				if (bin) prices = prices.withLowestBin(Prices.parseLowestBin(get(LOWEST_BIN)), System.currentTimeMillis());
				write(prices);
			} catch (Exception e) {
				System.err.println("[loki] prices: " + e);
			} finally {
				LOADING.set(false);
			}
		});
	}

	private static String get(String url) throws Exception {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).header("User-Agent", "LOKI").build();
		HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		if (res.statusCode() != 200) throw new IllegalStateException(url + " HTTP " + res.statusCode());
		return res.body();
	}

	private static Prices read() {
		try {
			if (Files.exists(FILE)) {
				Prices p = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Prices.class);
				if (p != null && p.bazaar() != null && p.lowestBin() != null) return p;
			}
		} catch (Exception e) {
			System.err.println("[loki] prices cache: " + e);
		}
		return Prices.EMPTY;
	}

	private static void write(Prices p) {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(p), StandardCharsets.UTF_8);
		} catch (Exception e) {
			System.err.println("[loki] prices cache: " + e);
		}
	}

	private PriceRepo() {}
}
