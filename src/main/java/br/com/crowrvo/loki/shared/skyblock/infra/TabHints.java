package br.com.crowrvo.loki.shared.skyblock.infra;

import br.com.crowrvo.loki.shared.skyblock.domain.TabExpectations;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

public final class TabHints {
	private static final long GRACE_MS = 15_000;
	private static final Map<String, Long> MISSING_SINCE = new HashMap<>();
	private static final Set<String> TOLD = new HashSet<>();

	public static void register(BooleanSupplier enabled) {
		WorldInfo.listen(reading -> {
			if (reading.moved()) MISSING_SINCE.clear();
			if (!enabled.getAsBoolean()) return;
			List<String> missing = TabExpectations.missing(reading.area(), WorldInfo.tab(), WorldInfo.footer());
			MISSING_SINCE.keySet().retainAll(missing);
			long now = System.currentTimeMillis();
			for (String widget : missing) {
				long since = MISSING_SINCE.computeIfAbsent(widget, w -> now);
				if (now - since >= GRACE_MS && TOLD.add(widget)) tell(widget);
			}
		});
	}

	private static void tell(String widget) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Component link = Component.literal("/widgets").withStyle(s -> s.withColor(ChatFormatting.YELLOW).withUnderlined(true)
				.withClickEvent(new ClickEvent.RunCommand("/widgets"))
				.withHoverEvent(new HoverEvent.ShowText(Component.literal("Open the tab widget settings"))));
		mc.player.sendSystemMessage(Component.literal("[LOKI] ").withStyle(ChatFormatting.GOLD)
				.append(Component.literal("The ").withStyle(ChatFormatting.GRAY))
				.append(Component.literal(widget).withStyle(ChatFormatting.WHITE))
				.append(Component.literal(" tab widget is off, so LOKI can't show it. Turn it on in ").withStyle(ChatFormatting.GRAY))
				.append(link));
	}

	private TabHints() {}
}
