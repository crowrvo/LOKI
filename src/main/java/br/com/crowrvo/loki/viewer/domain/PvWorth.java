package br.com.crowrvo.loki.viewer.domain;

import br.com.crowrvo.loki.prices.domain.Networth;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.domain.Upgrades;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Bag;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Pet;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Profile;
import br.com.crowrvo.loki.viewer.domain.SkyPlayer.Stat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public record PvWorth(double total, Map<String, Double> categories, List<Top> top, boolean partial) {
	public record Top(String category, String name, double value, Map<String, Double> parts) {}

	public record Named(String name, Networth.Piece piece) {}

	public static PvWorth of(Profile p, Prices prices, Upgrades upgrades, Function<String, List<Named>> decode, int topN) {
		Map<String, Double> categories = new LinkedHashMap<>();
		List<Top> top = new ArrayList<>();
		add(categories, "Purse", p.purse());
		if (p.bank() != null) add(categories, "Bank", p.bank());
		items(categories, top, "Armor", decode.apply(p.armor()), prices, upgrades);
		items(categories, top, "Equipment", decode.apply(p.equipment()), prices, upgrades);
		for (Bag b : p.bags()) items(categories, top, category(b.name()), decode.apply(b.data()), prices, upgrades);
		for (var e : p.sacks().entrySet()) add(categories, "Sacks", e.getValue() * prices.value(e.getKey()));
		for (Pet pet : p.pets()) {
			double v = Networth.pet(prices, pet.type(), pet.tier(), pet.heldItem());
			add(categories, "Pets", v);
			if (v > 0) top.add(new Top("Pets", pet.title() + " (" + pet.tier().toLowerCase(Locale.ROOT) + ")", v, Map.of()));
		}
		for (Stat s : p.misc()) {
			if (!s.label().endsWith(" essence")) continue;
			String type = s.label().substring(0, s.label().length() - 8).toUpperCase(Locale.ROOT);
			add(categories, "Essence", s.value() * prices.value("ESSENCE_" + type));
		}
		top.sort(Comparator.comparingDouble(Top::value).reversed());
		double total = categories.values().stream().mapToDouble(Double::doubleValue).sum();
		boolean partial = !p.inventoryApi() || p.bank() == null;
		return new PvWorth(total, categories, List.copyOf(top.subList(0, Math.min(topN, top.size()))), partial);
	}

	static String category(String bag) {
		if (bag.startsWith("Backpack ")) return "Backpacks";
		if (bag.equals("Accessory Bag")) return "Accessories";
		return bag;
	}

	private static void items(Map<String, Double> categories, List<Top> top, String category, List<Named> items, Prices prices, Upgrades upgrades) {
		for (Named n : items) {
			if (n.piece() == null) continue;
			Networth.Valued v = Networth.value(prices, n.piece(), upgrades);
			add(categories, category, v.total());
			if (v.total() > 0) top.add(new Top(category, n.name(), v.total(), v.parts()));
		}
	}

	private static void add(Map<String, Double> map, String key, double v) {
		if (v > 0) map.merge(key, v, Double::sum);
	}
}
