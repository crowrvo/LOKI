package br.com.crowrvo.loki.quests.infra;

import br.com.crowrvo.loki.combat.infra.Combatants;
import br.com.crowrvo.loki.quests.domain.Goals;
import br.com.crowrvo.loki.quests.domain.Kills;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

public final class KillTracker {
	private static final Kills KILLS = new Kills();
	private static Object level;

	public static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			Goals goals = GoalBook.get();
			if (level.isClientSide() && entity instanceof LivingEntity && !(entity instanceof ArmorStand) && goals != null && goals.anyKills())
				KILLS.hit(entity.getId(), Combatants.tagOf(entity), System.currentTimeMillis());
			return InteractionResult.PASS;
		});
		ClientTickEvents.END_CLIENT_TICK.register(KillTracker::tick);
	}

	private static void tick(Minecraft mc) {
		if (mc.level != level) {
			KILLS.clear();
			level = mc.level;
		}
		if (mc.level == null) return;
		long now = System.currentTimeMillis();
		for (int id : KILLS.watched()) {
			Entity e = mc.level.getEntity(id);
			String killed = e == null || e.isRemoved() ? KILLS.gone(id, now)
					: KILLS.seen(id, Combatants.tagOf(e), e instanceof LivingEntity l && l.isDeadOrDying(), now);
			Goals goals = GoalBook.get();
			if (killed != null && goals != null && goals.killed(killed)) GoalBook.save();
		}
	}

	private KillTracker() {}
}
