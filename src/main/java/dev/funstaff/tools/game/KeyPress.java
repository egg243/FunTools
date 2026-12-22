package dev.funstaff.tools.game;

import com.mojang.blaze3d.platform.InputConstants;

/** Нажатие клавиши. key годится для сравнения с биндами, control на macOS означает Cmd. */
public record KeyPress(int code, boolean control, InputConstants.Key key) {
	public boolean isEscape() {
		return this.code == InputConstants.KEY_ESCAPE;
	}

	public boolean isEnter() {
		return this.code == InputConstants.KEY_RETURN || this.code == InputConstants.KEY_NUMPADENTER;
	}
}
