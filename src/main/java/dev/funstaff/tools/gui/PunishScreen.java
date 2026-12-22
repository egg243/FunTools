package dev.funstaff.tools.gui;

import dev.funstaff.tools.chat.ColoredLine;
import dev.funstaff.tools.chat.DupeIp;
import dev.funstaff.tools.config.Modules;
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
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import org.jspecify.annotations.Nullable;

/** Выбор причины и проверка DupeIP. Наказание уходит только по клику на причину или на «Выдать». */
public final class PunishScreen extends UiScreen {
	private static final float W = 340;
	private static final float ROW = 34;
	private static final int VISIBLE = 7;
	private static final float HEAD = 104;
	private static final float FOOT = 52;
	private static final float LINE = 19;
	private static final float LINE_SIZE = 12;
	private final String player;
	private PunishType type;
	private String customReason = "";
	private String customTime = "";
	/** Своя причина взята из списка, и без срока её выдавать нельзя. */
	private boolean timeRequired;
	private boolean customIp;
	private float scroll;
	private float scrollTarget;
	private boolean dupeOpen;
	/** Проверка этого игрока. Появляется при первом открытии вкладки. */
	private @Nullable DupeIp dupe;
	private final List<ColoredLine> dupeRows = new ArrayList<>();
	private int dupeLines;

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
		if (this.dupeOpen) {
			this.wrapDupe();
		}
		float listHeight = this.glide("height", this.dupeOpen ? dupeHeight(this.dupeRows.size()) : Math.clamp(reasons.size(), 1, VISIBLE) * ROW, 20);
		float h = HEAD + listHeight + FOOT;
		float x = Math.round((this.screenWidth - W) / 2);
		float y = (this.screenHeight - h) / 2;
		this.r.shadow(x, y + 5, W, h, 14, 22, 0x80000000);
		this.r.rect(x, y, W, h, 12, Theme.panel());
		this.r.stroke(x, y, W, h, 12, 1, Theme.LINE);

		this.r.head(this.skin(), x + 16, y + 14, 34, 8);
		this.r.text(Renderer2D.SEMIBOLD, this.r.fit(Renderer2D.SEMIBOLD, this.player, 15, W - 110), x + 60, y + 25, 15, Theme.TEXT);
		this.r.text(Renderer2D.MEDIUM, this.subtitle(), x + 60, y + 42, 11, Theme.MUTED);
		this.iconButton(Icon.CLOSE, x + W - 24, y + 25, 14, Theme.MUTED, 0, Float.MAX_VALUE, button -> this.onClose());

