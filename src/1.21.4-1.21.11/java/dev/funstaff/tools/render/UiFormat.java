package dev.funstaff.tools.render;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

final class UiFormat {
	static final VertexFormatElement LOCAL = VertexFormatElement.register(freeId(), 3, VertexFormatElement.Type.FLOAT, VertexFormatElement.Usage.UV, 2);
	static final VertexFormat FORMAT = VertexFormat.builder()
		.add("Position", VertexFormatElement.POSITION)
		.add("Color", VertexFormatElement.COLOR)
		.add("UV0", VertexFormatElement.UV0)
		.add("UV1", VertexFormatElement.UV1)
		.add("UV2", VertexFormatElement.UV2)
		.add("UV3", LOCAL)
		.build();

	private UiFormat() {
	}

	/** Номера общие на всю игру, ищем с конца, чтобы не занять номер другого мода. */
	private static int freeId() {
		int id = VertexFormatElement.MAX_COUNT - 1;
		while (VertexFormatElement.byId(id) != null) {
			id--;
		}
		return id;
	}
}
