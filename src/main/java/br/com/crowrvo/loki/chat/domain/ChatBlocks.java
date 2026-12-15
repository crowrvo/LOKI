package br.com.crowrvo.loki.chat.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class ChatBlocks {
	private static final long STALE_MS = 1500;

	public enum Verdict { OUTSIDE, HEADER, INSIDE }

	private final List<Predicate<String>> headers = new ArrayList<>();
	private boolean open;
	private long last;

	public void header(Predicate<String> header) {
		headers.add(header);
	}

	public Verdict feed(String plain, long now) {
		String line = plain.strip();
		if (headers.stream().anyMatch(h -> h.test(line))) {
			open = true;
			last = now;
			return Verdict.HEADER;
		}
		if (!open || now - last > STALE_MS) {
			open = false;
			return Verdict.OUTSIDE;
		}
		if (line.startsWith("▬")) {
			open = false;
			return Verdict.INSIDE;
		}
		if (line.isEmpty() || plain.startsWith(" ")) {
			last = now;
			return Verdict.INSIDE;
		}
		open = false;
		return Verdict.OUTSIDE;
	}

	public static boolean opener(String plain) {
		String line = plain.strip();
		return line.isEmpty() || line.chars().allMatch(c -> c == '▬');
	}
}
