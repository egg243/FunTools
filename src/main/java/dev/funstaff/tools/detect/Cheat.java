package dev.funstaff.tools.detect;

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
}
