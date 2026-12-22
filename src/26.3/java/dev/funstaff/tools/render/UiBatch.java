package dev.funstaff.tools.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Objects;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

final class UiBatch extends QuadBatch implements GuiElementRenderState {
	@Override
	public void buildVertices(VertexConsumer out) {
		this.write(out);
	}

	@Override
	public RenderPipeline pipeline() {
		return UiPipeline.UI;
	}

	@Override
	public TextureSetup textureSetup() {
		return Objects.requireNonNull(this.texture).setup;
	}

	@Override
	public @Nullable ScreenRectangle scissorArea() {
		return null;
	}

	@Override
	public @Nullable ScreenRectangle bounds() {
		return this.bounds;
	}
}
