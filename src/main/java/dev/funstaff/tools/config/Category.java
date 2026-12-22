package dev.funstaff.tools.config;

import dev.funstaff.tools.render.Icon;

public enum Category {
	ANTICHEAT("Модерация", "Античит", Icon.SHIELD),
	PUNISH("Модерация", "Наказания", Icon.GAVEL),
	CHAT("Сервер", "Чат", Icon.CHAT),
	SERVER("Сервер", "Подключение", Icon.SERVER),
	HUD("Интерфейс", "HUD", Icon.LAYOUT),
	THEME("Интерфейс", "Тема", Icon.PALETTE);

	public final String group;
	public final String title;
	public final Icon icon;

	Category(String group, String title, Icon icon) {
		this.group = group;
		this.title = title;
		this.icon = icon;
	}
}
