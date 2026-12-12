package br.com.crowrvo.loki.shared.skyblock.domain;

import java.util.List;

public record MenuSlot(int slot, String item, String name, List<String> lore) {}
