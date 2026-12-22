package dev.funstaff.tools.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Objects;

/** В этой версии игра рисует интерфейс сразу, поэтому пачка сама вызывает отрисовку. */
final class UiBatch extends QuadBatch {
	void draw() {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableDepthTest();
		RenderSystem.setShader(UiPipeline.UI);
		RenderSystem.setShaderTexture(0, Objects.requireNonNull(this.texture).id);
		BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, UiFormat.FORMAT);
		this.write(out);
		BufferUploader.drawWithShader(out.buildOrThrow());
		RenderSystem.disableBlend();
	}
}
