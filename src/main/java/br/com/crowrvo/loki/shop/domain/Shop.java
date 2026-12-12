package br.com.crowrvo.loki.shop.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Shop(String title, List<Offer> offers, Integer sell, Nav nav) {
	private static final Pattern COINS = Pattern.compile("^(\\d[\\d,]*) Coins?$");
	private static final Pattern AMOUNT = Pattern.compile("^(.+?)(?:§r)?(?:§.)* ?x(\\d[\\d,]*)$");
	private static final Pattern STOCK = Pattern.compile("^(\\d[\\d,]*) remaining$");
	private static final int SELL = 49;

	public record Price(String label, String name, long amount, boolean coins) {}

	public record Offer(int slot, String name, List<String> about, List<Price> cost, Long stock, boolean options) {}

	public record Nav(Integer previous, Integer next, Integer back, Integer close) {}

	public static Shop read(String title, List<MenuSlot> slots) {
		List<Offer> offers = new ArrayList<>();
		Integer sell = null, previous = null, next = null, back = null, close = null;
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).strip();
			switch (name) {
				case "Previous Page" -> previous = s.slot();
				case "Next Page" -> next = s.slot();
				case "Go Back" -> back = s.slot();
				case "Close" -> close = s.slot();
				default -> {
					if (s.slot() == SELL && !s.item().endsWith("glass_pane")) sell = s.slot();
					else {
						Offer offer = offer(s);
						if (offer != null) offers.add(offer);
					}
				}
			}
		}
		if (offers.isEmpty() || sell == null) return null;
		return new Shop(title, offers, sell, new Nav(previous, next, back, close));
	}

	static Offer offer(MenuSlot s) {
		List<String> plain = s.lore().stream().map(l -> TabWidgets.strip(l).strip()).toList();
		int cost = plain.indexOf("Cost");
		if (cost < 0 || !plain.contains("Click to trade!")) return null;
		List<Price> prices = new ArrayList<>();
		int i = cost + 1;
		for (; i < plain.size() && !plain.get(i).isEmpty(); i++) prices.add(price(s.lore().get(i).strip(), plain.get(i)));
		Long stock = null;
		int at = plain.indexOf("Stock");
		if (at >= 0 && at + 1 < plain.size()) {
			Matcher m = STOCK.matcher(plain.get(at + 1));
			if (m.matches()) stock = number(m.group(1));
		}
		boolean options = plain.stream().anyMatch(l -> l.startsWith("Right-click for more trading options"));
		List<String> about = new ArrayList<>(s.lore().subList(0, cost));
		while (!about.isEmpty() && TabWidgets.strip(about.getLast()).isBlank()) about.removeLast();
		return new Offer(s.slot(), s.name(), about, prices, stock, options);
	}

	static Price price(String legacy, String plain) {
		Matcher coins = COINS.matcher(plain);
		if (coins.matches()) return new Price(legacy, "Coins", number(coins.group(1)), true);
		Matcher m = AMOUNT.matcher(legacy);
		if (!m.matches()) return new Price(legacy, plain, 1, false);
		String label = m.group(1).strip();
		return new Price(label, TabWidgets.strip(label).strip(), number(m.group(2)), false);
	}

	private static long number(String s) {
		return Long.parseLong(s.replace(",", ""));
	}
}
