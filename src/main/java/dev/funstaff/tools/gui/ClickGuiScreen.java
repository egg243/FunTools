package dev.funstaff.tools.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.config.Category;
import dev.funstaff.tools.config.Module;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting.Reason;
import dev.funstaff.tools.config.Setting;
import dev.funstaff.tools.game.Desktop;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.game.KeyPress;
import dev.funstaff.tools.render.Canvas;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import dev.funstaff.tools.render.UiTexture;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Главное меню мода: вкладки слева, карточки модулей справа, настройки модуля открываются на месте карточек. */
public final class ClickGuiScreen extends UiScreen {
	private static final float W = 760;
	private static final float H = 480;
	private static final float SIDE = 170;
	private static final float TOP = 62;
	private static final float PAD = 18;
	private static final float CARD_HEIGHT = 56;
	private static final float CARD_GAP = 10;
	/** Сдвиг, с которым выезжает новая страница. */
	private static final float SLIDE = 14;
	private static final int[] SWATCHES = {0xF0705A, 0xF2994A, 0xF2C94C, 0x6FCF97, 0x56CCF2, 0x5B8DEF, 0x9B7BF7, 0xEB6FA8};
	/** Последняя вкладка запоминается до выхода из игры. */
	private static Category category = Category.ANTICHEAT;

	private @Nullable Module opened;
	private String search = "";
	private boolean favorites;
	private float scroll;
	private float scrollTarget;
	private float contentHeight;
	private float marker = Float.NaN;
	private float x;
	private float y;
	/** Клавиша, открывшая меню, ещё зажата: её автоповтор не должен меню закрыть. */
	private boolean menuKeyHeld;

	public ClickGuiScreen() {
		super("FunStaffTools");
		InputConstants.Key key = Modules.MENU_KEY.get();
		this.menuKeyHeld = key.getType() == Desktop.KEYBOARD && Modules.MENU_KEY.isBound() && Desktop.isKeyDown(key.getValue());
	}

	@Override
	protected float contentWidth() {
		return W;
	}

	@Override
	protected float contentHeight() {
		return H;
	}

	@Override
	protected void drawBackground(Canvas canvas) {
		if (Modules.BLUR.get() && !this.isClosing()) {
			this.blur(canvas);
		}
		canvas.fill(Theme.alpha(0x50000000, this.shown()));
	}

	@Override
	protected void draw() {
		this.x = Math.round((this.screenWidth - W) / 2);
		this.y = Math.round((this.screenHeight - H) / 2);
		this.r.shadow(this.x, this.y + 6, W, H, 16, 26, 0x80000000);
		this.r.rect(this.x, this.y, W, H, 14, Theme.panel());
		this.r.stroke(this.x, this.y, W, H, 14, 1, Theme.LINE);
		this.r.rect(this.x + SIDE, this.y, 1, H, 0, Theme.LINE);
		this.drawSidebar();
		this.drawTopbar();

		float top = this.y + TOP;
		float height = H - TOP - 12;
		float max = Math.max(0, this.contentHeight - height);
		this.scrollTarget = Math.clamp(this.scrollTarget, 0, max);
		this.scroll = Math.clamp(Theme.approach(this.scroll, this.scrollTarget, this.dt, 18), 0, max);
		this.r.pushClip(this.x + SIDE + 1, top, W - SIDE - 1, height);
		float start = top + 4 - this.scroll;
		float end = this.opened != null ? this.drawSettings(this.opened, start, top, top + height) : this.drawCards(start, top, top + height);
		this.r.popClip();
		this.contentHeight = end - start + 8;
		if (max > 0) {
			float bar = Math.max(30, height * height / this.contentHeight);
			this.r.rect(this.x + W - 7, top + (height - bar) * (this.scroll / max), 2.5F, bar, 1.25F, Theme.alpha(Theme.accent(), 0.8F));
		}
	}

