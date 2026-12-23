package dev.funstaff.tools.config;

import dev.funstaff.tools.render.Icon;

public enum Category {
	PUNISH("Модерация", "Наказания", Icon.GAVEL),
	SERVER("Модерация", "Сервер", Icon.SERVER),
	DESIGN("Интерфейс", "Оформление", Icon.PALETTE);

	public final String group;
	public final String title;
	public final Icon icon;

	Category(String group, String title, Icon icon) {
		this.group = group;
		this.title = title;
		this.icon = icon;
	}
}
