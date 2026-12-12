package br.com.crowrvo.loki.hall.infra;

import br.com.crowrvo.loki.hall.domain.HallSnapshot;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.SkyProfile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class HallSnapshots {
	private static final String FILE = "hall.json";
	private static final ProfileData<HallSnapshot> DATA = new ProfileData<>(FILE, FILE, HallSnapshot::new, HallSnapshot::fromJson, HallSnapshot::toJson);
	private static final ProfileData<HallSnapshot> RIFT = new ProfileData<>("hall_rift.json", "hall_rift.json", HallSnapshot::new, HallSnapshot::fromJson, HallSnapshot::toJson);

	public static HallSnapshot current(boolean rift) {
		return (rift ? RIFT : DATA).get();
	}

	public static void save() {
		DATA.save();
		RIFT.save();
	}

	public static String profile() {
		String key = SkyProfile.key();
		return key == null ? null : SkyProfile.name(key);
	}

	public static List<String> others() {
		String key = SkyProfile.key();
		if (key == null) return List.of();
		Path account = SkyProfile.file(key, FILE, FILE).getParent().getParent();
		String mine = SkyProfile.name(key);
		List<String> out = new ArrayList<>();
		try (Stream<Path> dirs = Files.list(account)) {
			dirs.filter(d -> Files.exists(d.resolve(FILE)) && !d.getFileName().toString().equals(mine))
					.forEach(d -> out.add(d.getFileName().toString()));
		} catch (IOException e) {
			return List.of();
		}
		out.sort(String.CASE_INSENSITIVE_ORDER);
		return out;
	}

	public static HallSnapshot of(String profile) {
		String key = SkyProfile.key();
		if (key == null) return null;
		Path file = SkyProfile.file(key, FILE, FILE).getParent().resolveSibling(profile).resolve(FILE);
		try {
			return HallSnapshot.fromJson(Files.readString(file, StandardCharsets.UTF_8));
		} catch (Exception e) {
			return null;
		}
	}

	private HallSnapshots() {}
}
