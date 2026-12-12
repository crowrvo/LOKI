package br.com.crowrvo.loki.packs.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.packs.domain.SkyIsland;
import br.com.crowrvo.loki.party.domain.DungeonTeam;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;

public final class SkyModels {
	private static final Identifier NO_MODEL = Identifier.fromNamespaceAndPath("loki", "no_such_item_model");
	private static final boolean CATHARSIS = FabricLoader.getInstance().isModLoaded("catharsis");
	private static volatile boolean loaded;
	private static volatile String island;
	private static volatile DungeonTeam team = DungeonTeam.EMPTY;

	private SkyModels() {}

	public static void register() {
		ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(Identifier.fromNamespaceAndPath("loki", "sky_models"),
				(ResourceManagerReloadListener) resources -> loaded = resources.getNamespaces().contains("skyblock"));
		WorldInfo.listen(r -> {
			if (!active()) {
				island = null;
				team = DungeonTeam.EMPTY;
				return;
			}
			String id = SkyIsland.of(r.area());
			if (id == null && r.sidebar().stream().anyMatch(l -> l.contains("The Catacombs"))) id = "dungeon";
			island = id;
			team = "dungeon".equals(id) ? DungeonTeam.read(r.tab(), r.sidebar()) : DungeonTeam.EMPTY;
		});
	}

	public static boolean active() {
		return !CATHARSIS && loaded && LokiClient.CONFIG != null && LokiClient.CONFIG.packs.enabled;
	}

	public static Identifier resolve(Identifier original, ItemStack stack) {
		if (!active() || stack.isEmpty()) return original;
		if (original != null && original.getNamespace().equals("hypixel_skyblock") && !LokiClient.CONFIG.packs.overrideServer) return original;
		Identifier id = SkyData.modelId(stack);
		return id != null && has(id) ? id : original;
	}

	public static boolean has(Identifier model) {
		ModelManager models = Minecraft.getInstance().getModelManager();
		return models.getItemModel(model) != models.getItemModel(NO_MODEL);
	}

