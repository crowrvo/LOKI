package br.com.crowrvo.loki.codex.domain;

import br.com.crowrvo.loki.codex.domain.NeuData.Item;
import br.com.crowrvo.loki.codex.domain.NeuData.Recipe;
import br.com.crowrvo.loki.codex.domain.NeuData.Stack;
import br.com.crowrvo.loki.codex.domain.NeuData.Type;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.function.ToLongFunction;

public final class Codex {
	public static final Codex EMPTY = new Codex(Map.of(), List.of());

	public enum Kind {
		ALL, WEAPON, ARMOR, ACCESSORY, TOOL, PET, NPC, OTHER;

		private static final Set<String> WEAPON_TYPES = Set.of("SWORD", "BOW", "LONGSWORD", "WAND", "DAGGER", "FISHING WEAPON", "DEPLOYABLE");
		private static final Set<String> ARMOR_TYPES = Set.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "HAT");
		private static final Set<String> ACCESSORY_TYPES = Set.of("ACCESSORY", "HATCESSORY", "NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET", "CHARM");
		private static final Set<String> TOOL_TYPES = Set.of("PICKAXE", "DRILL", "AXE", "HOE", "SHOVEL", "SHEARS", "FISHING ROD", "GAUNTLET", "CHISEL", "LASSO", "VACUUM");

