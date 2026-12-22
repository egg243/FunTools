package dev.funstaff.tools.game;

import dev.funstaff.tools.render.Canvas;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;

public final class HudLayer {
	private HudLayer() {
	}

	/** Рисует под чатом. */
	public static void register(Consumer<Canvas> draw) {
		HudLayerRegistrationCallback.EVENT.register(layers ->
			layers.attachLayerBefore(IdentifiedLayer.CHAT, Game.id("hud"), (graphics, delta) -> draw.accept(new Canvas(graphics))));
	}
}
