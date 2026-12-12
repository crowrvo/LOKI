package br.com.crowrvo.loki.shared.config.gui;

import br.com.crowrvo.loki.shared.config.Watched;

import java.lang.reflect.Field;
import java.util.List;

interface Ref {
	Object get();

	void set(Object value);

	static Ref field(Object owner, Field field) {
		return new Ref() {
			@Override
			public Object get() {
				try {
					return field.get(owner);
				} catch (IllegalAccessException e) {
					throw new IllegalStateException(e);
				}
			}

			@Override
			public void set(Object value) {
				try {
					field.set(owner, value);
					if (owner instanceof Watched w) w.changed(field.getName());
				} catch (IllegalAccessException e) {
					throw new IllegalStateException(e);
				}
			}
		};
	}

	static Ref element(List<Object> list, int index) {
		return new Ref() {
			@Override
			public Object get() {
				return list.get(index);
			}

			@Override
			public void set(Object value) {
				list.set(index, value);
			}
		};
	}
}
