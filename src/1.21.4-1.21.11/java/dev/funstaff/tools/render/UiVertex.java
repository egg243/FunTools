package dev.funstaff.tools.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.funstaff.tools.mixin.BufferBuilderInvoker;
import org.lwjgl.system.MemoryUtil;

final class UiVertex {
	private UiVertex() {
	}

	/** Координаты относительно центра фигуры. BufferBuilder этой версии не умеет писать свои атрибуты сам. */
	static void local(VertexConsumer out, float x, float y) {
		long at = ((BufferBuilderInvoker) out).funstaff$beginElement(UiFormat.LOCAL);
		MemoryUtil.memPutFloat(at, x);
		MemoryUtil.memPutFloat(at + 4, y);
	}
}
