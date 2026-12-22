package dev.funstaff.tools.test;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputQuirks;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.Entity;

/** Действия теста, которые в разных версиях игры называются по-разному. */
final class GameDriver {
	private GameDriver() {
	}

	static void place(Entity entity, double x, double y, double z, float yaw) {
		entity.snapTo(x, y, z, yaw, 0);
	}

	/** Ctrl и клавиша: TestInput шлёт клавиши без модификаторов. */
	static void pressShortcut(Screen screen, int key, int scancode) {
		screen.keyPressed(new KeyEvent(key, scancode, InputQuirks.EDIT_SHORTCUT_KEY_MODIFIER));
	}
}
