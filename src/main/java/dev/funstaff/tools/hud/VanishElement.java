package dev.funstaff.tools.hud;

import dev.funstaff.tools.chat.VanishTracker;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;

final class VanishElement extends HudElement {
	private static final float PAD = 10;
	private static final float ICON = 14;
	private static final String LABEL = "Vanish";
	private float state;
	private float statusWidth;

	VanishElement() {
		super("vanish", Modules.VANISH_HUD, 0, 0.045F);
	}

	private static String status() {
		return VanishTracker.isVanished() ? "вкл" : "выкл";
	}

	@Override
	protected void update(Renderer2D r, float dt, boolean preview, boolean fresh) {
		boolean on = VanishTracker.isVanished();
		float target = r.width(Renderer2D.SEMIBOLD, status(), SIZE);
		this.statusWidth = fresh ? target : Theme.approach(this.statusWidth, target, dt, 14);
		this.state = fresh ? (on ? 1 : 0) : Theme.approach(this.state, on ? 1 : 0, dt, 9);
	}

	@Override
	public boolean isVisible(boolean preview) {
		return preview || VanishTracker.isVanished() || !Modules.VANISH_ONLY_ON.get();
	}

	@Override
	public float height(Renderer2D r, boolean preview) {
		return HEIGHT;
	}

	@Override
	public float width(Renderer2D r, boolean preview) {
		return PAD * 2 + ICON + 6 + r.width(Renderer2D.MEDIUM, LABEL, SIZE) + 8 + this.statusWidth;
	}

	@Override
	public void draw(Renderer2D r, float x, float y, float dt, boolean preview) {
		boolean on = VanishTracker.isVanished();
		int color = Theme.mix(Theme.MUTED, Theme.GOOD, this.state);
		float width = this.width(r, preview);
		pill(r, x, y, width, HEIGHT);
		r.stroke(x, y, width, HEIGHT, RADIUS, 1, Theme.alpha(Theme.GOOD, 0.45F * this.state));
		float pulse = Theme.pulse(this.state);
		float middle = y + HEIGHT / 2;
		r.icon(on ? Icon.EYE_OFF : Icon.EYE, x + PAD + ICON / 2, middle, ICON + 5 * pulse, color);
		float pen = x + PAD + ICON + 6;
		pen += r.text(Renderer2D.MEDIUM, LABEL, pen, middle, SIZE, Theme.TEXT) + 8;
		// Новое слово всплывает снизу
		float settled = on ? this.state : 1 - this.state;
		r.push(settled, 0, 5 * (1 - settled));
		r.text(Renderer2D.SEMIBOLD, status(), pen, middle, SIZE, color);
		r.pop();
	}
}
