package dev.funstaff.tools.render;

import java.util.Locale;

/** Имена совпадают с записями «i» в atlas.txt. */
public enum Icon {
	LOGO, SHIELD, GAVEL, CHAT, SERVER, LAYOUT, PALETTE, SEARCH, STAR, EYE, EYE_OFF, BELL, CLOCK, SIGNAL, GAUGE, TARGET, SWORDS, MAGNET, BOLT,
	MUTE, BAN, FILE, KEYBOARD, BACK, CLOSE, CHECK, PLUS, TRASH, TELEPORT, USER, SLIDERS, MOVE;

	final String key = this.name().toLowerCase(Locale.ROOT);
}
