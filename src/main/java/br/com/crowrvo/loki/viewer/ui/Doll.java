package br.com.crowrvo.loki.viewer.ui;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

final class Doll {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

	private static int NEXT;
	private final RemotePlayer entity;
	private boolean broken;
	float yaw = 25, pitch = -5;

	private Doll(RemotePlayer entity) {
		this.entity = entity;
	}

	static Doll of(UUID uuid, String name, List<ItemStack> armor) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return null;
		Supplier<PlayerSkinRenderCache.RenderInfo> skin = mc.playerSkinRenderCache().createLookup(ResolvableProfile.createUnresolved(uuid));
		RemotePlayer entity = new RemotePlayer(level, new GameProfile(uuid, name)) {
			{
				getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F);
			}

			@Override
			public PlayerSkin getSkin() {
				return skin.get().playerSkin();
			}
		};
		entity.setId(-80_000 - (NEXT++ % 1000));
		for (int i = 0; i < ARMOR.length && i < armor.size(); i++) entity.setItemSlot(ARMOR[i], armor.get(i));
		return new Doll(entity);
	}

	void drag(double dx, double dy) {
		yaw -= (float) dx * 2.5f;
		pitch = Math.clamp(pitch - (float) dy * 1.5f, -30f, 30f);
	}

	void draw(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
		if (broken) return;
		try {
			drawEntity(g, x0, y0, x1, y1);
		} catch (RuntimeException e) {
			broken = true;
			LoggerFactory.getLogger("loki").warn("Profile viewer doll failed to render", e);
		}
	}

	private void drawEntity(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
		var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
		EntityRenderState state = dispatcher.getRenderer(entity).createRenderState(entity, 1f);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		if (state instanceof LivingEntityRenderState living) {
			living.bodyRot = 180f + yaw;
			living.yRot = 0;
			living.xRot = 0;
			living.boundingBoxWidth /= living.scale;
			living.boundingBoxHeight /= living.scale;
			living.scale = 1f;
		}
		Quaternionf tilt = new Quaternionf().rotateX(pitch * (float) (Math.PI / 180));
		Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
		float size = (y1 - y0) / 2.3f;
		g.entity(state, size, new Vector3f(0, state.boundingBoxHeight / 2f + 0.0625f, 0), rotation, tilt, x0, y0, x1, y1);
	}
}
