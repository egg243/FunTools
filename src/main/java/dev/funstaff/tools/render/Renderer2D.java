package dev.funstaff.tools.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import dev.funstaff.tools.mixin.GuiGraphicsExtractorAccessor;
import java.util.ArrayDeque;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Рендер мода. Фигуры, текст и иконки идут одним шейдером и одной текстурой, обрезка считается на CPU,
 * поэтому кадр интерфейса укладывается в один draw call. Новая пачка нужна только для голов игроков.
 * Координаты задаются в своих единицах, begin задаёт их масштаб к координатам GUI.
 */
public final class Renderer2D {
	public static final Renderer2D INSTANCE = new Renderer2D();
	public static final int MEDIUM = Atlas.MEDIUM;
	public static final int SEMIBOLD = Atlas.SEMIBOLD;

	private static final int FILL = 0;
	private static final int STROKE = 1;
	private static final int SHADOW = 2;
	private static final int SDF = 3;
	private static final int IMAGE = 4;
	private static final int POOL_LIMIT = 16;
	private static final ArrayDeque<UiBatch> POOL = new ArrayDeque<>();

	private @Nullable Atlas atlas;
	private @Nullable GuiGraphicsExtractor graphics;
	private UiBatch batch = new UiBatch();
	private float scale = 1;
	private float alpha = 1;
	private float zoom = 1;
	private float moveX;
	private float moveY;
	private final float[] states = new float[4 * 16];
	private int stateDepth;
	private final float[] clips = new float[4 * 16];
	private int clipDepth;

	private Renderer2D() {
	}

	static void recycle(UiBatch batch) {
		if (POOL.size() < POOL_LIMIT) {
			POOL.push(batch);
		}
	}

	public void begin(GuiGraphicsExtractor graphics, float scale) {
		if (this.graphics != null) {
			throw new IllegalStateException("Renderer2D уже рисует");
		}
		this.graphics = graphics;
		this.scale = scale;
		this.alpha = 1;
		this.zoom = 1;
		this.moveX = 0;
		this.moveY = 0;
		this.stateDepth = 0;
		this.clipDepth = 0;
		this.startBatch(this.atlas().setup);
	}

	public void end() {
		this.flush();
		this.graphics = null;
	}

	private void startBatch(TextureSetup texture) {
		UiBatch pooled = POOL.poll();
		this.batch = pooled != null ? pooled : new UiBatch();
		this.batch.start(texture);
	}

	private void flush() {
		if (this.batch.isEmpty()) {
			recycle(this.batch);
			return;
		}
		this.batch.finish();
		((GuiGraphicsExtractorAccessor) Objects.requireNonNull(this.graphics)).funstaff$renderState().addGuiElement(this.batch);
	}

	private Atlas atlas() {
		if (this.atlas == null) {
			this.atlas = new Atlas();
		}
		return this.atlas;
	}

	/**
	 * Прозрачность, масштаб вокруг cx, cy и сдвиг для всего, что рисуется до pop. Меняется только картинка:
	 * обрезка и зоны нажатия остаются в исходных координатах.
	 */
	public void push(float alpha, float zoom, float cx, float cy, float dx, float dy) {
		int s = this.stateDepth++ * 4;
		this.states[s] = this.alpha;
		this.states[s + 1] = this.zoom;
		this.states[s + 2] = this.moveX;
		this.states[s + 3] = this.moveY;
		this.moveX += this.zoom * (cx - cx * zoom + dx);
		this.moveY += this.zoom * (cy - cy * zoom + dy);
		this.zoom *= zoom;
		this.alpha *= Math.clamp(alpha, 0, 1);
	}

	public void push(float alpha, float dx, float dy) {
		this.push(alpha, 1, 0, 0, dx, dy);
	}

	public void pop() {
		int s = --this.stateDepth * 4;
		this.alpha = this.states[s];
		this.zoom = this.states[s + 1];
		this.moveX = this.states[s + 2];
		this.moveY = this.states[s + 3];
	}

	// ---- Обрезка ----

	public void pushClip(float x, float y, float w, float h) {
		float x1 = x + w;
		float y1 = y + h;
		if (this.clipDepth > 0) {
			int p = (this.clipDepth - 1) * 4;
			x = Math.max(x, this.clips[p]);
			y = Math.max(y, this.clips[p + 1]);
			x1 = Math.min(x1, this.clips[p + 2]);
			y1 = Math.min(y1, this.clips[p + 3]);
		}
		int c = this.clipDepth++ * 4;
		this.clips[c] = x;
		this.clips[c + 1] = y;
		this.clips[c + 2] = x1;
		this.clips[c + 3] = y1;
	}

	public void popClip() {
		this.clipDepth--;
	}

	public boolean isClipped(float x, float y) {
		if (this.clipDepth == 0) {
			return false;
		}
		int c = (this.clipDepth - 1) * 4;
		return x < this.clips[c] || y < this.clips[c + 1] || x >= this.clips[c + 2] || y >= this.clips[c + 3];
	}

	// ---- Фигуры ----

	public void rect(float x, float y, float w, float h, float radius, int color) {
		this.shape(FILL, x, y, w, h, radius, 0, 1, color);
	}

	public void stroke(float x, float y, float w, float h, float radius, float width, int color) {
		this.shape(STROKE, x, y, w, h, radius, width, 1, color);
	}

	public void shadow(float x, float y, float w, float h, float radius, float blur, int color) {
		this.shape(SHADOW, x, y, w, h, radius, blur, blur, color);
	}

