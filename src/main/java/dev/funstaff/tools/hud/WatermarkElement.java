package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import java.time.LocalTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Название, FPS, пинг и время. Строки пересобираются дважды в секунду, а не каждый кадр. */
final class WatermarkElement extends HudElement {
	private static final long REFRESH = 500;
	private static final float ICON = 13;
	private static final float LOGO = 17;
	private static final float GAP = 10;
	private static final float PAD = 10;
	private static final Icon[] ICONS = {Icon.GAUGE, Icon.SIGNAL, Icon.CLOCK};
	/** Ширина текста и заметность частей: FPS, пинг, время. */
	private final float[] widths = new float[3];
	private final float[] parts = new float[3];
	private float name;
	private String fps = "";
	private String ping = "";
	private String time = "";
	private long updated = Long.MIN_VALUE / 2;

	WatermarkElement() {
		super("watermark", Modules.WATERMARK, 0, 0);
	}

	private void refresh() {
		long now = Game.millis();
		if (now - this.updated < REFRESH) {
			return;
		}
		this.updated = now;
		Minecraft minecraft = Minecraft.getInstance();
		this.fps = minecraft.getFps() + " fps";
		PlayerInfo self = minecraft.player == null ? null : minecraft.player.connection.getPlayerInfo(minecraft.player.getUUID());
		this.ping = (self == null ? 0 : self.getLatency()) + " ms";
		LocalTime clock = LocalTime.now();
		this.time = (clock.getHour() < 10 ? "0" : "") + clock.getHour() + (clock.getMinute() < 10 ? ":0" : ":") + clock.getMinute();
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
	protected void update(Renderer2D r, float dt, boolean preview, boolean fresh) {
		this.refresh();
		this.name = glide(this.name, r.width(Renderer2D.SEMIBOLD, Modules.MARK_NAME.get(), SIZE), dt, fresh);
		boolean[] on = {Modules.MARK_FPS.get(), Modules.MARK_PING.get(), Modules.MARK_TIME.get()};
		for (int i = 0; i < on.length; i++) {
			this.widths[i] = glide(this.widths[i], r.width(Renderer2D.MEDIUM, this.value(i), SIZE), dt, fresh);
			this.parts[i] = glide(this.parts[i], on[i] ? 1 : 0, dt, fresh);
		}
	}

	private static float glide(float value, float target, float dt, boolean fresh) {
		return fresh ? target : Theme.approach(value, target, dt, 14);
	}

	private String value(int part) {
		return part == 0 ? this.fps : part == 1 ? this.ping : this.time;
	}

	private float partWidth(int part) {
		return this.parts[part] * (GAP * 2 + ICON + 5 + this.widths[part]);
	}

	@Override
	public float width(Renderer2D r, boolean preview) {
		float width = PAD * 2 + LOGO + 6 + this.name;
		for (int i = 0; i < this.parts.length; i++) {
			width += this.partWidth(i);
		}
		return width;
	}

	@Override
	public void draw(Renderer2D r, float x, float y, float dt, boolean preview) {
		float width = this.width(r, preview);
		pill(r, x, y, width, HEIGHT);
		float middle = y + HEIGHT / 2;
		float pen = x + PAD;
		r.logo(pen + LOGO / 2, middle, LOGO, 4);
		pen += LOGO + 6;
		r.pushClip(x, y, width, HEIGHT);
		r.text(Renderer2D.SEMIBOLD, Modules.MARK_NAME.get(), pen, middle, SIZE, Theme.TEXT);
		pen += this.name;
		for (int i = 0; i < this.parts.length; i++) {
			if (this.parts[i] > 0) {
				r.push(this.parts[i], 0, 0);
				this.drawPart(r, ICONS[i], this.value(i), pen, middle);
				r.pop();
				pen += this.partWidth(i);
			}
		}
		r.popClip();
	}

	private void drawPart(Renderer2D r, Icon icon, String text, float x, float middle) {
		r.rect(x + GAP - 1.5F, middle - 1.5F, 3, 3, 1.5F, Theme.FAINT);
		x += GAP * 2;
		r.icon(icon, x + ICON / 2, middle, ICON, Theme.accent());
		r.text(Renderer2D.MEDIUM, text, x + ICON + 5, middle, SIZE, Theme.TEXT);
	}
}
