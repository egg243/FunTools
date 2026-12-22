package dev.funstaff.tools.render;

import dev.funstaff.tools.game.Game;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.ShaderProgram;

public final class UiPipeline {
	/** Описание лежит в shaders/core/ui.json, игра собирает программу при первом кадре. */
	static final ShaderProgram UI = new ShaderProgram(Game.id("core/ui"), UiFormat.FORMAT, ShaderDefines.EMPTY);

	private UiPipeline() {
	}

	public static void init() {
	}
}
