package br.com.crowrvo.loki.chat.mixin;

import br.com.crowrvo.loki.LokiClient;
import br.com.crowrvo.loki.chat.ChatConfig;
import br.com.crowrvo.loki.chat.bridge.infra.BridgeFormatter;
import br.com.crowrvo.loki.chat.domain.MessageKind;
import br.com.crowrvo.loki.chat.infra.MessageMeta;
import br.com.crowrvo.loki.hud.ui.MenuBar;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Predicate;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@Unique
	private static final String ADD_MESSAGE =
			"addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V";

	@Shadow @Final private List<GuiMessage> allMessages;

	@Shadow
	private void refreshTrimmedMessages() {
		throw new AssertionError();
	}

	@Unique private String loki$cachedPattern;
	@Unique private DateTimeFormatter loki$formatter;
	@Unique private Component loki$original;
	@Unique private int loki$count;

	@ModifyVariable(method = ADD_MESSAGE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Component loki$decorate(Component message) {
		ChatConfig cfg = LokiClient.CONFIG.chat;
		String text = ChatFormatting.stripFormatting(message.getString());
		int count = 1;
		if (cfg.antiFlood && !text.isBlank()) count = loki$collapseDuplicate(text, Math.max(1, cfg.antiFloodLines));

		MutableComponent out = Component.empty();
		if (cfg.timestamps) {
			out.append(Component.literal(loki$time(cfg.timestampFormat) + " ").withStyle(ChatFormatting.DARK_GRAY));
		}
		out.append(BridgeFormatter.format(message));
		if (count > 1) {
			out.append(Component.literal(" (x" + count + ")").withStyle(ChatFormatting.GRAY));
		}
		loki$original = message;
		loki$count = count;
		return out;
	}

	@WrapOperation(method = ADD_MESSAGE, at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"))
	private boolean loki$storeAlways(Predicate<Object> filter, Object obj, Operation<Boolean> original) {
		GuiMessage message = (GuiMessage) obj;
		if (loki$original != null) {
			MessageMeta meta = LokiClient.TABS.classify(loki$original, message.source(), loki$count);
			MessageMeta.put(message, meta);
			if (meta.kind() == MessageKind.PRIVATE && meta.count() == 1) LokiClient.onDm(meta.text());
			loki$original = null;
		}
		LokiClient.TABS.onMessage(message);
		return true;
	}

	@WrapOperation(method = ADD_MESSAGE, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/multiplayer/chat/GuiMessage;)V"))
	private void loki$displayIfVisible(ChatComponent chat, GuiMessage message, Operation<Void> original) {
		if (LokiClient.TABS.isVisible(message)) original.call(chat, message);
	}

	@Inject(method = ADD_MESSAGE, at = @At("TAIL"))
	private void loki$pruneMeta(CallbackInfo ci) {
		if (MessageMeta.size() > allMessages.size() + 100) MessageMeta.retain(allMessages);
		LokiClient.TABS.retain(allMessages);
	}

	@ModifyConstant(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
			constant = @Constant(intValue = 40))
	private int loki$chatBottom(int vanilla) {
		return MenuBar.chatBottom();
	}

	@ModifyConstant(method = {"addMessageToQueue", "addMessageToDisplayQueue"}, constant = @Constant(intValue = 100))
	private int loki$historySize(int vanilla) {
		return Math.max(vanilla, LokiClient.CONFIG.chat.historySize);
	}

	@Unique
	private int loki$collapseDuplicate(String text, int lines) {
		int limit = Math.min(lines, allMessages.size());
		for (int i = 0; i < limit; i++) {
			GuiMessage old = allMessages.get(i);
			MessageMeta meta = MessageMeta.get(old);
			if (meta == null || !meta.text().equals(text)) continue;
			allMessages.remove(i);
			MessageMeta.remove(old);
			LokiClient.TABS.forget(old);
			refreshTrimmedMessages();
			return meta.count() + 1;
		}
		return 1;
	}

	@Unique
	private String loki$time(String pattern) {
		if (!pattern.equals(loki$cachedPattern)) {
			try {
				loki$formatter = DateTimeFormatter.ofPattern(pattern);
			} catch (IllegalArgumentException e) {
				loki$formatter = DateTimeFormatter.ofPattern("HH:mm");
			}
			loki$cachedPattern = pattern;
		}
		return "[" + LocalTime.now().format(loki$formatter) + "]";
	}
}
