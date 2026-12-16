package br.com.crowrvo.loki.shared.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;

public final class Mouse {
	private Mouse() {
	}

	public static boolean left(MouseButtonEvent event) {
		return event.button() == InputConstants.MOUSE_BUTTON_LEFT;
	}

	public static boolean right(MouseButtonEvent event) {
		return event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
	}

	public static int x() {
		Minecraft mc = Minecraft.getInstance();
		return (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
	}

	public static int y() {
		Minecraft mc = Minecraft.getInstance();
		return (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
	}
}
