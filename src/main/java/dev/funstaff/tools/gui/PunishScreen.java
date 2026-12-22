package dev.funstaff.tools.gui;

import dev.funstaff.tools.config.Setting.Reason;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.game.KeyPress;
import dev.funstaff.tools.punish.PunishType;
import dev.funstaff.tools.punish.Punishments;
import dev.funstaff.tools.render.Canvas;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import dev.funstaff.tools.render.UiTexture;
import java.util.List;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;

/** Выбор причины. Команда уходит только по клику на причину или на «Выдать». */
public final class PunishScreen extends UiScreen {
	private static final float W = 340;
	private static final float ROW = 34;
	private static final int VISIBLE = 7;
	private static final float HEAD = 104;
	private static final float FOOT = 52;
	private final String player;
	private PunishType type;
	private String customReason = "";
	private String customTime = "";
	/** Своя причина взята из списка, и без срока её выдавать нельзя. */
	private boolean timeRequired;
	private boolean customIp;
	private float scroll;
	private float scrollTarget;

	public PunishScreen(String player, PunishType type) {
		super("Наказание: " + player);
		this.player = player;
		this.type = type;
	}

	@Override
	protected float contentWidth() {
		return W;
	}

	@Override
	protected float contentHeight() {
		return HEAD + VISIBLE * ROW + FOOT;
	}

	@Override
	protected void drawBackground(Canvas canvas) {
		canvas.fill(Theme.alpha(0x40000000, this.shown()));
	}

	private UiTexture skin() {
		ClientPacketListener connection = this.minecraft.getConnection();
		if (connection != null) {
			for (PlayerInfo info : connection.getOnlinePlayers()) {
				if (Game.name(info.getProfile()).equalsIgnoreCase(this.player)) {
					return UiTexture.skin(info.getSkin());
				}
			}
		}
		if (this.minecraft.level != null) {
			for (AbstractClientPlayer nearby : this.minecraft.level.players()) {
				if (Game.name(nearby.getGameProfile()).equals(this.player)) {
					return UiTexture.skin(nearby.getSkin());
				}
			}
		}
		return UiTexture.defaultSkin();
	}

	private void choose(Reason reason) {
		if (reason.asksTime() && !reason.text().isBlank()) {
			this.customReason = reason.text();
			this.customTime = "";
			this.timeRequired = true;
			this.customIp = reason.ip();
			this.focus = new TextInput("time", "", 20, this::setCustomTime);
		} else {
			this.punish(reason);
		}
	}

	private void setCustomTime(String value) {
		this.customTime = value.strip();
	}

	private void setCustomReason(String value) {
		this.customReason = value;
		if (value.isBlank()) {
			this.timeRequired = false;
			this.customIp = false;
		}
	}

	private boolean customReady() {
		return !this.customReason.isBlank() && !this.customTime.equals(Reason.ASK) && !(this.timeRequired && this.customTime.isEmpty());
	}

	private void punish(Reason reason) {
		if (!reason.text().isBlank()) {
			Punishments.punish(this.type, this.player, reason);
			this.onClose();
		}
	}

