package dev.funstaff.tools.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import dev.funstaff.tools.FunStaffTools;
import dev.funstaff.tools.mixin.RenderPipelinesInvoker;
import net.minecraft.client.renderer.BindGroupLayouts;

public final class UiPipeline {
	/** Имена атрибутов заданы игрой: BufferBuilder пишет только их. */
	private static final VertexFormat FORMAT = VertexFormat.builder(0)
		.addAttribute("Position", GpuFormat.RGB32_FLOAT)
		.addAttribute("Color", GpuFormat.RGBA8_UNORM)
		.addAttribute("UV0", GpuFormat.RG32_FLOAT)
		.addAttribute("UV1", GpuFormat.RG16_SINT)
		.addAttribute("UV2", GpuFormat.RG16_SINT)
		.addAttribute("UV3", GpuFormat.RG32_FLOAT)
		.build();

	static final RenderPipeline UI = RenderPipelinesInvoker.funstaff$register(
		RenderPipeline.builder()
			.withLocation(FunStaffTools.id("pipeline/ui"))
			.withVertexShader(FunStaffTools.id("core/ui"))
			.withFragmentShader(FunStaffTools.id("core/ui"))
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