	static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("catharsis", path);
	}

	public static void bootstrapModels(WritableRegistry<MapCodec<? extends ItemModel.Unbaked>> registry) {
		if (!CATHARSIS) Registry.register(registry, id("fallthrough"), Fallthrough.Unbaked.CODEC);
	}

	public static void bootstrapConditions(WritableRegistry<MapCodec<? extends ConditionalItemModelProperty>> registry) {
		if (CATHARSIS) return;
		Registry.register(registry, id("data_type"), DataTypeTest.CODEC);
		Registry.register(registry, id("is_data_type_present"), DataTypePresent.CODEC);
		Registry.register(registry, id("has_gemstones"), HasGems.CODEC);
	}

	public static void bootstrapSelects(WritableRegistry<SelectItemModelProperty.Type<?, ?>> registry) {
		if (CATHARSIS) return;
		Registry.register(registry, id("data_type"), DataTypeSelect.TYPE);
		Registry.register(registry, id("skyblock_island"), IslandSelect.TYPE);
		Registry.register(registry, id("dungeon_class"), ClassSelect.TYPE);
	}

	public static void bootstrapRanges(WritableRegistry<MapCodec<? extends RangeSelectItemModelProperty>> registry) {
		if (!CATHARSIS) Registry.register(registry, id("data_type"), DataTypeRange.CODEC);
	}

	public static String island() {
		return island;
	}

	public static String dungeonClass(@Nullable LivingEntity owner) {
		LivingEntity who = owner != null ? owner : Minecraft.getInstance().player;
		if (who == null) return null;
		DungeonTeam.Slot slot = team.of(who.getName().getString());
		if (slot == null || slot.dungeonClass().isEmpty()) return null;
		String c = slot.dungeonClass().toLowerCase(Locale.ROOT);
		return c.equals("berserk") ? "berserker" : c;
	}

	record Fallthrough() implements ItemModel {
		@Override
		public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext context,
				@Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			Identifier original = item.get(DataComponents.ITEM_MODEL);
			if (original == null || original.getNamespace().equals("skyblock")) return;
			Minecraft.getInstance().getModelManager().getItemModel(original).update(output, item, resolver, context, level, owner, seed);
		}

		record Unbaked() implements ItemModel.Unbaked {
			static final MapCodec<Unbaked> CODEC = MapCodec.unit(Unbaked::new);

			@Override
			public MapCodec<? extends ItemModel.Unbaked> type() {
				return CODEC;
			}

			@Override
			public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
				return new Fallthrough();
			}

			@Override
			public void resolveDependencies(ResolvableModel.Resolver resolver) {}
		}
	}

	record DataTypeTest(String dataType) implements ConditionalItemModelProperty {
		static final MapCodec<DataTypeTest> CODEC = Codec.STRING.fieldOf("data_type").xmap(DataTypeTest::new, DataTypeTest::dataType);

		@Override
		public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			return Boolean.TRUE.equals(SkyData.value(stack, dataType));
		}

		@Override
		public MapCodec<? extends ConditionalItemModelProperty> type() {
			return CODEC;
		}
	}

	record DataTypePresent(String dataType) implements ConditionalItemModelProperty {
		static final MapCodec<DataTypePresent> CODEC = Codec.STRING.fieldOf("data_type").xmap(DataTypePresent::new, DataTypePresent::dataType);

		@Override
		public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			return SkyData.value(stack, dataType) != null;
		}

		@Override
		public MapCodec<? extends ConditionalItemModelProperty> type() {
			return CODEC;
		}
	}

	record HasGems(int amount, Optional<String> slot, Optional<String> quality) implements ConditionalItemModelProperty {
		static final MapCodec<HasGems> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.INT.optionalFieldOf("amount", 1).forGetter(HasGems::amount),
				Codec.STRING.optionalFieldOf("slot").forGetter(HasGems::slot),
				Codec.STRING.optionalFieldOf("quality").forGetter(HasGems::quality)
		).apply(i, HasGems::new));

		@Override
		public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			return SkyData.hasGems(stack, amount, slot.map(s -> s.toUpperCase(Locale.ROOT)).orElse(null), quality.orElse(null));
		}

		@Override
		public MapCodec<? extends ConditionalItemModelProperty> type() {
			return CODEC;
		}
	}

	record DataTypeSelect(String dataType) implements SelectItemModelProperty<String> {
		static final Type<DataTypeSelect, String> TYPE = Type.create(
				Codec.STRING.fieldOf("data_type").xmap(DataTypeSelect::new, DataTypeSelect::dataType), Codec.STRING);

		@Override
		public @Nullable String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			Object v = SkyData.value(stack, dataType);
			return v == null ? null : v.toString();
		}

		@Override
		public Codec<String> valueCodec() {
			return Codec.STRING;
		}

		@Override
		public Type<DataTypeSelect, String> type() {
			return TYPE;
		}
	}

	record IslandSelect() implements SelectItemModelProperty<String> {
		static final Type<IslandSelect, String> TYPE = Type.create(MapCodec.unit(IslandSelect::new), Codec.STRING);

		@Override
		public @Nullable String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			return island;
		}

		@Override
		public Codec<String> valueCodec() {
			return Codec.STRING;
		}

		@Override
		public Type<IslandSelect, String> type() {
			return TYPE;
		}
	}

	record ClassSelect() implements SelectItemModelProperty<String> {
		static final Type<ClassSelect, String> TYPE = Type.create(MapCodec.unit(ClassSelect::new), Codec.STRING);

		@Override
		public @Nullable String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
			return dungeonClass(owner);
		}

		@Override
		public Codec<String> valueCodec() {
			return Codec.STRING;
		}

		@Override
		public Type<ClassSelect, String> type() {
			return TYPE;
		}
	}

	record DataTypeRange(String dataType) implements RangeSelectItemModelProperty {
		static final MapCodec<DataTypeRange> CODEC = Codec.STRING.fieldOf("data_type").xmap(DataTypeRange::new, DataTypeRange::dataType);

		@Override
		public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
			return SkyData.value(stack, dataType) instanceof Number n ? n.floatValue() : 0;
		}

		@Override
		public MapCodec<? extends RangeSelectItemModelProperty> type() {
			return CODEC;
		}
	}
}