	// ---- Боковая панель ----

	private void drawSidebar() {
		this.r.icon(Icon.LOGO, this.x + 34, this.y + 31, 26, Theme.accent());
		this.r.text(Renderer2D.SEMIBOLD, "FunStaff", this.x + 54, this.y + 31, 15, Theme.TEXT);
		this.r.rect(this.x + 16, this.y + TOP - 6, SIDE - 32, 1, 0, Theme.LINE);
		boolean plain = this.search.isEmpty() && !this.favorites;
		// Подсветка переезжает на выбранную вкладку
		float target = tabY(category);
		this.marker = Float.isNaN(this.marker) ? target : Theme.approach(this.marker, target, this.dt, 18);
		float lit = this.animate("marker", plain);
		this.r.rect(this.x + 12, this.y + this.marker, SIDE - 24, 30, 7, Theme.alpha(0x18FFFFFF, lit));
		this.r.rect(this.x + 12, this.y + this.marker + 15 - 8 * lit, 2.5F, 16 * lit, 1.25F, Theme.alpha(Theme.accent(), lit));
		float at = this.y + TOP + 12;
		String group = "";
		for (Category item : Category.values()) {
			if (!item.group.equals(group)) {
				at += group.isEmpty() ? 0 : 12;
				group = item.group;
				this.r.text(Renderer2D.SEMIBOLD, group.toUpperCase(Locale.ROOT), this.x + 22, at, 9.5F, Theme.FAINT);
				at += 12;
			}
			float rowY = at;
			boolean active = item == category && plain;
			float t = this.animate("tab." + item.name(), active);
			float hover = this.animate("tabhover." + item.name(), this.hovered(this.x + 12, rowY, SIDE - 24, 30));
			this.r.rect(this.x + 12, rowY, SIDE - 24, 30, 7, Theme.alpha(0x0CFFFFFF, hover * (1 - t)));
			float shift = 2 * Math.max(t, hover);
			this.r.icon(item.icon, this.x + 30 + shift, rowY + 15, 15 + Theme.pulse(t) * 4, Theme.mix(Theme.MUTED, Theme.accent(), t));
			this.r.text(Renderer2D.MEDIUM, item.title, this.x + 46 + shift, rowY + 15, 13, Theme.mix(Theme.MUTED, Theme.TEXT, Math.max(t, hover)));
			this.zone(this.x + 12, rowY, SIDE - 24, 30, button -> {
				boolean same = item == category && plain && this.opened == null;
				int direction = Integer.compare(item.ordinal(), category.ordinal());
				category = item;
				this.favorites = false;
				this.search = "";
				this.open(null);
				if (!same) {
					this.turnPage(0, direction < 0 ? -SLIDE : SLIDE);
				}
			});
			at += 32;
		}
		float bottom = this.y + H - 36;
		var player = this.minecraft.player;
		if (player != null) {
			this.r.head(UiTexture.skin(player.getSkin()), this.x + 18, bottom - 13, 26, 7);
			this.r.text(Renderer2D.SEMIBOLD, this.r.fit(Renderer2D.SEMIBOLD, Game.name(player.getGameProfile()), 12.5F, SIDE - 72), this.x + 54, bottom - 6, 12.5F, Theme.TEXT);
			this.r.text(Renderer2D.MEDIUM, "Модератор", this.x + 54, bottom + 8, 10, Theme.FAINT);
		}
	}

	/** Место вкладки относительно верха меню. */
	private static float tabY(Category target) {
		float at = TOP + 12;
		String group = "";
		for (Category item : Category.values()) {
			if (!item.group.equals(group)) {
				at += group.isEmpty() ? 12 : 24;
				group = item.group;
			}
			if (item == target) {
				break;
			}
			at += 32;
		}
		return at;
	}

	// ---- Верхняя строка ----

