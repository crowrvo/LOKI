package br.com.crowrvo.loki.etherwarp.ui;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.etherwarp.domain.Etherwarp;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import br.com.crowrvo.loki.shared.text.RawText;
import br.com.crowrvo.loki.shared.ui.UiSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class EtherwarpHelper {
	private static final int OK = 0xFF55FF55, BAD = 0xFFFF5555;
	private static ItemStack lastStack = ItemStack.EMPTY;
	private static boolean lastAbility;
	private static long usedAt = -1;
	private static Vec3 usedFrom;

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(EtherwarpHelper::tick);
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() && player.isShiftKeyDown() && ability(player.getItemInHand(hand))) {
				usedAt = System.currentTimeMillis();
				usedFrom = player.position();
			}
			return InteractionResult.PASS;
		});
	}

	private static void tick(Minecraft mc) {
		var player = mc.player;
		if (player == null || mc.level == null || !WorldInfo.skyBlockSidebar()) return;
		var cfg = LokiClient.CONFIG.etherwarp;
		if (usedFrom != null) {
			long since = System.currentTimeMillis() - usedAt;
			if (Etherwarp.warped(player.position().distanceTo(usedFrom), since)) {
				if (cfg.ding) UiSounds.play(SoundEvents.NOTE_BLOCK_PLING.value(), 2f, 0.8f);
				usedFrom = null;
			} else if (since > 1_500) usedFrom = null;
		}
		if (!cfg.highlight || !player.isShiftKeyDown() || mc.gui.screen() != null) return;
		ItemStack held = player.getMainHandItem();
		if (!ability(held)) return;
		int range = Etherwarp.range(tuned(held));
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1f).scale(range));
		BlockHitResult hit = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) return;
		BlockPos pos = hit.getBlockPos();
		boolean ok = Etherwarp.landable(solid(mc.level, pos), free(mc.level, pos.above()), free(mc.level, pos.above(2)));
		try (var ignored = mc.collectPerTickGizmos()) {
			Gizmos.cuboid(pos, 0.002f, GizmoStyle.strokeAndFill(ok ? OK : BAD, 2f, (ok ? OK : BAD) & 0x40FFFFFF));
		}
	}

	private static boolean solid(Level level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static boolean free(Level level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static boolean ability(ItemStack stack) {
		if (stack.isEmpty()) return false;
		if (stack == lastStack) return lastAbility;
		ItemLore lore = stack.get(DataComponents.LORE);
		List<String> lines = lore == null ? List.of() : lore.lines().stream().map(c -> TabWidgets.strip(RawText.toLegacy(c))).toList();
		lastStack = stack;
		lastAbility = Etherwarp.ability(lines);
		return lastAbility;
	}

	private static int tuned(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? 0 : data.copyTag().getIntOr("tuned_transmission", 0);
	}

	private EtherwarpHelper() {}
}
