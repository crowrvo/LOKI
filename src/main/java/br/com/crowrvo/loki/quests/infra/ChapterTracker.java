package br.com.crowrvo.loki.quests.infra;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.quests.domain.Chapters;
import br.com.crowrvo.loki.shared.skyblock.infra.Menus;
import br.com.crowrvo.loki.shared.skyblock.infra.ProfileData;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.List;

public final class ChapterTracker {
	private static final Gson GSON = new Gson();
	private static final ProfileData<Chapters> BOOK = new ProfileData<>("chapters.json", "chapters.json", Chapters::new,
			text -> GSON.fromJson(text, Chapters.class), GSON::toJson);

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?> menu)) return;
			String title = Menus.title(screen);
			boolean chapter = title.contains(" ➜ Chapter ");
			Chapters book = BOOK.get();
			if (!chapter && !title.equals("Chapters") && (book == null || book.command(title).equals("chapters"))) return;
			Menus.onChange(menu, () -> read(menu, chapter));
			ScreenEvents.remove(screen).register(s -> BOOK.save());
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			Chapters book = BOOK.get();
			if (!overlay && book != null && book.chat(RawText.toLegacy(message))) BOOK.save();
		});
	}

	private static void read(AbstractContainerScreen<?> menu, boolean chapter) {
		Chapters book = BOOK.get();
		if (book == null) return;
		var slots = Menus.slots(menu);
		book.learn(slots);
		if (!chapter) return;
		Chapters.Chapter read = Chapters.read(Menus.title(menu), slots);
		if (read != null && !read.tasks().isEmpty()) book.put(read);
	}

	public static List<Chapters.Chapter> shown() {
		Chapters book = BOOK.get();
		if (book == null || !LokiClient.CONFIG.quests.chapters) return List.of();
		return book.shown(WorldInfo.area(), LokiClient.CONFIG.quests.everywhere);
	}

	public static List<Chapters.Chapter> all() {
		Chapters book = BOOK.get();
		return book == null ? List.of() : book.shown(null, true);
	}

	public static String command(String island) {
		Chapters book = BOOK.get();
		return book == null ? "chapters" : book.command(island);
	}

	public static boolean enabled() {
		return LokiClient.CONFIG.quests.chapters;
	}

	private ChapterTracker() {}
}
