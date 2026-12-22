package dev.funstaff.tools.punish;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting;
import dev.funstaff.tools.render.Icon;

public enum PunishType {
	BAN("Бан", Icon.BAN, "bans.txt", Modules.BAN_COMMAND, Modules.BAN_IP_COMMAND, Modules.BAN_REASONS),
	MUTE("Мут", Icon.MUTE, "mutes.txt", Modules.MUTE_COMMAND, Modules.MUTE_IP_COMMAND, Modules.MUTE_REASONS);

	public final String title;
	public final Icon icon;
	final String file;
	final Setting.Text command;
	final Setting.Text ipCommand;
	public final Setting.Reasons reasons;

	PunishType(String title, Icon icon, String file, Setting.Text command, Setting.Text ipCommand, Setting.Reasons reasons) {
		this.title = title;
		this.icon = icon;
		this.file = file;
		this.command = command;
		this.ipCommand = ipCommand;
		this.reasons = reasons;
	}
}
