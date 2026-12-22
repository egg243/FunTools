package dev.funstaff.tools.game;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

/** Мышь при открытом чате. */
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

	public static void register(Press press, Release release) {
		ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
			if (screen instanceof ChatScreen) {
				ScreenMouseEvents.allowMouseClick(screen).register((current, event) ->
					!press.press(minecraft, event.x(), event.y(), event.button(), event.hasShiftDown()));
				ScreenMouseEvents.beforeMouseRelease(screen).register((current, event) -> release.release(event.x(), event.y(), event.button()));
			}
		});
	}
}
