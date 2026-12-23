package dev.funstaff.tools.game;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.TextInputManager;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;

/** Клавиатура и система. */
public final class Desktop {
	public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYBOARD;

	private Desktop() {
	}

	public static boolean isKeyDown(int key) {
		return InputConstants.isKeyDown(key);
	}

	/** SDL присылает символы, только пока включён ввод текста. */
	public static void setTyping(Object owner, boolean typing) {
		TextInputManager input = Minecraft.getInstance().textInputManager();
		if (typing) {
			input.startTextInput(owner);
		} else {
			input.stopTextInput(owner);
		}
	}

	public static void openPath(Path path) {
		Blaze3D.openPath(path);
	}
}
