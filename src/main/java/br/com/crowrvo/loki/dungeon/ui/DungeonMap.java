package br.com.crowrvo.loki.dungeon.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.hud.domain.HudElement;
import br.com.crowrvo.loki.hud.infra.HudLayouts;
import br.com.crowrvo.loki.hud.ui.HudPiece;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.ui.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public final class DungeonMap {
	private static final int SIZE = HudElement.DUNGEON_MAP.width, BORDER = 5, MAP = 128;
	private static final MapRenderState STATE = new MapRenderState();

	public static void register() {
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD, Identifier.fromNamespaceAndPath("loki", "dungeon_map"), (g, d) -> render(g));
	}

	private static void render(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		MapItemSavedData data = null;
		MapId id = null;
		if (LokiClient.CONFIG.dungeon.map && mc.player != null && mc.level != null && WorldInfo.inDungeon()) {
			for (int i = 0; i < 9 && data == null; i++) {
				ItemStack stack = mc.player.getInventory().getItem(i);
				if (!stack.is(Items.FILLED_MAP)) continue;
				id = stack.get(DataComponents.MAP_ID);
				if (id != null) data = MapItem.getSavedData(id, mc.level);
			}
		}
		if (data == null) {
			HudLayouts.forget(HudElement.DUNGEON_MAP);
			return;
		}
		mc.getMapRenderer().extractRenderState(id, data, STATE);
		int[] at = HudPiece.begin(g, HudElement.DUNGEON_MAP, SIZE, SIZE);
		Theme.panel(g, at[0], at[1], SIZE, SIZE);
		int inner = SIZE - 2 * BORDER;
		g.pose().pushMatrix();
		g.pose().translate(at[0] + BORDER, at[1] + BORDER);
		g.pose().scale(inner / (float) MAP, inner / (float) MAP);
		g.map(STATE);
		g.pose().popMatrix();
		Theme.frame(g, at[0], at[1], SIZE, SIZE);
		HudPiece.end(g);
	}

	private DungeonMap() {}
}
