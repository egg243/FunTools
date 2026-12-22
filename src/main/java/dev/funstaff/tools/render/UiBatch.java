package dev.funstaff.tools.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.Arrays;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.jspecify.annotations.Nullable;

/** Пачка прямоугольников с общей текстурой: один элемент GUI, один draw call. После отправки вершин возвращается в пул. */
final class UiBatch implements GuiElementRenderState {
	private static final int FLOATS = 12;
	private static final int INTS = 4;

	private float[] floats = new float[FLOATS * 256];
	private int[] ints = new int[INTS * 256];
	private int count;
	private float minX;
	private float minY;
	private float maxX;
	private float maxY;
	private TextureSetup texture = TextureSetup.noTexture();
	private @Nullable ScreenRectangle bounds;

	void start(TextureSetup texture) {
		this.texture = texture;
		this.count = 0;
		this.bounds = null;
		this.minX = this.minY = Float.MAX_VALUE;
		this.maxX = this.maxY = -Float.MAX_VALUE;
	}

	boolean isEmpty() {
		return this.count == 0;
	}

	void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float lx0, float ly0, float lx1, float ly1, int uv1, int uv2, int left, int right) {
		int f = this.count * FLOATS;
		int i = this.count * INTS;
		if (f == this.floats.length) {
			this.floats = Arrays.copyOf(this.floats, f * 2);
			this.ints = Arrays.copyOf(this.ints, i * 2);
		}
		float[] a = this.floats;
		a[f] = x0;
		a[f + 1] = y0;
		a[f + 2] = x1;
		a[f + 3] = y1;
		a[f + 4] = u0;
		a[f + 5] = v0;
		a[f + 6] = u1;
		a[f + 7] = v1;
		a[f + 8] = lx0;
		a[f + 9] = ly0;
		a[f + 10] = lx1;
		a[f + 11] = ly1;
		int[] b = this.ints;
		b[i] = uv1;
		b[i + 1] = uv2;
		b[i + 2] = left;
		b[i + 3] = right;
		this.count++;
		this.minX = Math.min(this.minX, x0);
		this.minY = Math.min(this.minY, y0);
		this.maxX = Math.max(this.maxX, x1);
		this.maxY = Math.max(this.maxY, y1);
	}

	void finish() {
		int x = (int) Math.floor(this.minX);
		int y = (int) Math.floor(this.minY);
		this.bounds = new ScreenRectangle(x, y, (int) Math.ceil(this.maxX) - x, (int) Math.ceil(this.maxY) - y);
	}

	@Override
	public void buildVertices(VertexConsumer out) {
		float[] a = this.floats;
		int[] b = this.ints;
		for (int q = 0, f = 0, i = 0; q < this.count; q++, f += FLOATS, i += INTS) {
			int uv1 = b[i];
			int uv2 = b[i + 1];
			int left = b[i + 2];
			int right = b[i + 3];
			vertex(out, a[f], a[f + 1], left, a[f + 4], a[f + 5], uv1, uv2, a[f + 8], a[f + 9]);
			vertex(out, a[f], a[f + 3], left, a[f + 4], a[f + 7], uv1, uv2, a[f + 8], a[f + 11]);
			vertex(out, a[f + 2], a[f + 3], right, a[f + 6], a[f + 7], uv1, uv2, a[f + 10], a[f + 11]);
			vertex(out, a[f + 2], a[f + 1], right, a[f + 6], a[f + 5], uv1, uv2, a[f + 10], a[f + 9]);
		}
		Renderer2D.recycle(this);
	}

	private static void vertex(VertexConsumer out, float x, float y, int color, float u, float v, int uv1, int uv2, float lx, float ly) {
		// Overlay и Light пишут уже упакованную пару short одним числом
		out.addVertex(x, y, 0.0F).setColor(color).setUv(u, v).setOverlay(uv1).setLight(uv2).setUv3(lx, ly);
	}

	@Override
	public RenderPipeline pipeline() {
		return UiPipeline.UI;
	}

	@Override
	public TextureSetup textureSetup() {
		return this.texture;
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
