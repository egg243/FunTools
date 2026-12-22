package dev.funstaff.tools.detect;

import dev.funstaff.tools.config.Module;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting;
import dev.funstaff.tools.render.Icon;

public enum Cheat {
	KILLAURA("KillAura", Icon.SWORDS),
	AIMASSIST("AimAssist", Icon.MAGNET),
	TRIGGERBOT("TriggerBot", Icon.BOLT);

	public final String title;
	public final Icon icon;

	Cheat(String title, Icon icon) {
		this.title = title;
		this.icon = icon;
	}

	Module module() {
		return switch (this) {
			case KILLAURA -> Modules.KILLAURA;
			case AIMASSIST -> Modules.AIMASSIST;
			case TRIGGERBOT -> Modules.TRIGGERBOT;
		};
	}

	Setting.Num sensitivity() {
		return switch (this) {
			case KILLAURA -> Modules.KILLAURA_SENS;
			case AIMASSIST -> Modules.AIM_SENS;
			case TRIGGERBOT -> Modules.TRIGGER_SENS;
		};
	}
}
