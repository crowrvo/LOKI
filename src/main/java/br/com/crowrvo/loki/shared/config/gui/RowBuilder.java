package br.com.crowrvo.loki.shared.config.gui;

import br.com.crowrvo.loki.shared.config.Option;
import br.com.crowrvo.loki.shared.config.Range;
import br.com.crowrvo.loki.shared.config.Regex;
import br.com.crowrvo.loki.shared.config.Retired;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

final class RowBuilder {
	private final List<Row> out;
	private final ConfigScreen screen;

	RowBuilder(List<Row> out, ConfigScreen screen) {
		this.out = out;
		this.screen = screen;
	}

	void object(Object obj, Object defaults, int depth, String key, String crumb, Row parent) {
		for (Field f : obj.getClass().getFields()) {
			Option opt = f.getAnnotation(Option.class);
			if (opt != null) field(obj, defaults, f, opt, depth, key + "." + f.getName(), crumb, parent);
		}
	}

	@SuppressWarnings("unchecked")
	private void field(Object owner, Object defaults, Field f, Option opt, int depth, String key, String crumb, Row parent) {
		Ref ref = Ref.field(owner, f);
		Object def = defaults == null ? null : read(f, defaults);
		Class<?> type = f.getType();
		boolean regex = f.isAnnotationPresent(Regex.class);

		if (type == boolean.class) {
			add(new Rows.Toggle(opt.name(), opt.desc(), depth, ref, def), crumb, parent);
		} else if (type == String.class) {
			add(new Rows.Text(opt.name(), opt.desc(), depth, ref, def, regex, null, key), crumb, parent);
		} else if (type == int.class || type == float.class || type == double.class) {
			Range range = f.getAnnotation(Range.class);
			if (range == null) throw new IllegalStateException("@Range missing on " + f);
			add(new Rows.Slider(opt.name(), opt.desc(), depth, ref, def, range, type == int.class), crumb, parent);
		} else if (type.isEnum()) {
			add(new Rows.Cycle(opt.name(), opt.desc(), depth, ref, def, offered(type)), crumb, parent);
		} else if (List.class.isAssignableFrom(type)) {
			Class<?> element = (Class<?>) ((ParameterizedType) f.getGenericType()).getActualTypeArguments()[0];
			List<Object> list = (List<Object>) ref.get();
			if (element.isEnum()) {
				add(new Rows.Chips(opt.name(), opt.desc(), depth, ref, def, (Enum<?>[]) element.getEnumConstants()), crumb, parent);
			} else if (element == String.class) {
				stringList(list, opt, depth, key, crumb, parent, regex);
			} else {
				objectList(list, element, opt, depth, key, crumb, parent);
			}
		} else {
			Row header = add(new Rows.Header(opt::name, opt.desc(), depth, key, null, null, null), crumb, parent);
			if (screen.expanded(key, false)) object(ref.get(), def, depth + 1, key, crumb + " › " + opt.name(), header);
		}
	}

	private void stringList(List<Object> list, Option opt, int depth, String key, String crumb, Row parent, boolean regex) {
		Row header = add(new Rows.Header(() -> opt.name() + " (" + list.size() + ")", opt.desc(), depth, key, null, null, null), crumb, parent);
		if (!screen.expanded(key, true)) return;
		String inner = crumb + " › " + opt.name();
		for (int i = 0; i < list.size(); i++) {
			int index = i;
			add(new Rows.Text("", "", depth + 1, Ref.element(list, i), null, regex, () -> list.remove(index), key + "[" + i + "]"), inner, header);
		}
		add(new Rows.Button("+ Add", depth + 1, () -> {
			list.add("");
			screen.focusAfterRebuild(key + "[" + (list.size() - 1) + "]");
		}), inner, header);
	}

	private void objectList(List<Object> list, Class<?> element, Option opt, int depth, String key, String crumb, Row parent) {
		Row header = add(new Rows.Header(() -> opt.name() + " (" + list.size() + ")", opt.desc(), depth, key, null, null, null), crumb, parent);
		if (!screen.expanded(key, true)) return;
		String inner = crumb + " › " + opt.name();
		for (int i = 0; i < list.size(); i++) {
			int index = i;
			Object item = list.get(i);
			String itemKey = key + "[" + i + "]";
			Supplier<String> title = () -> titleOf(item, index);
			Row itemHeader = add(new Rows.Header(title, "", depth + 1, itemKey,
					index > 0 ? () -> Collections.swap(list, index, index - 1) : null,
					index < list.size() - 1 ? () -> Collections.swap(list, index, index + 1) : null,
					() -> list.remove(index)), inner, header);
			if (screen.expanded(itemKey, false)) object(item, null, depth + 2, itemKey, inner + " › " + title.get(), itemHeader);
		}
		add(new Rows.Button("+ Add", depth + 1, () -> {
			list.add(newInstance(element));
			screen.setExpanded(key + "[" + (list.size() - 1) + "]", true);
		}), inner, header);
	}

	private Row add(Row row, String crumb, Row parent) {
		row.crumb = crumb;
		row.parent = parent;
		out.add(row);
		return row;
	}

	private static String titleOf(Object item, int index) {
		try {
			Object name = item.getClass().getField("name").get(item);
			if (name instanceof String s && !s.isBlank()) return s;
		} catch (ReflectiveOperationException ignored) {
		}
		return "#" + (index + 1);
	}

	private static Object[] offered(Class<?> type) {
		return java.util.Arrays.stream(type.getEnumConstants()).filter(c -> {
			try {
				return !type.getField(((Enum<?>) c).name()).isAnnotationPresent(Retired.class);
			} catch (NoSuchFieldException e) {
				return true;
			}
		}).toArray();
	}

	private static Object read(Field f, Object owner) {
		try {
			return f.get(owner);
		} catch (IllegalAccessException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object newInstance(Class<?> type) {
		try {
			return type.getDeclaredConstructor().newInstance();
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("no default constructor: " + type, e);
		}
	}
}