	private void drawTopbar() {
		float middle = this.y + 31;
		float left = this.x + SIDE + PAD;
		if (this.opened != null) {
			this.iconButton(Icon.BACK, left + 7, middle, 14, Theme.TEXT, 0, Float.MAX_VALUE, button -> this.back());
			left += 24;
		}
		this.pushRow(0);
		Icon icon = !this.search.isEmpty() ? Icon.SEARCH : this.favorites ? Icon.STAR : category.icon;
		String title = !this.search.isEmpty() ? "Поиск" : this.favorites ? "Избранное" : category.title;
		this.r.icon(icon, left + 7, middle, 15, this.opened == null ? Theme.accent() : Theme.MUTED);
		left += 21;
		left += this.r.text(Renderer2D.MEDIUM, title, left, middle, 13, this.opened == null ? Theme.TEXT : Theme.MUTED);
		if (this.opened != null) {
			left += 8 + this.r.text(Renderer2D.MEDIUM, "/", left + 8, middle, 13, Theme.FAINT) + 8;
			this.r.text(Renderer2D.MEDIUM, this.opened.name, left, middle, 13, Theme.TEXT);
		}
		this.r.pop();
		float fieldX = this.x + W - PAD - 200;
		this.iconButton(Icon.STAR, fieldX - 24, middle, 15, this.favorites ? Theme.accent() : Theme.MUTED, 0, Float.MAX_VALUE, button -> {
			this.favorites = !this.favorites;
			this.search = "";
			this.open(null);
			this.turnPage(0, SLIDE);
		});
		this.field("search", this.search, "Поиск...", 40, fieldX, middle - 13, 200, 0, Float.MAX_VALUE, this::setSearch);
		if (this.focus == null || !this.focus.key.equals("search")) {
			this.r.text(Renderer2D.MEDIUM, "CTRL + F", this.x + W - PAD - 58, middle, 9.5F, Theme.FAINT);
		}
		this.r.rect(this.x + SIDE, this.y + TOP - 6, W - SIDE, 1, 0, Theme.LINE);
	}

	private void setSearch(String value) {
		// Не на каждую букву, иначе список мигал бы при наборе
		if (this.search.isEmpty() != value.isEmpty() || this.opened != null) {
			this.turnPage(0, SLIDE);
		}
		this.search = value;
		this.opened = null;
		this.scrollTarget = 0;
	}

	private void open(@Nullable Module module) {
		this.opened = module;
		this.scroll = 0;
		this.scrollTarget = 0;
	}

	private void back() {
		this.open(null);
		this.turnPage(-SLIDE, 0);
	}

	// ---- Карточки ----

	private List<Module> visible() {
		String query = this.search.strip().toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<>();
		for (Module module : Modules.ALL) {
			boolean fits = !query.isEmpty()
				? (module.name + " " + module.description).toLowerCase(Locale.ROOT).contains(query)
				: this.favorites ? module.isFavorite() : module.category == category;
			if (fits) {
				out.add(module);
			}
		}
		return out;
	}

	private float drawCards(float start, float top, float bottom) {
		List<Module> modules = this.visible();
		float left = this.x + SIDE + PAD;
		float width = (W - SIDE - PAD * 2 - CARD_GAP) / 2;
		if (modules.isEmpty()) {
			String text = this.favorites ? "Отметь модули звёздочкой, и они появятся здесь" : "Ничего не найдено";
			this.pushRow(0);
			this.r.text(Renderer2D.MEDIUM, text, left + 2, start + 14, 13, Theme.MUTED);
			this.r.pop();
			return start + 30;
		}
		for (int i = 0; i < modules.size(); i++) {
			this.pushRow(i);
			this.drawCard(modules.get(i), left + i % 2 * (width + CARD_GAP), start + i / 2 * (CARD_HEIGHT + CARD_GAP), width, top, bottom);
			this.r.pop();
		}
		return start + (modules.size() + 1) / 2 * (CARD_HEIGHT + CARD_GAP);
	}

