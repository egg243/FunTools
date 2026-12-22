package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.Module;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;

/** Элемент HUD. Положение хранится долей свободного места, поэтому не съезжает при смене размера окна. */
public abstract class HudElement {
	protected static final float HEIGHT = 26;
	protected static final float RADIUS = 8;
	protected static final float SIZE = 12;
	public final String id;
	public final Module module;
	private float x;
	private float y;
	private float shown;

	protected HudElement(String id, Module module, float x, float y) {
		this.id = id;
		this.module = module;
		this.x = x;
		this.y = y;
	}

	public final float x() {
		return this.x;
	}

	public final float y() {
		return this.y;
	}

	public final void setX(float x) {
		this.x = Float.isFinite(x) ? Math.clamp(x, 0, 1) : 0;
	}

	public final void setY(float y) {
		this.y = Float.isFinite(y) ? Math.clamp(y, 0, 1) : 0;
	}

	/** Шаг анимации, один раз за кадр до расчёта места. */
	final void advance(Renderer2D r, float dt, boolean preview) {
		boolean visible = this.module.isEnabled() && this.isVisible(preview);
		if (visible || this.shown > 0) {
			this.update(r, dt, preview, visible && this.shown == 0);
		}
		this.shown = Theme.approach(this.shown, visible ? 1 : 0, dt, 12);
	}

	/** Насколько элемент появился, от 0 до 1. */
	final float shown() {
		return this.shown;
	}

	/** Анимации содержимого. fresh: элемент только появляется, размеры нужны сразу итоговые. */
	protected void update(Renderer2D r, float dt, boolean preview, boolean fresh) {
	}

	/** Насколько элемент выезжает из-за края при появлении. */
	protected float slide() {
		return 18;
	}

	/** preview: показать пример содержимого в редакторе. */
	public abstract boolean isVisible(boolean preview);

	public abstract float width(Renderer2D r, boolean preview);

	public abstract float height(Renderer2D r, boolean preview);

	public abstract void draw(Renderer2D r, float x, float y, float dt, boolean preview);

	protected static void pill(Renderer2D r, float x, float y, float w, float h) {
		r.shadow(x, y + 2, w, h, RADIUS, 8, 0x50000000);
		r.rect(x, y, w, h, RADIUS, Theme.pill());
		r.stroke(x, y, w, h, RADIUS, 1, Theme.LINE);
	}
}