		this.drawTabs(x, y + 62);
		if (this.dupeOpen) {
			this.drawDupe(x, y + HEAD, listHeight);
		} else {
			this.drawReasons(reasons, x, y + HEAD, listHeight);
		}
	}

	private String subtitle() {
		if (this.dupeOpen) {
			return "Аккаунты с того же IP";
		}
		return this.timeRequired && this.customTime.isEmpty() ? "Впиши срок: 3d, 12h или навсегда" : "Выбери причину";
	}

	private void drawTabs(float x, float y) {
		PunishType[] types = PunishType.values();
		int count = types.length + (Modules.DUPEIP.isEnabled() ? 1 : 0);
		float w = (W - 32 - 8 * (count - 1)) / count;
		for (int i = 0; i < count; i++) {
			this.r.rect(x + 16 + i * (w + 8), y, w, 30, 7, 0x12FFFFFF);
		}
		this.r.rect(x + 16 + this.glide("tab", this.tab(), 18) * (w + 8), y, w, 30, 7, Theme.accent());
		for (PunishType option : types) {
			this.drawTab(option.ordinal(), option.title, option.icon, x + 16 + option.ordinal() * (w + 8), y, w, () -> {
				this.type = option;
				this.dupeOpen = false;
			});
		}
		if (count > types.length) {
			this.drawTab(types.length, "DupeIP", Icon.SEARCH, x + 16 + types.length * (w + 8), y, w, () -> {
				this.dupeOpen = true;
				if (this.dupe == null) {
					this.checkDupe();
				}
			});
		}
	}

	/** Номер открытой вкладки. DupeIP стоит после всех наказаний. */
	private int tab() {
		return this.dupeOpen ? PunishType.values().length : this.type.ordinal();
	}

	private void drawTab(int index, String title, Icon icon, float x, float y, float w, Runnable open) {
		float t = this.animate("type." + index, index == this.tab());
		float hover = this.animate("typehover." + index, this.hovered(x, y, w, 30));
		this.r.rect(x, y, w, 30, 7, Theme.alpha(0x14FFFFFF, hover));
		float content = 20 + this.r.width(Renderer2D.SEMIBOLD, title, 12.5F);
		int color = Theme.mix(Theme.MUTED, 0xFFFFFFFF, t);
		this.r.icon(icon, x + (w - content) / 2 + 7, y + 15, 14, color);
		this.r.text(Renderer2D.SEMIBOLD, title, x + (w - content) / 2 + 20, y + 15, 12.5F, color);
		this.zone(x, y, w, 30, button -> {
			if (index != this.tab()) {
				this.turnPage(index > this.tab() ? 14 : -14, 0);
				if (this.timeRequired) {
					this.setCustomReason("");
				}
				open.run();
			}
			this.scroll = 0;
			this.scrollTarget = 0;
		});
	}

	/** Двигает прокрутку, не выпуская её за конец содержимого. */
	private void updateScroll(float max) {
		this.scrollTarget = Math.clamp(this.scrollTarget, 0, max);
		this.scroll = Math.clamp(Theme.approach(this.scroll, this.scrollTarget, this.dt, 18), 0, max);
	}

	private void checkDupe() {
		this.dupe = DupeIp.start(this.player);
		this.dupeRows.clear();
		this.dupeLines = 0;
		this.scroll = 0;
		this.scrollTarget = 0;
	}

	/** Переносит по словам строки ответа, пришедшие с прошлого кадра. */
	private void wrapDupe() {
		List<ColoredLine> lines = this.dupe.lines();
		for (; this.dupeLines < lines.size(); this.dupeLines++) {
			ColoredLine line = lines.get(this.dupeLines);
			while (!line.text().isEmpty()) {
				String text = line.text();
				int end = 1;
				while (end < text.length() && this.r.width(Renderer2D.MEDIUM, text.substring(0, end + 1), LINE_SIZE) <= W - 56) {
					end++;
				}
				int space = end < text.length() ? text.lastIndexOf(' ', end) : -1;
				end = space > 0 ? space : end;
				this.dupeRows.add(line.part(0, end));
				line = line.part(end, text.length());
			}
		}
	}

	/** Рисует строку в цветах сервера. */
	private void drawColored(ColoredLine line, float x, float y) {
		int[] colors = line.colors();
		int from = 0;
		for (int i = 1; i <= colors.length; i++) {
			if (i == colors.length || colors[i] != colors[from]) {
				x += this.r.text(Renderer2D.MEDIUM, line.text().substring(from, i), x, y, LINE_SIZE, colors[from] == 0 ? Theme.TEXT : colors[from]);
				from = i;
			}
		}
	}

	private void drawDupe(float x, float top, float height) {
		boolean done = this.dupe.isDone();
		this.r.rect(x + 16, top, W - 32, height, 7, Theme.CARD);
		if (this.dupeRows.isEmpty()) {
			String text = this.dupe.isEmptyCommand() ? "Команда в настройках DupeIP пустая" : done ? "Ответа DupeIP нет, посмотри чат" : "Жду ответ сервера…";
			this.r.text(Renderer2D.MEDIUM, text, x + 28, top + 8 + LINE / 2, LINE_SIZE, Theme.MUTED);
		}
		this.updateScroll(Math.max(0, this.dupeRows.size() * LINE + 16 - dupeHeight(this.dupeRows.size())));
		this.r.pushClip(x + 16, top, W - 32, height);
		for (int i = 0; i < this.dupeRows.size(); i++) {
			float ry = top + 8 + i * LINE - this.scroll;
			if (ry + LINE > top && ry < top + height) {
				this.pushRow(i);
				this.drawColored(this.dupeRows.get(i), x + 28, ry + LINE / 2);
				this.r.pop();
			}
		}
		this.r.popClip();

		float fy = top + height + 12;
		this.button("Проверить снова", x + 16, fy, W - 32, 26, done);
		if (done) {
			this.zone(x + 16, fy, W - 32, 26, button -> this.checkDupe());
		}
	}

	private static float dupeHeight(int rows) {
		return Math.clamp(rows * LINE + 16, 3 * ROW, VISIBLE * ROW);
	}

	private void drawReasons(List<Reason> reasons, float x, float top, float listHeight) {
		float bottom = top + listHeight;
		float max = Math.max(0, reasons.size() * ROW - Math.clamp(reasons.size(), 1, VISIBLE) * ROW);
		this.updateScroll(max);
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
