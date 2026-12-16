package br.com.crowrvo.loki.inventory;

import br.com.crowrvo.loki.inventory.ui.QuickAccess;
import br.com.crowrvo.loki.shared.config.Option;

public class QuickButton {
	public enum Side {
		BELOW("Below"), ABOVE("Above"), LEFT("Left"), RIGHT("Right");

		private final String label;

		Side(String label) {
			this.label = label;
		}

		@Override
		public String toString() {
			return label;
		}
	}

	@Option(name = "Menu", desc = "SkyBlock menu this button opens.")
	public QuickAccess.Button button = QuickAccess.Button.STORAGE;

	@Option(name = "Side", desc = "Side of the inventory where the button sits. Buttons on the same side keep this list's order and wrap outward.")
	public Side side = Side.BELOW;

	public static QuickButton of(QuickAccess.Button button, Side side) {
		QuickButton b = new QuickButton();
		b.button = button;
		b.side = side;
		return b;
	}
}
