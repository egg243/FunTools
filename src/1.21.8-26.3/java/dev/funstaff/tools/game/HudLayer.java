package dev.funstaff.tools.game;

import dev.funstaff.tools.render.Canvas;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public final class HudLayer {
	private HudLayer() {
	}

	/** Рисует под чатом. */
	public static void register(Consumer<Canvas> draw) {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Game.id("hud"), (graphics, delta) -> draw.accept(new Canvas(graphics)));
	}
}
