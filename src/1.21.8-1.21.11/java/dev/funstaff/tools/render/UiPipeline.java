package dev.funstaff.tools.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.funstaff.tools.game.Game;
import net.minecraft.client.renderer.RenderPipelines;

public final class UiPipeline {
	static final RenderPipeline UI = RenderPipelines.register(
		RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Game.id("pipeline/ui"))
			.withVertexShader(Game.id("core/ui"))
			.withFragmentShader(Game.id("core/ui"))
			.withSampler("Sampler0")
			.withBlend(BlendFunction.TRANSLUCENT)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withVertexFormat(UiFormat.FORMAT, VertexFormat.Mode.QUADS)
			.build()
	);

	private UiPipeline() {
	}

	/** Pipeline должен попасть в список до первой загрузки ресурсов, иначе игра его не скомпилирует. */
	public static void init() {
	}
}