		static Kind of(Item item) {
			if (item.name().contains("[Lvl")) return PET;
			if (item.lore().isEmpty()) return OTHER;
			String type = typeOf(NeuData.strip(item.lore().getLast()).strip());
			if (type.startsWith("DUNGEON ")) type = type.substring(8);
			if (WEAPON_TYPES.contains(type)) return WEAPON;
			if (ARMOR_TYPES.contains(type)) return ARMOR;
			if (ACCESSORY_TYPES.contains(type)) return ACCESSORY;
			if (TOOL_TYPES.contains(type)) return TOOL;
			return OTHER;
		}
	}

	private static final String[] RARITIES = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE",
			"SPECIAL", "VERY SPECIAL", "ULTIMATE", "ADMIN"};

	static String typeOf(String lastLine) {
		String s = lastLine.replace("SHINY ", "");
		for (int i = RARITIES.length - 1; i >= 0; i--) {
			if (s.startsWith(RARITIES[i])) return s.substring(RARITIES[i].length()).strip();
		}
		return "";
	}

	public static boolean isPet(Item item) {
		return item != null && item.id().contains(";") && item.nbt().contains("petInfo");
	}

	public static String petType(String id) {
		int sep = id.lastIndexOf(';');
		return sep < 0 ? id : id.substring(0, sep);
	}

	private static boolean listable(String id) {
		return !id.endsWith("_MONSTER") && !id.endsWith("_SC");
	}

	private final Map<String, Item> items;
	private final List<String> listed = new ArrayList<>();
	private final Map<String, Kind> kinds = new HashMap<>();
	private final Map<String, String> searchName = new HashMap<>();
	private final Map<String, String> byName = new HashMap<>();
	private final Map<String, String> npcs = new HashMap<>();
	private final Map<String, List<Recipe>> made = new HashMap<>();
	private final Map<String, List<Recipe>> used = new HashMap<>();
	private final Map<String, List<Recipe>> sold = new HashMap<>();

	public Codex(Map<String, Item> items, List<Recipe> recipes) {
		this.items = items;
		for (Item item : items.values()) {
			if (isNpc(item.id())) npcs.putIfAbsent(npcName(item).toLowerCase(Locale.ROOT), item.id());
			if (!listable(item.id())) continue;
			listed.add(item.id());
			boolean npc = isNpc(item.id());
			kinds.put(item.id(), npc ? Kind.NPC : Kind.of(item));
			searchName.put(item.id(), npc ? npcName(item).toLowerCase(Locale.ROOT) : item.plainName().toLowerCase(Locale.ROOT));
			if (!npc) byName.putIfAbsent(item.plainName().toLowerCase(Locale.ROOT), item.id());
		}
		Map<String, String> top = new HashMap<>();
		for (String id : listed) if (isPet(items.get(id))) top.merge(petType(id), id, (a, b) -> a.compareTo(b) >= 0 ? a : b);
		listed.removeIf(id -> isPet(items.get(id)) && !top.get(petType(id)).equals(id));
		for (Recipe r : recipes) {
			for (Stack s : r.outputs()) made.computeIfAbsent(s.id(), k -> new ArrayList<>()).add(r);
			if (r.type() == Type.NPC_SHOP) sold.computeIfAbsent(r.extra(), k -> new ArrayList<>()).add(r);
			if (r.type() == Type.DROPS) continue;
			Set<String> seen = new HashSet<>();
			for (Stack s : r.inputs()) {
				if (s != null && seen.add(s.id())) used.computeIfAbsent(s.id(), k -> new ArrayList<>()).add(r);
			}
		}
	}

	public boolean isEmpty() {
		return items.isEmpty();
	}

	public java.util.Set<String> ids() {
		return items.keySet();
	}

	public Item item(String id) {
		return items.get(id);
	}

	public String name(String id) {
		if (id.equals(NeuData.COINS)) return "Coins";
		Item item = items.get(id);
		return item == null ? id : item.plainName();
	}

	public Kind kind(String id) {
		return kinds.getOrDefault(id, Kind.OTHER);
	}

	public List<Recipe> recipes(String id) {
		List<Recipe> out = new ArrayList<>(made.getOrDefault(id, List.of()));
		out.sort((a, b) -> a.type().compareTo(b.type()));
		return out;
	}

	public Set<String> unexplainedPages() {
		Set<String> out = new LinkedHashSet<>();
		for (String id : listed) {
			String wiki = items.get(id).wiki();
			if (!wiki.isEmpty() && !made.containsKey(id)) out.add(wiki);
		}
		return out;
	}

	public List<Recipe> uses(String id) {
		return used.getOrDefault(id, List.of());
	}

	public List<String> search(String query, Kind kind) {
		return search(query, kind, null);
	}

	public List<String> search(String query, Kind kind, Set<String> only) {
		List<String> words = new ArrayList<>(), loreWords = new ArrayList<>(), rarities = new ArrayList<>();
		for (String w : query.toLowerCase(Locale.ROOT).split("\\s+")) {
			if (w.startsWith("#") && w.length() > 1) loreWords.add(w.substring(1));
			else if (w.startsWith("@") && w.length() > 1) rarities.add(w.substring(1).toUpperCase(Locale.ROOT));
			else if (!w.isEmpty() && !w.equals("#") && !w.equals("@")) words.add(w);
		}
		List<String> out = new ArrayList<>();
		for (String id : listed) {
			if (only != null && !only.contains(id)) continue;
			if (kind == Kind.ALL ? only == null && kinds.get(id) == Kind.NPC : kinds.get(id) != kind) continue;
			if (!rarities.isEmpty()) {
				String rarity = rarity(items.get(id));
				if (rarities.stream().noneMatch(rarity::startsWith)) continue;
			}
			String name = searchName.get(id);
			if (!words.stream().allMatch(w -> name.contains(w) || id.toLowerCase(Locale.ROOT).equals(w))) continue;
			if (!loreWords.isEmpty()) {
				String lore = NeuData.strip(String.join("\n", items.get(id).lore())).toLowerCase(Locale.ROOT);
				if (!loreWords.stream().allMatch(lore::contains)) continue;
			}
			out.add(id);
		}
		return out;
	}

	public static String rarity(Item item) {
		if (item == null || item.lore().isEmpty()) return "";
		String last = NeuData.strip(item.lore().getLast()).strip();
		if (last.startsWith("a ")) last = last.substring(2);
		last = last.replace("SHINY ", "");
		for (int i = RARITIES.length - 1; i >= 0; i--) if (last.startsWith(RARITIES[i])) return RARITIES[i];
		return "";
	}

	public record Need(String id, long need, long have) {
		public boolean done() {
			return have >= need;
		}
	}

	public record Step(String id, long make, long crafts, List<Need> inputs) {}

	public record Plan(List<Need> direct, List<Need> raw, List<Step> steps) {
		public boolean complete() {
			return direct.stream().allMatch(Need::done);
		}
	}

	public Plan plan(Recipe recipe, ToLongFunction<String> owned) {
		return plan(recipe, 1, owned);
	}

	public Plan plan(Recipe recipe, long times, ToLongFunction<String> owned) {
		List<Need> direct = new ArrayList<>();
		wanted(recipe, times).forEach((id, n) -> direct.add(new Need(id, n, Math.min(n, owned.applyAsLong(id)))));
		Map<String, long[]> raw = new LinkedHashMap<>();
		Map<String, StepSum> steps = new LinkedHashMap<>();
		gather(recipe, times, owned, new HashMap<>(), raw, steps);
		List<Need> leaves = new ArrayList<>();
		raw.forEach((id, nh) -> leaves.add(new Need(id, nh[0], nh[1])));
		return new Plan(direct, leaves, steps.values().stream().map(StepSum::step).toList());
	}

	public static long times(Recipe recipe, long items) {
		return Math.max(1, (long) Math.ceil(items / Math.max(1, recipe.output().amount())));
	}

	public List<Need> total(List<Recipe> recipes, List<Long> times, ToLongFunction<String> owned) {
		Map<String, Long> stock = new HashMap<>();
		Map<String, long[]> sum = new LinkedHashMap<>();
		Map<String, Integer> users = new HashMap<>();
		for (int i = 0; i < recipes.size(); i++) {
			Map<String, long[]> raw = new LinkedHashMap<>();
			gather(recipes.get(i), times.get(i), owned, stock, raw, new LinkedHashMap<>());
			raw.forEach((id, nh) -> {
				users.merge(id, 1, Integer::sum);
				long[] t = sum.computeIfAbsent(id, k -> new long[2]);
				t[0] += nh[0];
				t[1] += nh[1];
			});
		}
		List<Need> out = new ArrayList<>();
		sum.forEach((id, nh) -> { if (users.get(id) > 1) out.add(new Need(id, nh[0], nh[1])); });
		return out;
	}

	private static Map<String, Long> wanted(Recipe recipe, long times) {
		Map<String, Long> wanted = new LinkedHashMap<>();
		for (Stack s : recipe.inputs()) if (s != null) wanted.merge(s.id(), (long) Math.ceil(s.amount() * times), Long::sum);
		return wanted;
	}

	private static final class StepSum {
		final String id;
		long make, crafts;
		final Map<String, long[]> inputs = new LinkedHashMap<>();

		StepSum(String id) {
			this.id = id;
		}

		Step step() {
			List<Need> in = new ArrayList<>();
			inputs.forEach((i, nh) -> in.add(new Need(i, nh[0], nh[1])));
			return new Step(id, make, crafts, in);
		}
	}

	private void gather(Recipe recipe, long times, ToLongFunction<String> owned, Map<String, Long> stock,
			Map<String, long[]> raw, Map<String, StepSum> steps) {
		Set<String> path = new HashSet<>();
		recipe.outputs().forEach(s -> path.add(s.id()));
		wanted(recipe, times).forEach((id, n) -> gather(id, n, owned, stock, raw, steps, path, 0));
	}

	private long gather(String id, long n, ToLongFunction<String> owned, Map<String, Long> stock,
			Map<String, long[]> raw, Map<String, StepSum> steps, Set<String> path, int depth) {
		long left = stock.computeIfAbsent(id, owned::applyAsLong), take = Math.min(left, n);
		stock.put(id, left - take);
		Recipe r = depth < 12 && !path.contains(id) ? craftingRecipe(id) : null;
		if (r != null && unpacks(r, id)) {
			take += convert(r, n - take, owned, stock);
			r = null;
		}
		if (r == null) {
			long[] nh = raw.computeIfAbsent(id, k -> new long[2]);
			nh[0] += n;
			nh[1] += take;
			return take;
		}
		long rest = n - take;
		if (rest == 0) return take;
		long crafts = (long) Math.ceil(rest / r.output().amount());
		path.add(id);
		Map<String, long[]> used = new LinkedHashMap<>();
		for (Stack s : r.inputs()) if (s != null) used.computeIfAbsent(s.id(), k -> new long[2])[0] += (long) Math.ceil(s.amount() * crafts);
		used.forEach((in, nh) -> nh[1] = gather(in, nh[0], owned, stock, raw, steps, path, depth + 1));
		path.remove(id);
		StepSum step = steps.computeIfAbsent(id, StepSum::new);
		step.make += rest;
		step.crafts += crafts;
		used.forEach((in, nh) -> {
			long[] t = step.inputs.computeIfAbsent(in, k -> new long[2]);
			t[0] += nh[0];
			t[1] += nh[1];
		});
		return take;
	}

	public record Node(String id, long need, long have, long per, long crafts, boolean covered, List<Node> children) {
		public boolean done() {
			return covered || have >= need;
		}
	}

	public List<Node> tree(Recipe recipe, ToLongFunction<String> owned) {
		return tree(recipe, 1, owned);
	}

	public List<Node> tree(Recipe recipe, long times, ToLongFunction<String> owned) {
		Map<String, Long> wanted = wanted(recipe, 1);
		Map<String, Long> stock = new HashMap<>();
		Set<String> path = new HashSet<>();
		recipe.outputs().forEach(s -> path.add(s.id()));
		List<Node> roots = new ArrayList<>();
		wanted.forEach((id, n) -> roots.add(node(id, n, times, owned, stock, path, 0, false)));
		return roots;
	}

	private Node node(String id, long per, long crafts, ToLongFunction<String> owned, Map<String, Long> stock,
			Set<String> path, int depth, boolean covered) {
		long n = per * crafts, take = 0;
		if (!covered) {
			long left = stock.computeIfAbsent(id, owned::applyAsLong);
			take = Math.min(left, n);
			stock.put(id, left - take);
		}
		Recipe r = depth < 12 && !path.contains(id) ? craftingRecipe(id) : null;
		if (r != null && unpacks(r, id)) {
			if (!covered) take += convert(r, n - take, owned, stock);
			r = null;
		}
		List<Node> children = new ArrayList<>();
		if (r != null) {
			boolean under = covered || take >= n;
			long made = (long) Math.ceil((under ? n : n - take) / r.output().amount());
			Map<String, Double> inputs = new LinkedHashMap<>();
			for (Stack s : r.inputs()) if (s != null) inputs.merge(s.id(), s.amount(), Double::sum);
			path.add(id);
			inputs.forEach((in, amount) -> children.add(node(in, (long) Math.ceil(amount), made, owned, stock, path, depth + 1, under)));
			path.remove(id);
		}
		return new Node(id, n, covered ? n : take, per, crafts, covered, children);
	}

	public record Choice(double buy, double craft) {
		public static final double UNKNOWN = -1;

		public boolean craftCheaper() {
			return craft >= 0 && (buy < 0 || craft < buy);
		}

		public double best() {
			if (buy < 0) return craft;
			return craft < 0 ? buy : Math.min(buy, craft);
		}
	}

	public static Choice choice(Node node, ToDoubleFunction<String> price) {
		long missing = node.done() ? 0 : node.need() - node.have();
		if (missing == 0) return new Choice(0, 0);
		double each = node.id().equals(NeuData.COINS) ? 1 : price.applyAsDouble(node.id());
		double buy = each > 0 ? each * missing : Choice.UNKNOWN, craft = node.children().isEmpty() ? Choice.UNKNOWN : 0;
		for (Node child : node.children()) {
			if (craft < 0) break;
			double best = choice(child, price).best();
			craft = best < 0 ? Choice.UNKNOWN : craft + best;
		}
		return new Choice(buy, craft);
	}

	public static double finish(List<Node> roots, ToDoubleFunction<String> price) {
		double total = 0;
		for (Node n : roots) {
			double best = choice(n, price).best();
			if (best < 0) return Choice.UNKNOWN;
			total += best;
		}
		return total;
	}

	private static long convert(Recipe r, long wanted, ToLongFunction<String> owned, Map<String, Long> stock) {
		List<Stack> in = r.inputs().stream().filter(s -> s != null).toList();
		if (wanted <= 0 || in.stream().map(Stack::id).distinct().count() != 1) return 0;
		String from = in.getFirst().id(), to = r.output().id();
		long cost = (long) Math.ceil(in.stream().mapToDouble(Stack::amount).sum()), per = Math.max(1, (long) r.output().amount());
		long left = stock.computeIfAbsent(from, owned::applyAsLong), crafts = Math.min(left / cost, Math.ceilDiv(wanted, per));
		stock.put(from, left - crafts * cost);
		long got = crafts * per;
		if (got > wanted) stock.merge(to, got - wanted, Long::sum);
		return Math.min(got, wanted);
	}

	private boolean unpacks(Recipe r, String id) {
		for (Stack in : r.inputs()) {
			Recipe back = in == null ? null : craftingRecipe(in.id());
			if (back != null && back.inputs().stream().anyMatch(s -> s != null && s.id().equals(id))) return true;
		}
		return false;
	}

	public static boolean plannable(Recipe r) {
		return r.type() != Type.DROPS;
	}

	public String pinKey(Recipe r) {
		String id = r.output().id();
		return id + "|" + r.type() + "|" + Math.max(0, recipes(id).stream().filter(x -> x.type() == r.type()).toList().indexOf(r));
	}

	public Recipe pinned(String key) {
		String[] p = key.split("\\|");
		if (p.length == 3) {
			List<Recipe> of = recipes(p[0]).stream().filter(r -> r.type().name().equals(p[1])).toList();
			int i = Integer.parseInt(p[2]);
			if (i < of.size()) return of.get(i);
		}
		return buildRecipe(p[0]);
	}

	public Recipe buildRecipe(String id) {
		Recipe r = craftingRecipe(id);
		if (r != null) return r;
		for (Recipe f : made.getOrDefault(id, List.of())) if (f.type() == Type.FORGE) return f;
		return null;
	}

	public static boolean isNpc(String id) {
		return id.endsWith("_NPC");
	}

	public static String npcName(Item item) {
		return item.plainName().replaceFirst(" \\(NPC\\)$", "").strip();
	}

	public List<Recipe> offers(String npc) {
		return sold.getOrDefault(npc, List.of());
	}

	public String npc(String name) {
		return npcs.get(name.strip().toLowerCase(Locale.ROOT));
	}

	public String shopkeeper(java.util.Collection<String> ids) {
		Map<String, Integer> votes = new HashMap<>();
		for (String id : new HashSet<>(ids))
			for (Recipe r : made.getOrDefault(id, List.of())) if (r.type() == Type.NPC_SHOP) votes.merge(r.extra(), 1, Integer::sum);
		return votes.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
	}

	public String idByName(String name) {
		return byName.get(name.toLowerCase(Locale.ROOT));
	}

	private Recipe craftingRecipe(String id) {
		for (Recipe r : made.getOrDefault(id, List.of())) {
			if (r.type() == Type.CRAFTING && r.output().id().equals(id)) return r;
		}
		return null;
	}
}
