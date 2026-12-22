package dev.funstaff.tools.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.mixin.RenderPipelinesInvoker;
import java.util.Objects;
import net.minecraft.client.renderer.BindGroupLayouts;

public final class UiPipeline {
	private static final VertexFormat FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT)
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)
		.addAttribute("UV0", GpuFormat.RG32_FLOAT)
		.addAttribute("UV1", GpuFormat.RG16_SINT)
		.addAttribute("UV2", GpuFormat.RG16_SINT)
		.addAttribute("UV3", GpuFormat.RG32_FLOAT)
		.build();
	static final int LOCAL_OFFSET = Objects.requireNonNull(FORMAT.getElement("UV3")).offset();

	static final RenderPipeline UI = RenderPipelinesInvoker.funstaff$register(
		RenderPipeline.builder()
			.withLocation(Game.id("pipeline/ui"))
			.withVertexShader(Game.id("core/ui"))
			.withFragmentShader(Game.id("core/ui"))
			.withBindGroupLayout(BindGroupLayouts.GLOBALS)
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.SAMPLER0)
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
			.withVertexBinding(0, FORMAT)
			.withPrimitiveTopology(PrimitiveTopology.QUADS)
			.build()
	);

	private UiPipeline() {
	}

	/** Pipeline должен попасть в список до первой загрузки ресурсов, иначе игра его не скомпилирует. */
	public static void init() {
	}
}
