package br.com.crowrvo.loki.stash.ui;

import br.com.crowrvo.loki.codex.domain.Codex;
import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.codex.infra.SkyItems;
import br.com.crowrvo.loki.commands.ui.HypixelCommands;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.Theme;
import br.com.crowrvo.loki.shared.ui.mixin.ContainerScreenAccessor;
import br.com.crowrvo.loki.stash.domain.Stash;
import br.com.crowrvo.loki.stash.infra.StashTracker;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import br.com.crowrvo.loki.LokiClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class StorageSearch {
	private static final int MAX_ITEMS = 8;
	private static final long GLOW_MS = 120_000;
	private static Set<String> wanted = Set.of();
	private static long wantedAt;

	private static KeyMapping key;

	public static void register() {
		key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.loki.find", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, LokiClient.KEYS));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (key.consumeClick()) if (mc.gui.screen() == null && mc.player != null) mc.gui.setScreen(new FindScreen());
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof InventoryScreen) ScreenKeyboardEvents.allowKeyPress(screen).register((s, e) -> {
				if (!key.matches(e)) return true;
				mc.gui.setScreen(new FindScreen());
				return false;
			});
		});
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (screen instanceof AbstractContainerScreen<?> container)
				ScreenEvents.afterForeground(screen).register((s, g, mx, my, delta) -> glow(container, g));
		});
	}

	public static void attach(LiteralArgumentBuilder<FabricClientCommandSource> root) {
		root.then(ClientCommands.literal("find").executes(ctx -> {
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> mc.gui.setScreen(new FindScreen()));
			return 1;
		}));
		root.then(ClientCommands.literal("find").then(ClientCommands.argument("item", StringArgumentType.greedyString()).suggests(HypixelCommands::names).executes(ctx -> {
			find(ctx.getSource(), StringArgumentType.getString(ctx, "item"));
			return 1;
		})));
	}

	private static void find(FabricClientCommandSource source, String query) {
		Stash stash = StashTracker.stash();
		Codex codex = NeuRepo.CODEX;
		if (stash == null || codex.isEmpty()) {
			source.sendError(Component.literal("Your storage is not read yet: open the game on a SkyBlock profile first."));
			return;
		}
		List<String> found = new ArrayList<>();
		for (String id : codex.search(query, Codex.Kind.ALL)) {
			if (stash.count(id) > 0) found.add(id);
			if (found.size() >= MAX_ITEMS) break;
		}
		if (found.isEmpty()) {
			source.sendFeedback(RawText.fromLegacy("§6Find §7nothing stored matches §f" + query + " §8(open each ender chest page and backpack once so LOKI can read it)", '§'));
			return;
		}
		wanted = new HashSet<>(found);
		wantedAt = System.currentTimeMillis();
		source.sendFeedback(RawText.fromLegacy("§6Find §7" + query + " §8· pages glow for 2 min", '§'));
		for (String id : found) {
			MutableComponent line = RawText.fromLegacy(" " + codex.name(id) + " §7×" + String.format("%,d", stash.count(id)) + "§8:", '§').copy();
			for (Stash.Spot spot : stash.spots(id)) {
				MutableComponent part = RawText.fromLegacy(" §8[" + (spot.command() != null ? "§e" : "§7") + spot.label() + " §f" + String.format("%,d", spot.count()) + "§8]", '§').copy();
				if (spot.command() != null) part.withStyle(style -> style.withClickEvent(new ClickEvent.RunCommand(spot.command()))
						.withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to open " + spot.label()))));
				line.append(part);
			}
			source.sendFeedback(line);
		}
	}

	static void highlight(List<String> ids) {
		wanted = new HashSet<>(ids);
		wantedAt = System.currentTimeMillis();
	}

	private static void glow(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
		if (wanted.isEmpty() || System.currentTimeMillis() - wantedAt > GLOW_MS) return;
		ContainerScreenAccessor a = (ContainerScreenAccessor) screen;
		float pulse = Theme.menuMotion() ? 0.55f + 0.45f * (float) Math.sin(System.currentTimeMillis() / 250.0) : 1f;
		int color = Math.round(pulse * 255) << 24 | 0xE8C040;
		for (Slot slot : screen.getMenu().slots) {
			if (!slot.isActive() || !slot.hasItem() || slot.container instanceof Inventory) continue;
			if (!wanted.contains(SkyItems.idOf(slot.getItem()))) continue;
			int x = a.loki$left() + slot.x - 1, y = a.loki$top() + slot.y - 1;
			g.fill(x, y, x + 18, y + 1, color);
			g.fill(x, y + 17, x + 18, y + 18, color);
			g.fill(x, y, x + 1, y + 18, color);
			g.fill(x + 17, y, x + 18, y + 18, color);
		}
	}

	private StorageSearch() {}
}