	private void drawCard(Module module, float cx, float cy, float w, float top, float bottom) {
		if (cy > bottom || cy + CARD_HEIGHT < top) {
			return;
		}
		float hover = this.animate("cardhover." + module.id, this.hovered(cx, cy, w, CARD_HEIGHT));
		float on = this.animate("card." + module.id, module.isEnabled());
		// Под курсором карточка приподнимается
		this.r.push(1, 0, -1.5F * hover);
		this.r.rect(cx, cy, w, CARD_HEIGHT, 9, Theme.mix(Theme.CARD, Theme.HOVER, hover));
		this.r.stroke(cx, cy, w, CARD_HEIGHT, 9, 1, Theme.mix(Theme.LINE, Theme.alpha(Theme.accent(), 0.45F), hover));
		this.clippedZone(cx, cy, w, CARD_HEIGHT, top, bottom, button -> {
			this.open(module);
			this.turnPage(SLIDE, 0);
		});
		this.r.icon(module.icon, cx + 20, cy + 19, 15 + 2 * hover + 4 * Theme.pulse(on), Theme.mix(Theme.MUTED, Theme.accent(), on));
		this.r.text(Renderer2D.SEMIBOLD, module.name, cx + 35, cy + 19, 13, Theme.TEXT);
		this.r.text(Renderer2D.MEDIUM, this.r.fit(Renderer2D.MEDIUM, module.description, 11, w - 26), cx + 13, cy + 40, 11, Theme.MUTED);
		float right = cx + w - 12;
		if (module.toggleable) {
			right -= 28;
			this.toggle(module.id, right, cy + 11, module.isEnabled());
			this.clippedZone(right - 4, cy + 6, 36, 26, top, bottom, button -> module.setEnabled(!module.isEnabled()));
			right -= 8;
		}
		float star = this.animate("star." + module.id, module.isFavorite());
		this.iconButton(Icon.STAR, right - 7, cy + 19, 13 + 6 * Theme.pulse(star), Theme.mix(Theme.FAINT, Theme.accent(), star), top, bottom, button -> module.setFavorite(!module.isFavorite()));
		this.r.pop();
	}

	// ---- Настройки модуля ----

	private float drawSettings(Module module, float at, float top, float bottom) {
		float left = this.x + SIDE + PAD;
		float width = W - SIDE - PAD * 2;
		int row = 0;
		this.pushRow(row++);
		this.r.text(Renderer2D.MEDIUM, this.r.fit(Renderer2D.MEDIUM, module.description, 12, width - 50), left + 2, at + 12, 12, Theme.MUTED);
		if (module.toggleable) {
			this.toggle(module.id, left + width - 30, at + 4, module.isEnabled());
			this.clippedZone(left + width - 34, at, 36, 24, top, bottom, button -> module.setEnabled(!module.isEnabled()));
		}
		this.r.pop();
		at += 32;
		for (Setting setting : module.settings) {
			this.pushRow(row++);
			at += this.drawSetting(module, setting, left, at, width, top, bottom) + 8;
			this.r.pop();
		}
		return at;
	}

