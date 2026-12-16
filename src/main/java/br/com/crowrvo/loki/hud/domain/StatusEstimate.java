package br.com.crowrvo.loki.hud.domain;

public final class StatusEstimate {
	private static final double MANA_REGEN = 0.02, VITALITY_REGEN = 0.05;
	private static final long CONFIRM_MS = 1500;
	private static final int TOLERANCE = 10;

	private ActionBarStats real;
	private long manaAt, vitalityAt, predictedAt;
	private int spentMana, spentVitality, predicted, predictedVitality;
	private boolean costShown;

	public void update(ActionBarStats bar, long now) {
		ActionBarStats old = real, guess = current(now);
		boolean mana = bar.hasMana() || old == null, vitality = bar.hasVitality() || old == null;
		int manaValue = mana ? settle(bar.mana(), guess != null ? guess.mana() : ActionBarStats.NONE) : old.mana();
		int vitalityValue = vitality ? settle(bar.vitality(), guess != null ? guess.vitality() : ActionBarStats.NONE) : old.vitality();
		if (mana) {
			manaAt = now;
			spentMana = predicted = 0;
		} else if (bar.manaCost() != ActionBarStats.NONE && !costShown) {
			spentMana += Math.max(0, bar.manaCost() - (now - predictedAt < CONFIRM_MS ? predicted : 0));
			predicted = 0;
		}
		costShown = bar.manaCost() != ActionBarStats.NONE;
		if (vitality) {
			vitalityAt = now;
			spentVitality = predictedVitality = 0;
		}
		real = new ActionBarStats(
				pick(bar.health(), old != null ? old.health() : ActionBarStats.NONE),
				pick(bar.maxHealth(), old != null ? old.maxHealth() : ActionBarStats.NONE),
				pick(bar.defense(), old != null ? old.defense() : ActionBarStats.NONE),
				manaValue, mana ? bar.maxMana() : old.maxMana(),
				mana ? bar.overflowMana() : old.overflowMana(),
				vitalityValue, vitality ? bar.maxVitality() : old.maxVitality(),
				bar.pressure(), bar.fuel(), bar.maxFuel(), bar.water(), bar.maxWater(), bar.manaCost(), bar.rest());
	}

	private static int settle(int server, int guess) {
		return server != ActionBarStats.NONE && guess != ActionBarStats.NONE && Math.abs(server - guess) <= TOLERANCE ? guess : server;
	}

	private static int pick(int now, int before) {
		return now != ActionBarStats.NONE ? now : before;
	}

	public void spend(AbilityCost cost, long now) {
		spentMana += cost.mana();
		spentVitality += cost.vitality();
		predicted += cost.mana();
		predictedVitality += cost.vitality();
		predictedAt = now;
	}

	public void reject(long now) {
		if (now - predictedAt > CONFIRM_MS) return;
		spentMana -= predicted;
		spentVitality -= predictedVitality;
		predicted = predictedVitality = 0;
	}

	public boolean known() {
		return real != null;
	}

	public void clear() {
		real = null;
	}

	public ActionBarStats current(long now) {
		if (real == null) return null;
		if (now - predictedAt > CONFIRM_MS) predicted = predictedVitality = 0;
		int mana = real.mana(), overflow = real.overflowMana(), vitality = real.vitality();
		if (real.hasMana()) {
			double secs = Math.max(0, (now - manaAt) / 1000.0);
			long regen = mana + (long) (real.maxMana() * MANA_REGEN * secs);
			int fromMana = (int) Math.min(regen, spentMana);
			mana = (int) Math.clamp(regen - fromMana, 0, Math.max(mana, real.maxMana()));
			overflow = Math.max(0, overflow - (spentMana - fromMana));
		}
		if (real.hasVitality()) {
			double secs = Math.max(0, (now - vitalityAt) / 1000.0);
			vitality = Math.clamp(vitality + (long) (real.maxVitality() * VITALITY_REGEN * secs) - spentVitality, 0, Math.max(vitality, real.maxVitality()));
		}
		return new ActionBarStats(real.health(), real.maxHealth(), real.defense(), mana, real.maxMana(), overflow,
				vitality, real.maxVitality(), real.pressure(), real.fuel(), real.maxFuel(), real.water(), real.maxWater(),
				real.manaCost(), real.rest());
	}
}
