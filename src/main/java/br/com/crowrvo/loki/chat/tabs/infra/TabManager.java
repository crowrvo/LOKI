package br.com.crowrvo.loki.chat.tabs.infra;

import br.com.crowrvo.loki.LokiConfig;
import br.com.crowrvo.loki.chat.bridge.infra.BridgeFormatter;
import br.com.crowrvo.loki.chat.domain.MessageClassifier;
import br.com.crowrvo.loki.chat.infra.MessageMeta;
import br.com.crowrvo.loki.chat.tabs.TabConfig;
import br.com.crowrvo.loki.chat.tabs.domain.ChatTab;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public final class TabManager {
	private static final Pattern DECORATION = Pattern.compile("^\\[\\d{1,2}:\\d{2}(?::\\d{2})?\\] |(?: \\(x\\d+\\))$");

	private final List<ChatTab> tabs = new ArrayList<>();
	private static final List<Predicate<String>> QUIET = new CopyOnWriteArrayList<>();
	private final Set<GuiMessage> unseen = Collections.newSetFromMap(new IdentityHashMap<>());
	private MessageClassifier classifier = new MessageClassifier(null, null, s -> false);
	private int active = 0;

	public void reload(LokiConfig cfg) {
		var detection = cfg.chat.tabs.detection;
		classifier = new MessageClassifier(
				ChatTab.compile(detection.publicChat, "public chat regex"),
				ChatTab.compile(detection.npc, "NPC regex"),
				BridgeFormatter::isBridge);
		MessageMeta.reclassify(meta -> meta.withKind(classifier.classify(meta.text(), meta.signed())));

		String activeName = tabs.isEmpty() ? null : active().name;
		tabs.clear();
		tabs.add(new ChatTab());
		if (cfg.chat.tabs.enabled) for (TabConfig t : cfg.chat.tabs.enabled()) tabs.add(new ChatTab(t));
		active = 0;
		for (int i = 0; i < tabs.size(); i++) if (tabs.get(i).name.equals(activeName)) active = i;
		refresh();
	}

	public List<ChatTab> tabs() { return tabs; }
	public int activeIndex() { return active; }
	public ChatTab active() { return tabs.get(active); }

	public void select(int index) {
		if (index < 0 || index >= tabs.size() || index == active) return;
		active = index;
		if (index == 0) unseen.clear();
		else {
			ChatTab tab = tabs.get(index);
			unseen.removeIf(m -> shows(tab, m));
		}
		refresh();
	}

	public MessageMeta classify(Component original, GuiMessageSource source, int count) {
		String text = ChatFormatting.stripFormatting(original.getString());
		boolean signed = source == GuiMessageSource.PLAYER;
		return new MessageMeta(original, text, signed, classifier.classify(text, signed), count, QUIET.stream().anyMatch(q -> q.test(text)));
	}

	public MessageMeta meta(GuiMessage msg) {
		MessageMeta meta = MessageMeta.get(msg);
		if (meta != null) return meta;
		String text = DECORATION.matcher(ChatFormatting.stripFormatting(msg.content().getString())).replaceAll("");
		boolean signed = msg.source() == GuiMessageSource.PLAYER;
		meta = new MessageMeta(msg.content(), text, signed, classifier.classify(text, signed), 1, false);
		MessageMeta.put(msg, meta);
		return meta;
	}

	public boolean isVisible(GuiMessage msg) {
		return shows(active(), msg);
	}

	public static void quietInAll(Predicate<String> test) {
		QUIET.add(test);
	}

	public void quietNewest(Predicate<String> text) {
		if (MessageMeta.quietNewest(text)) refresh();
	}

	private boolean shows(ChatTab tab, GuiMessage msg) {
		MessageMeta meta = meta(msg);
		if (meta.quiet() && tab == tabs.getFirst() && tabs.stream().skip(1).anyMatch(t -> t.shows(meta.kind(), meta.text()))) return false;
		return tab.shows(meta.kind(), meta.text());
	}

	public void onMessage(GuiMessage msg) {
		if (active != 0 && !isVisible(msg)) unseen.add(msg);
	}

	public int unread(int index) {
		if (index <= 0 || index >= tabs.size()) return 0;
		ChatTab tab = tabs.get(index);
		int n = 0;
		for (GuiMessage m : unseen) if (shows(tab, m)) n++;
		return n;
	}

	public void forget(GuiMessage msg) {
		unseen.remove(msg);
	}

	public void retain(Collection<GuiMessage> alive) {
		if (unseen.isEmpty()) return;
		Set<GuiMessage> keep = Collections.newSetFromMap(new IdentityHashMap<>());
		keep.addAll(alive);
		unseen.retainAll(keep);
	}

	private void refresh() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui == null) return;
		mc.gui.hud.getChat().setVisibleMessageFilter(this::isVisible);
	}
}
