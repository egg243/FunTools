package dev.funstaff.tools.game;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Ввод экрана в виде, одинаковом для всех версий. true: нажатие обработано. */
public abstract class InputScreen extends Screen {
	protected InputScreen(Component title) {
		super(title);
	}

	protected abstract boolean onPress(double x, double y, int button);

	protected abstract void onRelease();

	protected abstract boolean onKey(KeyPress press);

	protected void onKeyUp(KeyPress press) {
	}

	protected abstract boolean onType(String text);

	private static KeyPress press(KeyEvent event) {
		return new KeyPress(event.key(), event.hasControlDownWithQuirk(), InputConstants.getKey(event));
	}

	@Override
	public final boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return this.onPress(event.x(), event.y(), event.button());
	}

	@Override
	public final boolean mouseReleased(MouseButtonEvent event) {
		this.onRelease();
		return super.mouseReleased(event);
	}

	@Override
	public final boolean keyPressed(KeyEvent event) {
		return this.onKey(press(event)) || super.keyPressed(event);
	}

	@Override
	public final boolean keyReleased(KeyEvent event) {
		this.onKeyUp(press(event));
		return super.keyReleased(event);
	}

	@Override
	public final boolean charTyped(CharacterEvent event) {
		return this.onType(event.codepointAsString()) || super.charTyped(event);
	}
}
