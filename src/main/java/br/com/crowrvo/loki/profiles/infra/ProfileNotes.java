package br.com.crowrvo.loki.profiles.infra;

import br.com.crowrvo.loki.profiles.domain.ProfileBook;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public final class ProfileNotes {
	private static UUID account;
	private static ProfileBook book;
	private static String saved = "";

	public static ProfileBook book() {
		UUID id = Minecraft.getInstance().getUser().getProfileId();
		if (!id.equals(account)) {
			account = id;
			book = new ProfileBook();
			saved = "";
			try {
				Path file = file();
				if (Files.exists(file)) book = ProfileBook.fromJson(saved = Files.readString(file, StandardCharsets.UTF_8));
			} catch (Exception e) {
				System.err.println("[loki] could not read profile notes: " + e);
			}
		}
		return book;
	}

	public static void save() {
		if (book == null) return;
		String text = book.toJson();
		if (text.equals(saved)) return;
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Files.writeString(file, text, StandardCharsets.UTF_8);
			saved = text;
		} catch (IOException e) {
			System.err.println("[loki] could not save profile notes: " + e);
		}
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("loki").resolve("profiles").resolve(account.toString()).resolve("notes.json");
	}

	private ProfileNotes() {}
}
