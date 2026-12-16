package br.com.crowrvo.loki.packs.infra;

import br.com.crowrvo.loki.packs.domain.PackOptions;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

public final class PackSettings {
	private static final Logger LOG = LoggerFactory.getLogger("loki");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("loki/pack_configs.json");
	private static final Path CATHARSIS = FabricLoader.getInstance().getConfigDir().resolve("catharsis/pack_configs.json");
	private static final PackOptions OPTIONS = new PackOptions();
	private static long scanned;

	private PackSettings() {}

	record ConfigCondition(String pack, String id, Optional<String> value) implements ResourceCondition {
		static final MapCodec<ConfigCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
				Codec.STRING.fieldOf("pack").forGetter(ConfigCondition::pack),
				Codec.STRING.fieldOf("id").forGetter(ConfigCondition::id),
				Codec.STRING.optionalFieldOf("value").forGetter(ConfigCondition::value)
		).apply(i, ConfigCondition::new));
		static final ResourceConditionType<ConfigCondition> TYPE = ResourceConditionType.create(Identifier.fromNamespaceAndPath("catharsis", "config"), CODEC);

		@Override
		public ResourceConditionType<?> getType() {
			return TYPE;
		}

		@Override
		public boolean test(RegistryOps.@Nullable RegistryInfoLookup registries) {
			return options().test(pack, id, value.orElse(null));
		}
	}

	public static void register() {
		load();
		ResourceConditions.register(ConfigCondition.TYPE);
	}

	public static synchronized PackOptions options() {
		if (System.currentTimeMillis() - scanned > 5000) scan();
		return OPTIONS;
	}

	public static synchronized void set(String pack, String id, String value) {
		OPTIONS.choose(pack, id, value);
		save();
	}

	private static void load() {
		Path from = Files.exists(FILE) ? FILE : CATHARSIS;
		if (!Files.exists(from)) return;
		try {
			JsonObject root = JsonParser.parseString(Files.readString(from, StandardCharsets.UTF_8)).getAsJsonObject();
			for (var pack : root.entrySet()) {
				for (var e : pack.getValue().getAsJsonObject().entrySet()) OPTIONS.choose(pack.getKey(), e.getKey(), e.getValue().getAsString());
			}
			if (from == CATHARSIS) save();
		} catch (Exception e) {
			LOG.warn("Invalid {}: {}", from, e.toString());
		}
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(OPTIONS.chosen()), StandardCharsets.UTF_8);
		} catch (IOException e) {
			LOG.warn("Could not save {}: {}", FILE, e.toString());
		}
	}

	private static void scan() {
		scanned = System.currentTimeMillis();
		Path dir = CatsPacks.folder();
		if (!Files.isDirectory(dir)) return;
		try (Stream<Path> packs = Files.list(dir)) {
			for (Path p : packs.toList()) {
				try {
					read(p);
				} catch (Exception e) {
					LOG.debug("Skipping pack {}: {}", p.getFileName(), e.toString());
				}
			}
		} catch (IOException e) {
			LOG.warn("Could not list resource packs: {}", e.toString());
		}
	}

	private static void read(Path pack) throws IOException {
		String meta, config;
		if (Files.isDirectory(pack)) {
			if (!Files.exists(pack.resolve("config.catharsis.json"))) return;
			meta = Files.readString(pack.resolve("pack.mcmeta"), StandardCharsets.UTF_8);
			config = Files.readString(pack.resolve("config.catharsis.json"), StandardCharsets.UTF_8);
		} else if (pack.toString().endsWith(".zip")) {
			try (ZipFile z = new ZipFile(pack.toFile())) {
				var c = z.getEntry("config.catharsis.json");
				var m = z.getEntry("pack.mcmeta");
				if (c == null || m == null) return;
				meta = new String(z.getInputStream(m).readAllBytes(), StandardCharsets.UTF_8);
				config = new String(z.getInputStream(c).readAllBytes(), StandardCharsets.UTF_8);
			}
		} else return;
		JsonObject info = JsonParser.parseString(meta).getAsJsonObject().getAsJsonObject("catharsis:pack/v1");
		if (info == null || !info.has("id")) return;
		OPTIONS.define(info.get("id").getAsString(), JsonParser.parseString(config).getAsJsonArray());
	}
}
