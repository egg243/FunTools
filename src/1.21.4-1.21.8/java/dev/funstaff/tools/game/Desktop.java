package dev.funstaff.tools.game;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Path;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

/** Клавиатура и система. */
public final class Desktop {
	public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYSYM;

	private Desktop() {
	}

	public static boolean isKeyDown(int key) {
		return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key);
	}

	public static void openPath(Path path) {
		Util.getPlatform().openPath(path);
	}
}