	@Override
	protected void draw() {
		List<Reason> reasons = this.type.reasons.get();
		float listHeight = this.glide("height", Math.clamp(reasons.size(), 1, VISIBLE) * ROW, 20);
		float h = HEAD + listHeight + FOOT;
		float x = Math.round((this.screenWidth - W) / 2);
		float y = (this.screenHeight - h) / 2;
		this.r.shadow(x, y + 5, W, h, 14, 22, 0x80000000);
		this.r.rect(x, y, W, h, 12, Theme.panel());
		this.r.stroke(x, y, W, h, 12, 1, Theme.LINE);

		this.r.head(this.skin(), x + 16, y + 14, 34, 8);
		this.r.text(Renderer2D.SEMIBOLD, this.r.fit(Renderer2D.SEMIBOLD, this.player, 15, W - 110), x + 60, y + 25, 15, Theme.TEXT);
		this.r.text(Renderer2D.MEDIUM, this.timeRequired && this.customTime.isEmpty() ? "Впиши срок: 3d, 12h или навсегда" : "Выбери причину", x + 60, y + 42, 11, Theme.MUTED);
		this.iconButton(Icon.CLOSE, x + W - 24, y + 25, 14, Theme.MUTED, 0, Float.MAX_VALUE, button -> this.onClose());

		float tab = (W - 32 - 8) / 2;
		float slide = this.glide("tab", this.type.ordinal(), 18);
		for (PunishType option : PunishType.values()) {
			this.r.rect(x + 16 + option.ordinal() * (tab + 8), y + 62, tab, 30, 7, 0x12FFFFFF);
		}
		this.r.rect(x + 16 + slide * (tab + 8), y + 62, tab, 30, 7, Theme.accent());
		for (PunishType option : PunishType.values()) {
			float tx = x + 16 + option.ordinal() * (tab + 8);
			float t = this.animate("type." + option.name(), option == this.type);
			float hover = this.animate("typehover." + option.name(), this.hovered(tx, y + 62, tab, 30));
			this.r.rect(tx, y + 62, tab, 30, 7, Theme.alpha(0x14FFFFFF, hover));
			float w = 20 + this.r.width(Renderer2D.SEMIBOLD, option.title, 12.5F);
			int color = Theme.mix(Theme.MUTED, 0xFFFFFFFF, t);
			this.r.icon(option.icon, tx + (tab - w) / 2 + 7, y + 77, 14, color);
			this.r.text(Renderer2D.SEMIBOLD, option.title, tx + (tab - w) / 2 + 20, y + 77, 12.5F, color);
			this.zone(tx, y + 62, tab, 30, button -> {
				if (option != this.type) {
					this.turnPage(option.ordinal() > this.type.ordinal() ? 14 : -14, 0);
				}
				if (option != this.type && this.timeRequired) {
					this.setCustomReason("");
				}
				this.type = option;
				this.scroll = 0;
				this.scrollTarget = 0;
			});
		}

		float top = y + HEAD;
		float bottom = top + listHeight;
		float max = Math.max(0, reasons.size() * ROW - Math.clamp(reasons.size(), 1, VISIBLE) * ROW);
		this.scrollTarget = Math.clamp(this.scrollTarget, 0, max);
		this.scroll = Math.clamp(Theme.approach(this.scroll, this.scrollTarget, this.dt, 18), 0, max);
		if (reasons.isEmpty()) {
			this.r.text(Renderer2D.MEDIUM, "Список пуст, впиши причину ниже", x + 18, top + ROW / 2, 12, Theme.MUTED);
		}
		this.r.pushClip(x, top, W, listHeight);
		for (int i = 0; i < reasons.size(); i++) {
			float ry = top + i * ROW - this.scroll;
			if (ry + ROW > top && ry < bottom) {
				this.pushRow(i);
				this.drawReason(i, reasons.get(i), x + 16, ry, W - 32, top, bottom);
				this.r.pop();
			}
		}
		this.r.popClip();

		float fy = bottom + 12;
		this.field("reason", this.customReason, "Своя причина", 100, x + 16, fy, W - 32 - 66 - 78, 0, Float.MAX_VALUE, this::setCustomReason);
		this.field("time", this.customTime, "Срок", 20, x + W - 16 - 70 - 8 - 60, fy, 60, 0, Float.MAX_VALUE, this::setCustomTime);
		this.button("Выдать", x + W - 16 - 70, fy, 70, 26, this.customReady());
		this.zone(x + W - 16 - 70, fy, 70, 26, button -> this.punishCustom());
	}

	private void punishCustom() {
		if (this.customReady()) {
			String time = this.customTime.equalsIgnoreCase("навсегда") ? "" : this.customTime;
			this.punish(new Reason(this.customReason.strip(), time, this.customIp));
		}
	}

	private void drawReason(int index, Reason reason, float x, float y, float w, float top, float bottom) {
		boolean usable = !reason.text().isBlank();
		float hover = this.animate("reason." + index, usable && this.hovered(x, y, w, ROW - 4));
		this.r.rect(x, y, w, ROW - 4, 7, Theme.mix(Theme.CARD, Theme.alpha(Theme.accent(), 0.24F), hover));
		this.r.rect(x, y + 7, 2.5F, ROW - 18, 1.25F, Theme.alpha(Theme.accent(), hover));
		String time = reason.asksTime() ? "срок?" : reason.time();
		if (reason.ip()) {
			time = time.isEmpty() ? "IP" : "IP, " + time;
		}
		float timeWidth = this.r.width(Renderer2D.SEMIBOLD, time, 11);
		String text = usable ? reason.text() : "Пустая причина";
		this.r.text(Renderer2D.MEDIUM, this.r.fit(Renderer2D.MEDIUM, text, 12.5F, w - 40 - timeWidth), x + 12 + 4 * hover, y + (ROW - 4) / 2, 12.5F, usable ? Theme.TEXT : Theme.FAINT);
		this.r.text(Renderer2D.SEMIBOLD, time, x + w - 12 - timeWidth, y + (ROW - 4) / 2, 11, Theme.MUTED);
		this.clippedZone(x, y, w, ROW - 4, top, bottom, button -> this.choose(reason));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.scrollTarget -= (float) scrollY * ROW;
		return true;
	}

	@Override
	protected boolean onKey(KeyPress press) {
		if (!this.isClosing() && press.isEnter() && this.focus != null && this.customReady()) {
			this.punishCustom();
			return true;
		}
		return super.onKey(press);
	}
}