	private float drawSetting(Module module, Setting setting, float left, float at, float width, float top, float bottom) {
		boolean tall = setting instanceof Setting.Reasons || setting instanceof Setting.Text;
		float height = switch (setting) {
			case Setting.Reasons reasons -> 36 + reasons.get().size() * 32 + (reasons.get().size() < Setting.Reasons.LIMIT ? 36 : 4);
			case Setting.Text ignored -> 66;
			default -> 42;
		};
		if (at > bottom || at + height < top) {
			return height;
		}
		this.r.rect(left, at, width, height, 9, Theme.CARD);
		this.r.stroke(left, at, width, height, 9, 1, Theme.LINE);
		this.r.text(Renderer2D.MEDIUM, setting.name, left + 14, at + (tall ? 18 : 21), 12.5F, Theme.TEXT);
		float right = left + width - 14;
		String key = module.id + "." + setting.id;
		switch (setting) {
			case Setting.Bool bool -> {
				this.toggle(key, right - 28, at + 13, bool.get());
				this.clippedZone(left, at, width, height, top, bottom, button -> bool.set(!bool.get()));
			}
			case Setting.Num num -> this.drawSlider(key, num, right, at + 21, top, bottom);
			case Setting.Text text -> {
				this.drawPlaceholders(text, right, at + 18);
				this.field(key, text.get(), "Пусто", text.maxLength, left + 12, at + 31, width - 24, top, bottom, text::set);
			}
			case Setting.Key bind -> {
				String label = this.capture == bind ? (bind.mouseOnly ? "Нажми кнопку мыши" : "Нажми клавишу") : bind.display();
				float w = Math.max(60, this.r.width(Renderer2D.SEMIBOLD, label, 12) + 22);
				this.button(label, right - w, at + 9, w, 24, this.capture == bind);
				this.clippedZone(right - w, at + 9, w, 24, top, bottom, button -> this.capture = bind);
			}
			case Setting.Color color -> this.drawColor(key, color, right, at, top, bottom);
			case Setting.Reasons reasons -> this.drawReasons(key, reasons, left, at + 34, width, top, bottom);
			case Setting.Action action -> {
				float w = this.r.width(Renderer2D.SEMIBOLD, action.button, 12) + 26;
				this.button(action.button, right - w, at + 9, w, 24, false);
				this.clippedZone(right - w, at + 9, w, 24, top, bottom, button -> action.run.run());
			}
		}
		return height;
	}

	/** Подсказка с доступными подстановками справа от названия. */
	private void drawPlaceholders(Setting.Text text, float right, float middle) {
		String hint = "";
		if (text == Modules.BAN_COMMAND || text == Modules.BAN_IP_COMMAND || text == Modules.MUTE_COMMAND || text == Modules.MUTE_IP_COMMAND) {
			hint = "{player} {time} {reason}";
		} else if (text == Modules.TP_COMMAND) {
			hint = "{player}";
		} else if (text == Modules.REPORT_TEMPLATE) {
			hint = "{player} {reason} {date} {time} {type}";
		}
		this.r.text(Renderer2D.MEDIUM, hint, right - this.r.width(Renderer2D.MEDIUM, hint, 10.5F), middle, 10.5F, Theme.FAINT);
	}

	private void drawSlider(String key, Setting.Num num, float right, float middle, float top, float bottom) {
		float w = 180;
		float sx = right - w;
		String value = num.display();
		this.r.text(Renderer2D.SEMIBOLD, value, sx - 14 - this.r.width(Renderer2D.SEMIBOLD, value, 12), middle, 12, Theme.MUTED);
		float t = this.glide(key, (float) ((num.getFloat() - num.min) / (num.max - num.min)), 32);
		float knob = 12 + 3 * this.animate("knob." + key, this.hovered(sx - 8, middle - 12, w + 16, 24));
		this.r.rect(sx, middle - 2, w, 4, 2, Theme.TRACK);
		this.r.rect(sx, middle - 2, w * t, 4, 2, Theme.accent());
		this.r.rect(sx + w * t - knob / 2, middle - knob / 2, knob, knob, knob / 2, 0xFFFFFFFF);
		this.clippedZone(sx - 8, middle - 12, w + 16, 24, top, bottom, button -> this.startDrag(() -> num.set(num.min + Math.clamp((this.mouseX - sx) / w, 0, 1) * (num.max - num.min))));
	}

