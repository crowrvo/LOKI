package br.com.crowrvo.loki.shared.ui;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Watched;

public class PerformanceConfig implements Watched {
	public enum Preset {
		QUALITY(true, true), BALANCED(false, true), LIGHT(false, false), CUSTOM(false, false);

		final boolean hud, menus;

		Preset(boolean hud, boolean menus) {
			this.hud = hud;
			this.menus = menus;
		}
	}

	@Option(name = "Preset", desc = "Quality: everything animated. Balanced: the HUD, always on screen, stays still; menus keep their life. Light: everything still, for weak machines. Custom: your own mix below.")
	public Preset preset = Preset.BALANCED;

	@Option(name = "HUD Animations", desc = "Health and mana ripple like liquid, the drill fuel sloshes as you turn and the medallion runes breathe. Off: solid fills and steady runes, drawn with far fewer shapes every frame.")
	public boolean hudAnimations = false;

	@Option(name = "Menu Animations", desc = "Live fire in the great hall, twinkling stars, embers and the pet breathing; fireflies and sparks on the Heart trees; pulsing highlights. Off: the same scenes, still.")
	public boolean menuAnimations = true;

	public boolean chosen;

	public boolean introduced;

	public void apply(Preset p) {
		preset = p;
		if (p == Preset.CUSTOM) return;
		hudAnimations = p.hud;
		menuAnimations = p.menus;
	}

	@Override
	public void changed(String field) {
		if (field.equals("preset")) apply(preset);
		else preset = Preset.CUSTOM;
	}
}