	private void shape(int mode, float x, float y, float w, float h, float radius, float param, float pad, int color) {
		float hw = w / 2;
		float hh = h / 2;
		radius = Math.min(radius, Math.min(hw, hh));
		this.quad(x - pad, y - pad, x + w + pad, y + h + pad, 0, 0, 0, 0, -hw - pad, -hh - pad, hw + pad, hh + pad, mode, radius, param, hw, hh, color);
	}

	private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float lx0, float ly0, float lx1, float ly1, int mode, float radius, float param, float hw, float hh, int color) {
		int a = Math.round((color >>> 24) * this.alpha);
		if (a <= 0 || x1 <= x0 || y1 <= y0) {
			return;
		}
		if (this.clipDepth > 0) {
			int c = (this.clipDepth - 1) * 4;
			float cx0 = this.clips[c];
			float cy0 = this.clips[c + 1];
			float cx1 = this.clips[c + 2];
			float cy1 = this.clips[c + 3];
			if (x0 >= cx1 || y0 >= cy1 || x1 <= cx0 || y1 <= cy0) {
				return;
			}
			float w = x1 - x0;
			float h = y1 - y0;
			float du = (u1 - u0) / w;
			float dv = (v1 - v0) / h;
			// Локальные координаты идут в тех же единицах, что и экранные
			if (x0 < cx0) {
				float d = cx0 - x0;
				x0 = cx0;
				u0 += d * du;
				lx0 += d;
			}
			if (x1 > cx1) {
				float d = x1 - cx1;
				x1 = cx1;
				u1 -= d * du;
				lx1 -= d;
			}
			if (y0 < cy0) {
				float d = cy0 - y0;
				y0 = cy0;
				v0 += d * dv;
				ly0 += d;
			}
			if (y1 > cy1) {
				float d = y1 - cy1;
				y1 = cy1;
				v1 -= d * dv;
				ly1 -= d;
			}
		}
		int argb = a << 24 | color & 0xFFFFFF;
		int uv1 = mode | Math.round(param * 8) << 3 | Math.round(radius * 8) << 16;
		int uv2 = Math.round(hw * 8) & 0xFFFF | Math.round(hh * 8) << 16;
		float s = this.scale * this.zoom;
		float mx = this.moveX * this.scale;
		float my = this.moveY * this.scale;
		this.batch.quad(x0 * s + mx, y0 * s + my, x1 * s + mx, y1 * s + my, u0, v0, u1, v1, lx0, ly0, lx1, ly1, uv1, uv2, argb, argb);
	}

	// ---- Текст и иконки ----

	/** y задаёт середину строки по высоте заглавных букв. Возвращает ширину. */
	public float text(int face, String text, float x, float y, float size, int color) {
		Atlas atlas = this.atlas();
		float k = size / atlas.em;
		float baseline = y + atlas.capHeight * k / 2;
		float pen = x;
		for (int i = 0; i < text.length(); i++) {
			Atlas.Glyph g = atlas.glyph(face, text.charAt(i));
			if (g.w() > 0) {
				this.sprite(g, pen + g.left() * k, baseline + g.top() * k, k, color);
			}
			pen += g.advance() * k;
		}
		return pen - x;
	}

	public float width(int face, String text, float size) {
		Atlas atlas = this.atlas();
		float width = 0;
		for (int i = 0; i < text.length(); i++) {
			width += atlas.glyph(face, text.charAt(i)).advance();
		}
		return width * size / atlas.em;
	}

	/** Обрезает строку с многоточием, если она шире max. */
	public String fit(int face, String text, float size, float max) {
		if (this.width(face, text, size) <= max) {
			return text;
		}
		Atlas atlas = this.atlas();
		float k = size / atlas.em;
		float left = max - atlas.glyph(face, '…').advance() * k;
		int end = 0;
		while (end < text.length()) {
			left -= atlas.glyph(face, text.charAt(end)).advance() * k;
			if (left < 0) {
				break;
			}
			end++;
		}
		return text.substring(0, end).stripTrailing() + "…";
	}

	/** x, y задают центр иконки. */
	public void icon(Icon icon, float x, float y, float size, int color) {
		Atlas atlas = this.atlas();
		Atlas.Glyph g = atlas.icon(icon);
		float k = size / atlas.iconSize;
		this.sprite(g, x - size / 2 + g.left() * k, y - size / 2 + g.top() * k, k, color);
	}

	private void sprite(Atlas.Glyph g, float x, float y, float k, int color) {
		this.quad(x, y, x + g.w() * k, y + g.h() * k, g.u0(), g.v0(), g.u1(), g.v1(), 0, 0, 0, 0, SDF, 0, 0, 0, 0, color);
	}

	// ---- Голова игрока ----

	public void head(Identifier skin, float x, float y, float size, float radius) {
		AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(skin);
		this.flush();
		this.startBatch(TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)));
		float half = size / 2;
		this.quad(x, y, x + size, y + size, 8 / 64F, 8 / 64F, 16 / 64F, 16 / 64F, -half, -half, half, half, IMAGE, radius, 0, half, half, 0xFFFFFFFF);
		this.quad(x, y, x + size, y + size, 40 / 64F, 8 / 64F, 48 / 64F, 16 / 64F, -half, -half, half, half, IMAGE, radius, 0, half, half, 0xFFFFFFFF);
		this.flush();
		this.startBatch(this.atlas().setup);
	}
}
