package br.com.crowrvo.loki.combat.infra;

import br.com.crowrvo.loki.dungeon.infra.DungeonFocus;
import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.combat.domain.DamageTag;
import br.com.crowrvo.loki.nameplates.domain.MobTag;
import br.com.crowrvo.loki.shared.text.RawText;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.WeakHashMap;

public final class Combatants {
	public record Target(Entity mob, MobTag tag, long seenAt) {}

	public record Hit(Vec3 at, DamageTag tag, long bornAt) {}

	private record Named(Component name, Object parsed) {}

	private static final long MEMORY_MS = 6_000;
	private static final int FRESH_TICKS = 10;
	private static final Map<Entity, Named> NAMES = new WeakHashMap<>();
	private static final Map<Entity, Integer> FRESH = new WeakHashMap<>();
	private static final Deque<Hit> HITS = new ArrayDeque<>();
	private static Entity attacked;
	private static long attackedAt;
	private static Target target;
	private static int tick;

	public static void register() {
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && entity instanceof LivingEntity && !(entity instanceof ArmorStand)) {
				attacked = entity;
				attackedAt = System.currentTimeMillis();
			}
			return InteractionResult.PASS;
		});
		ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ArmorStand && LokiClient.CONFIG.combat.damageNumbers) FRESH.put(entity, tick);
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc));
	}

	public static boolean hides(Entity entity) {
		return LokiClient.CONFIG.combat.damageNumbers && !DungeonFocus.hidesWorld() && entity instanceof ArmorStand && damage(entity) != null;
	}

	public static Target target() {
		return target;
	}

	public static Deque<Hit> hits() {
		return HITS;
	}

	public static void forgetHits() {
		HITS.clear();
	}

	private static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			attacked = null;
			target = null;
			HITS.clear();
			FRESH.clear();
			return;
		}
		tick++;
		long now = System.currentTimeMillis();
		if (LokiClient.CONFIG.combat.targetFrame) pickTarget(mc, now);
		else target = null;
		if (LokiClient.CONFIG.combat.damageNumbers) collectHits(mc, now);
	}

	private static void pickTarget(Minecraft mc, long now) {
		Entity mob = mc.crosshairPickEntity instanceof LivingEntity e && !(e instanceof ArmorStand) ? e : null;
		if (attacked != null && (attacked.isRemoved() || now - attackedAt > MEMORY_MS)) attacked = null;
		if (attacked != null) mob = attacked;
		MobTag tag = mob == null ? null : target != null && target.mob == mob && tick % 2 != 0 ? target.tag : tagOf(mob);
		if (tag != null) target = new Target(mob, tag, now);
		else if (target != null && (target.mob.isRemoved() || now - target.seenAt > MEMORY_MS)) target = null;
		else if (target != null && target.mob.isRemoved()) target = new Target(target.mob, dead(target.tag), target.seenAt);
	}

	private static MobTag dead(MobTag t) {
		return new MobTag(t.level(), t.name(), t.color(), "0", t.maxHealth(), 0);
	}

	public static MobTag tagOf(Entity mob) {
		double top = mob.getBoundingBox().maxY;
		MobTag best = null;
		double bestDistance = Double.MAX_VALUE;
		for (ArmorStand stand : mob.level().getEntitiesOfClass(ArmorStand.class, mob.getBoundingBox().inflate(0.8, 3, 0.8))) {
			if (stand.getY() < top - 1) continue;
			MobTag tag = mobTag(stand);
			if (tag == null) continue;
			double d = Math.pow(stand.getX() - mob.getX(), 2) + Math.pow(stand.getZ() - mob.getZ(), 2) + Math.pow(stand.getY() - top, 2) * 0.25;
			if (d < bestDistance) {
				bestDistance = d;
				best = tag;
			}
		}
		return best;
	}

	private static void collectHits(Minecraft mc, long now) {
		Vec3 eye = mc.player.getEyePosition();
		for (var it = FRESH.entrySet().iterator(); it.hasNext(); ) {
			var fresh = it.next();
			Entity e = fresh.getKey();
			DamageTag tag = e.isRemoved() ? null : damage(e);
			if (tag == null && !e.isRemoved() && tick - fresh.getValue() <= FRESH_TICKS) continue;
			it.remove();
			if (tag == null) continue;
			if (e.position().distanceToSqr(eye) > 48 * 48 || !mc.player.hasLineOfSight(e)) continue;
			HITS.addLast(new Hit(e.position().add(0, e.getBbHeight(), 0), tag, now));
		}
		while (HITS.size() > LokiClient.CONFIG.combat.maxNumbers) HITS.removeFirst();
		while (!HITS.isEmpty() && now - HITS.peekFirst().bornAt() > 1_500) HITS.removeFirst();
	}

	private static MobTag mobTag(Entity e) {
		return parsed(e) instanceof MobTag t ? t : null;
	}

	private static DamageTag damage(Entity e) {
		return parsed(e) instanceof DamageTag t ? t : null;
	}

	private static Object parsed(Entity e) {
		Component name = e.getCustomName();
		if (name == null) return null;
		Named n = NAMES.get(e);
		if (n == null || n.name != name) {
			String legacy = RawText.toLegacy(name);
			Object p = DamageTag.parse(legacy);
			if (p == null) p = MobTag.parse(legacy);
			n = new Named(name, p);
			NAMES.put(e, n);
		}
		return n.parsed;
	}

	private Combatants() {}
}
