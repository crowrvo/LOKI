package br.com.crowrvo.loki.shared.skyblock.infra;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ProfileData<T> {
	private final String name, legacy;
	private final Supplier<T> empty;
	private final Function<String, T> parse;
	private final Function<T, String> json;
	private String profile;
	private String saved = "";
	private T value;

	public ProfileData(String name, String legacy, Supplier<T> empty, Function<String, T> parse, Function<T, String> json) {
		this.name = name;
		this.legacy = legacy;
		this.empty = empty;
		this.parse = parse;
		this.json = json;
	}

	public T get() {
		String key = SkyProfile.key();
		if (key == null) return null;
		if (!key.equals(profile)) load(key);
		return value;
	}

	public void save() {
		if (profile == null) return;
		String text = json.apply(value);
		if (text.equals(saved)) return;
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Files.writeString(file, text, StandardCharsets.UTF_8);
			saved = text;
		} catch (IOException e) {
			System.err.println("[loki] could not save " + name + ": " + e);
		}
	}

	private void load(String key) {
		save();
		profile = key;
		value = empty.get();
		saved = "";
		try {
			Path file = file();
			if (Files.exists(file)) value = parse.apply(saved = Files.readString(file, StandardCharsets.UTF_8));
		} catch (Exception e) {
			System.err.println("[loki] could not read " + name + ": " + e);
		}
	}

	private Path file() {
		return SkyProfile.file(profile, name, legacy);
	}
}
