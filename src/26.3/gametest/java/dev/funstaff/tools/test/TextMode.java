package dev.funstaff.tools.test;

import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLKeyboard;

/** Включён ли в SDL ввод текста: без него символы не приходят. */
final class TextMode {
	private TextMode() {
	}

	static boolean matches(Minecraft minecraft, boolean on) {
		return SDLKeyboard.SDL_TextInputActive(minecraft.getWindow().handle()) == on;
	}
}
