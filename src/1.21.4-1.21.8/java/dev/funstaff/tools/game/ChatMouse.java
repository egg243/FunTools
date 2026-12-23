package dev.funstaff.tools.game;

import dev.funstaff.tools.render.Canvas;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

/** Мышь при открытом чате и рисование вместе с ним. */
public final class ChatMouse {
	public interface Press {
		/** true: клик обработан, чату его передавать не нужно. */
		boolean press(Minecraft minecraft, double x, double y, int button, boolean shift);
	}

	public interface Release {
		void release(double x, double y, int button);
	}

	private ChatMouse() {
	}

	public static void register(Press press, Release release, Consumer<Canvas> draw) {
		ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
			if (screen instanceof ChatScreen) {
				ScreenEvents.beforeRender(screen).register((current, graphics, mouseX, mouseY, delta) -> draw.accept(new Canvas(graphics)));
				ScreenMouseEvents.allowMouseClick(screen).register((current, x, y, button) ->
					!press.press(minecraft, x, y, button, Screen.hasShiftDown()));
				ScreenMouseEvents.beforeMouseRelease(screen).register((current, x, y, button) -> release.release(x, y, button));
			}
		});
	}
}
