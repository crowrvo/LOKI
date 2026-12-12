package br.com.crowrvo.loki.packs.infra;

import br.com.crowrvo.loki.LokiClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArmorLooks {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final String DIR = "catharsis/armors";
	private static volatile Map<String, Look> looks = Map.of();

	public record Layers(List<Identifier> textures, int[] colors) {}

	sealed interface Look {
		@Nullable Layers pick(ItemStack stack, @Nullable LivingEntity owner);
	}

	record Vanilla() implements Look {
		@Override
		public Layers pick(ItemStack stack, @Nullable LivingEntity owner) {
			return null;
		}
	}

	record Texture(List<Identifier> textures, List<ItemTintSource> tints) implements Look {
		@Override
		public Layers pick(ItemStack stack, @Nullable LivingEntity owner) {
			int[] colors = new int[textures.size()];
			var level = Minecraft.getInstance().level;
			for (int i = 0; i < colors.length; i++) colors[i] = i < tints.size() ? tints.get(i).calculate(stack, level, owner) : -1;
			return new Layers(textures, colors);
		}
	}

	record Condition(ConditionalItemModelProperty property, Look onTrue, Look onFalse) implements Look {
		@Override
		public Layers pick(ItemStack stack, @Nullable LivingEntity owner) {
			boolean test = property.get(stack, Minecraft.getInstance().level, owner, 0, ItemDisplayContext.NONE);
			return (test ? onTrue : onFalse).pick(stack, owner);
		}
	}

	record Select(SelectItemModelProperty<?> property, List<List<?>> values, List<Look> cases, Look fallback) implements Look {
		@Override
		public Layers pick(ItemStack stack, @Nullable LivingEntity owner) {
			Object v = property.get(stack, Minecraft.getInstance().level, owner, 0, ItemDisplayContext.NONE);
			if (v != null) {
				for (int i = 0; i < values.size(); i++) {
					if (values.get(i).contains(v)) return cases.get(i).pick(stack, owner);
				}
			}
			return fallback.pick(stack, owner);
		}
	}

	private ArmorLooks() {}

	public static void register() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Identifier.fromNamespaceAndPath("loki", "armor_looks"),
				(ResourceManagerReloadListener) ArmorLooks::reload);
	}

	public static @Nullable Layers of(ItemStack stack, @Nullable LivingEntity owner) {
		if (!SkyModels.active() || !LokiClient.CONFIG.packs.armor || looks.isEmpty()) return null;
		String id = SkyData.id(stack);
		if (id == null) return null;
		Look look = looks.get(id.toLowerCase(java.util.Locale.ROOT).replace(':', '.'));
		return look == null ? null : look.pick(stack, owner);
	}

	private static void reload(ResourceManager resources) {
		Map<String, Look> found = new HashMap<>();
		for (var e : resources.listResources(DIR, id -> id.getPath().endsWith(".json")).entrySet()) {
			Identifier file = e.getKey();
			if (!file.getNamespace().equals("skyblock")) continue;
			String path = file.getPath();
			String item = path.substring(DIR.length() + 1, path.length() - ".json".length());
			try (Reader in = e.getValue().openAsReader()) {
				found.put(item, parse(JsonParser.parseReader(in).getAsJsonObject().get("model")));
			} catch (Exception ex) {
				LOG.warn("Bad armor definition {}: {}", file, ex.toString());
			}
		}
		looks = Map.copyOf(found);
		if (!found.isEmpty()) LOG.info("Loaded {} armor definitions", found.size());
	}

	private static Look parse(JsonElement json) {
		JsonObject o = json.getAsJsonObject();
		String type = o.get("type").getAsString();
		if (!type.contains(":")) type = "minecraft:" + type;
		return switch (type) {
			case "catharsis:texture" -> texture(o);
			case "minecraft:condition" -> new Condition(
					ConditionalItemModelProperties.MAP_CODEC.codec().parse(JsonOps.INSTANCE, o).getOrThrow(),
					parse(o.get("on_true")), parse(o.get("on_false")));
			case "minecraft:select" -> select(o);
			default -> new Vanilla();
		};
	}

	private static Texture texture(JsonObject o) {
		List<Identifier> textures = new ArrayList<>();
		for (JsonElement l : o.getAsJsonArray("layers")) textures.add(Identifier.parse(l.getAsString()));
		List<ItemTintSource> tints = new ArrayList<>();
		if (o.has("tints")) {
			for (JsonElement t : o.getAsJsonArray("tints")) tints.add(ItemTintSources.CODEC.parse(JsonOps.INSTANCE, t).getOrThrow());
		}
		return new Texture(List.copyOf(textures), List.copyOf(tints));
	}

	private static Select select(JsonObject o) {
		Identifier id = Identifier.parse(o.get("property").getAsString());
		SelectItemModelProperty.Type<?, ?> type = SelectItemModelProperties.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive(id.toString())).result().orElse(null);
		if (type == null) throw new IllegalArgumentException("unknown select property " + id);
		JsonObject stub = o.deepCopy();
		stub.remove("fallback");
		JsonArray cases = stub.getAsJsonArray("cases");
		List<Look> looks = new ArrayList<>();
		for (JsonElement c : cases) {
			looks.add(parse(c.getAsJsonObject().get("model")));
			JsonObject empty = new JsonObject();
			empty.addProperty("type", "minecraft:empty");
			c.getAsJsonObject().add("model", empty);
		}
		SelectItemModel.UnbakedSwitch<?, ?> parsed = type.switchCodec().codec().parse(JsonOps.INSTANCE, stub).getOrThrow();
		List<List<?>> values = parsed.cases().stream().<List<?>>map(SelectItemModel.SwitchCase::values).toList();
		Look fallback = o.has("fallback") ? parse(o.get("fallback")) : new Vanilla();
		return new Select(parsed.property(), values, List.copyOf(looks), fallback);
	}
}
