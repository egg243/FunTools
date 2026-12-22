package dev.funstaff.tools.game;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Ввод экрана в виде, одинаковом для всех версий. true: нажатие обработано. */
public abstract class InputScreen extends Screen {
	/** На macOS вместо Ctrl работает Cmd. */
	private static final int CONTROL = Minecraft.ON_OSX ? GLFW.GLFW_MOD_SUPER : GLFW.GLFW_MOD_CONTROL;

	protected InputScreen(Component title) {
		super(title);
	}

	protected abstract boolean onPress(double x, double y, int button);

	protected abstract void onRelease();

	protected abstract boolean onKey(KeyPress press);

	protected void onKeyUp(KeyPress press) {
	}

	protected abstract boolean onType(String text);

	private static KeyPress press(int key, int scancode, int modifiers) {
		return new KeyPress(key, (modifiers & CONTROL) != 0, InputConstants.getKey(key, scancode));
	}

	@Override
	public final boolean mouseClicked(double x, double y, int button) {
		return this.onPress(x, y, button);
	}

	@Override
	public final boolean mouseReleased(double x, double y, int button) {
		this.onRelease();
		return super.mouseReleased(x, y, button);
	}

	@Override
	public final boolean keyPressed(int key, int scancode, int modifiers) {
		return this.onKey(press(key, scancode, modifiers)) || super.keyPressed(key, scancode, modifiers);
	}

	@Override
	public final boolean keyReleased(int key, int scancode, int modifiers) {
		this.onKeyUp(press(key, scancode, modifiers));
		return super.keyReleased(key, scancode, modifiers);
	}

	@Override
	public final boolean charTyped(char character, int modifiers) {
		return this.onType(String.valueOf(character)) || super.charTyped(character, modifiers);
	}
}
