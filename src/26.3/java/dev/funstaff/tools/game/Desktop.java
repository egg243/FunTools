package dev.funstaff.tools.game;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;

/** Клавиатура и система. */
public final class Desktop {
	public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYBOARD;

	private Desktop() {
	}

	public static boolean isKeyDown(int key) {
		return InputConstants.isKeyDown(key);
	}

	public static void openPath(Path path) {
		Blaze3D.openPath(path);
	}
}