	private void drawColor(String key, Setting.Color color, float right, float at, float top, float bottom) {
		this.field(key, String.format("%06X", color.get()), "F0705A", 6, right - 76, at + 8, 76, top, bottom, value -> {
			if (value.matches("[0-9a-fA-F]{6}")) {
				color.set(Integer.parseInt(value, 16));
			}
		});
		float sx = right - 76 - 14 - SWATCHES.length * 24;
		for (int swatch : SWATCHES) {
			this.r.rect(sx + 3, at + 12, 18, 18, 9, 0xFF000000 | swatch);
			float ring = this.animate(key + swatch, color.get() == swatch);
			this.r.push(ring, 0.7F + 0.3F * ring, sx + 12, at + 21, 0, 0);
			this.r.stroke(sx, at + 9, 24, 24, 12, 1.5F, Theme.TEXT);
			this.r.pop();
			this.clippedZone(sx, at + 9, 24, 24, top, bottom, button -> {
				this.focus = null;
				color.set(swatch);
			});
			sx += 24;
		}
	}

	private void drawReasons(String key, Setting.Reasons reasons, float left, float at, float width, float top, float bottom) {
		List<Reason> rows = reasons.get();
		for (int i = 0; i < rows.size(); i++) {
			int index = i;
			Reason reason = rows.get(i);
			this.field(key + ".text." + i, reason.text(), "Причина", 100, left + 12, at, width - 206, top, bottom, value -> reasons.set(index, new Reason(value, reasons.get().get(index).time(), reasons.get().get(index).ip())));
			this.ipButton(key + ".ip." + i, reason, left + width - 188, at, top, bottom, button -> reasons.set(index, new Reason(reason.text(), reason.time(), !reason.ip())));
			this.field(key + ".time." + i, reason.time(), "Срок", 20, left + width - 150, at, 100, top, bottom, value -> reasons.set(index, new Reason(reasons.get().get(index).text(), value, reasons.get().get(index).ip())));
			this.iconButton(Icon.TRASH, left + width - 27, at + 13, 14, Theme.MUTED, top, bottom, button -> reasons.remove(index));
			at += 32;
		}
		if (rows.size() < Setting.Reasons.LIMIT) {
			this.button("Добавить", left + 12, at + 2, 90, 24, false);
			this.clippedZone(left + 12, at + 2, 90, 24, top, bottom, button -> reasons.add(new Reason("", "")));
		}
	}

	/** Включённая кнопка отправляет команду по IP. */
	private void ipButton(String key, Reason reason, float x, float y, float top, float bottom, Click click) {
		float t = this.animate(key, reason.ip());
		float hover = this.animate("hover." + key, this.hovered(x, y, 32, 26));
		this.r.rect(x, y, 32, 26, 6, Theme.mix(Theme.mix(Theme.TRACK, 0x28FFFFFF, hover), Theme.accent(), t));
		this.r.text(Renderer2D.SEMIBOLD, "IP", x + (32 - this.r.width(Renderer2D.SEMIBOLD, "IP", 11)) / 2, y + 13, 11, Theme.mix(Theme.MUTED, 0xFFFFFFFF, t));
		this.clippedZone(x, y, 32, 26, top, bottom, click);
	}

	// ---- Ввод ----

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.scrollTarget -= (float) scrollY * 44;
		return true;
	}

	@Override
	protected boolean onKey(KeyPress press) {
		if (this.isClosing()) {
			return super.onKey(press);
		}
		boolean editing = this.capture != null || this.focus != null;
		if (this.capture == null && press.control() && press.code() == InputConstants.KEY_F) {
			this.focus = new TextInput("search", this.search, 40, this::setSearch);
			return true;
		}
		if (!editing && press.isEscape() && this.opened != null) {
			this.back();
			return true;
		}
		if (!editing && Modules.MENU_KEY.matches(press.key())) {
			if (!this.menuKeyHeld) {
				this.onClose();
			}
			return true;
		}
		return super.onKey(press);
	}

	@Override
	protected void onKeyUp(KeyPress press) {
		if (Modules.MENU_KEY.matches(press.key())) {
			this.menuKeyHeld = false;
		}
	}
}
