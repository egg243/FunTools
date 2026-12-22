package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.punish.BanCooldown;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;

/** «Бан готов» или отсчёт КД с полоской. */
final class BanTimerElement extends HudElement {
	private static final float PAD = 10;
	private static final float ICON = 14;
	private static final String LABEL = "Бан";
	/** 1: банить можно, 0: идёт КД. */
	private float ready;
	private float statusWidth;

	BanTimerElement() {
		super("ban_timer", Modules.BAN_TIMER, 0, 0.228F);
	}

	private static String status(int seconds) {
		return seconds == 0 ? "готов" : seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}

	@Override
	protected void update(Renderer2D r, float dt, boolean preview, boolean fresh) {
		int seconds = BanCooldown.seconds();
		// Цифры разной ширины, без замены панель дрожала бы каждую секунду
		float target = r.width(Renderer2D.SEMIBOLD, status(seconds).replaceAll("\\d", "0"), SIZE);
		this.statusWidth = fresh ? target : Theme.approach(this.statusWidth, target, dt, 14);
		this.ready = fresh ? (seconds == 0 ? 1 : 0) : Theme.approach(this.ready, seconds == 0 ? 1 : 0, dt, 9);
	}

	@Override
	public boolean isVisible(boolean preview) {
		return true;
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
		int seconds = BanCooldown.seconds();
		int color = Theme.mix(Theme.accent(), Theme.GOOD, this.ready);
		float width = this.width(r, preview);
		pill(r, x, y, width, HEIGHT);
		float middle = y + HEIGHT / 2;
		r.icon(Icon.BAN, x + PAD + ICON / 2, middle, ICON + 5 * Theme.pulse(this.ready), color);
		float pen = x + PAD + ICON + 6;
		pen += r.text(Renderer2D.MEDIUM, LABEL, pen, middle, SIZE, Theme.TEXT) + 8;
		// Новая надпись всплывает снизу
		float settled = seconds == 0 ? this.ready : 1 - this.ready;
		r.push(settled, 0, 5 * (1 - settled));
		r.text(Renderer2D.SEMIBOLD, status(seconds), pen, middle, SIZE, color);
		r.pop();
		if (seconds > 0) {
			r.rect(x + PAD, y + HEIGHT - 3, (width - PAD * 2) * BanCooldown.fraction(), 1.5F, 0.75F, color);
		}
	}
}
