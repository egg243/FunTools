package dev.funstaff.tools.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

final class UiVertex {
	private UiVertex() {
	}

	/** Координаты относительно центра фигуры. */
	static void local(VertexConsumer out, float x, float y) {
		out.setUv3(x, y);
	}
}
