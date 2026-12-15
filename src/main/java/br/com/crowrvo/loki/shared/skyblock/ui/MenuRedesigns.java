package br.com.crowrvo.loki.shared.skyblock.ui;

import br.com.crowrvo.loki.shared.skyblock.infra.WorldInfo;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class MenuRedesigns {
	public interface View {
		void render(GuiGraphicsExtractor g, int mx, int my);

		boolean allowClick(MouseButtonEvent event);

		boolean allowScroll(double amount);

		default boolean allowKey(KeyEvent event) {
			return true;
		}

		default boolean allowChar(CharacterEvent event) {
			return true;
		}

		default boolean active() {
			return true;
		}

		void close();
	}

	private static final List<Function<AbstractContainerScreen<?>, View>> FACTORIES = new ArrayList<>();
	private static Screen screen;
	private static View view;

	public static void register(Function<AbstractContainerScreen<?>, View> factory) {
		if (FACTORIES.isEmpty()) listen();
		FACTORIES.add(factory);
	}

	private static void listen() {
		ScreenEvents.AFTER_INIT.register((mc, s, w, h) -> {
			if (!(s instanceof AbstractContainerScreen<?> container) || !WorldInfo.skyBlockSidebar()) return;
			for (var factory : FACTORIES) {
				View v = factory.apply(container);
				if (v == null) continue;
				screen = s;
				view = v;
				boolean[] held = {false};
				ScreenMouseEvents.allowMouseClick(s).register((x, event) -> {
					held[0] = view == v && v.active() && !v.allowClick(event);
					return !held[0];
				});
				ScreenMouseEvents.allowMouseRelease(s).register((x, event) -> {
					boolean pass = !held[0];
					held[0] = false;
					return pass;
				});
				ScreenKeyboardEvents.allowKeyPress(s).register((x, event) -> view != v || v.allowKey(event));
				ScreenKeyboardEvents.allowCharType(s).register((x, event) -> view != v || !v.active() || v.allowChar(event));
				ScreenMouseEvents.allowMouseScroll(s).register((x, mx, my, h2, v2) -> view != v || !v.active() || v.allowScroll(v2));
				ScreenEvents.remove(s).register(x -> {
					if (view == v) {
						view = null;
						screen = null;
					}
					v.close();
				});
				return;
			}
		});
	}

	public static boolean owns(Screen s) {
		return view != null && screen == s && view.active();
	}

	public static boolean render(Screen s, GuiGraphicsExtractor g, int mx, int my) {
		if (!owns(s)) return false;
		view.render(g, mx, my);
		return true;
	}

	private MenuRedesigns() {}
}
