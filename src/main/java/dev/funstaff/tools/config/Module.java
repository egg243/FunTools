package dev.funstaff.tools.config;

import dev.funstaff.tools.render.Icon;
import java.util.List;

public final class Module {
	public final String id;
	public final String name;
	public final String description;
	public final Icon icon;
	public final Category category;
	/** false: модуль нельзя выключить, это просто раздел настроек. */
	public final boolean toggleable;
	public final List<Setting> settings;
	private boolean enabled;
	private boolean favorite;

	Module(String id, String name, String description, Icon icon, Category category, boolean toggleable, boolean enabled, Setting... settings) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.icon = icon;
		this.category = category;
		this.toggleable = toggleable;
		this.enabled = enabled || !toggleable;
		this.settings = List.of(settings);
	}

	public boolean isEnabled() {
		return this.enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.toggleable) {
			this.enabled = enabled;
			ConfigStore.markDirty();
		}
	}

	public boolean isFavorite() {
		return this.favorite;
	}

	public void setFavorite(boolean favorite) {
		this.favorite = favorite;
		ConfigStore.markDirty();
	}
}
