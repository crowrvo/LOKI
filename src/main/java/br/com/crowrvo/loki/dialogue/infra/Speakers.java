package br.com.crowrvo.loki.dialogue.infra;

import br.com.crowrvo.loki.codex.infra.NeuRepo;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import br.com.crowrvo.loki.shared.text.RawText;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class Speakers {
	private static final double REACH = 24;

	public record Speaker(String npc, Vec3 at, AbstractClientPlayer body) {}

	public static Speaker find(String name) {
		Minecraft mc = Minecraft.getInstance();
		String npc = NeuRepo.CODEX.npc(name);
		if (mc.level == null || mc.player == null) return new Speaker(npc, null, null);
		Entity tag = null;
		double best = REACH * REACH;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!e.hasCustomName() || !TabWidgets.strip(RawText.toLegacy(e.getCustomName())).strip().equals(name)) continue;
			double d = e.distanceToSqr(mc.player);
			if (d < best) {
				best = d;
				tag = e;
			}
		}
		if (tag == null) {
			var item = npc == null ? null : NeuRepo.CODEX.item(npc);
			Vec3 at = item == null || item.location() == null ? null : new Vec3(item.location().x() + 0.5, item.location().y(), item.location().z() + 0.5);
			return new Speaker(npc, at != null && at.distanceToSqr(mc.player.position()) < REACH * REACH ? at : null, null);
		}
		AbstractClientPlayer body = null;
		double near = 2.5 * 2.5;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof AbstractClientPlayer p) || p == mc.player) continue;
			double dx = p.getX() - tag.getX(), dz = p.getZ() - tag.getZ(), d = dx * dx + dz * dz;
			if (d < near) {
				near = d;
				body = p;
			}
		}
		return new Speaker(npc, body != null ? body.position() : tag.position(), body);
	}

	private Speakers() {}
}
