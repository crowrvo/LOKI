package br.com.crowrvo.loki.chat.infra;

import br.com.crowrvo.loki.chat.mixin.ChatComponentAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class LineFinder implements ActiveTextCollector {
	private final float mouseX, mouseY;
	private final int lineHeight;
	private Parameters params = new Parameters(new Matrix3x2f());
	private FormattedCharSequence hit;
	private float bestDistance = Float.MAX_VALUE;

	private LineFinder(float mouseX, float mouseY, int lineHeight) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.lineHeight = lineHeight;
	}

	public static GuiMessage find(int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		ChatComponent chat = mc.gui.hud.getChat();
		LineFinder finder = new LineFinder(mouseX, mouseY, mc.font.lineHeight);
		chat.captureClickableText(finder, mc.getWindow().getGuiScaledHeight(), mc.gui.hud.getGuiTicks(),
				ChatComponent.DisplayMode.FOREGROUND);
		if (finder.hit == null) return null;
		for (GuiMessage.Line line : ((ChatComponentAccessor) chat).loki$trimmedMessages()) {
			if (line.content() == finder.hit) return line.parent();
		}
		return null;
	}

	public static List<int[]> bounds(GuiMessage target) {
		Minecraft mc = Minecraft.getInstance();
		ChatComponent chat = mc.gui.hud.getChat();
		Map<FormattedCharSequence, GuiMessage.Line> lines = new IdentityHashMap<>();
		for (GuiMessage.Line line : ((ChatComponentAccessor) chat).loki$trimmedMessages()) {
			if (line.parent() == target) lines.put(line.content(), line);
		}
		List<int[]> rects = new ArrayList<>();
		if (lines.isEmpty()) return rects;

		int lineHeight = mc.font.lineHeight;
		ActiveTextCollector collector = new ActiveTextCollector() {
			private Parameters params = new Parameters(new Matrix3x2f());

			@Override
			public Parameters defaultParameters() {
				return params;
			}

			@Override
			public void defaultParameters(Parameters parameters) {
				this.params = parameters;
			}

			@Override
			public void accept(TextAlignment alignment, int x, int y, Parameters parameters, FormattedCharSequence text) {
				if (!lines.containsKey(text)) return;
				Vector2f a = parameters.pose().transformPosition(new Vector2f(x - 2, y - 1), new Vector2f());
				Vector2f b = parameters.pose().transformPosition(new Vector2f(x + mc.font.width(text) + 2, y + lineHeight - 1), new Vector2f());
				rects.add(new int[]{(int) a.x, (int) a.y, (int) Math.ceil(b.x), (int) Math.ceil(b.y)});
			}

			@Override
			public void acceptScrolling(Component text, int centerX, int left, int right, int top, int bottom, Parameters parameters) {
			}
		};
		chat.captureClickableText(collector, mc.getWindow().getGuiScaledHeight(), mc.gui.hud.getGuiTicks(),
				ChatComponent.DisplayMode.FOREGROUND);
		return rects;
	}

	@Override
	public Parameters defaultParameters() {
		return params;
	}

	@Override
	public void defaultParameters(Parameters parameters) {
		this.params = parameters;
	}

	@Override
	public void accept(TextAlignment alignment, int x, int y, Parameters parameters, FormattedCharSequence text) {
		Vector2f local = new Matrix3x2f(parameters.pose()).invert().transformPosition(new Vector2f(mouseX, mouseY));
		if (local.x < x - 4) return;
		float distance = Math.abs(local.y - (y + lineHeight / 2f));
		if (distance <= lineHeight / 2f + 1 && distance < bestDistance) {
			bestDistance = distance;
			hit = text;
		}
	}

	@Override
	public void acceptScrolling(Component text, int centerX, int left, int right, int top, int bottom, Parameters parameters) {
	}
}
