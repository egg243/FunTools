package dev.funstaff.tools.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/**
 * Основа экранов мода. Экран рисуется целиком каждый кадр и заодно собирает зоны нажатия,
 * поэтому нарисованное и кликабельное не могут разойтись.
 */
abstract class UiScreen extends Screen {
	protected final Renderer2D r = Renderer2D.INSTANCE;
	private final List<Zone> zones = new ArrayList<>();
	private final Map<String, Float> animations = new HashMap<>();
	protected float mouseX;
	protected float mouseY;
	/** Размер экрана в единицах интерфейса. */
	protected float screenWidth;
	protected float screenHeight;
	protected float dt;
	private float unit = 1;
	private long lastFrame = Util.getNanos();
	private static final float OPEN_TIME = 0.24F;
	private static final float CLOSE_TIME = 0.12F;
	private static final float PAGE_TIME = 0.26F;
	private static final float PAGE_STEP = 0.03F;
	private static final int PAGE_STEPS = 10;
	private float opened;
	private boolean closing;
	private float pageTime;
	private float pageX;
	private float pageY = 12;
	protected @Nullable TextInput focus;
	protected Setting.@Nullable Key capture;
	private @Nullable Runnable drag;

	protected interface Click {
		void run(int button);
	}

	private record Zone(float x, float y, float w, float h, Click click) {
	}

	protected UiScreen(String title) {
		super(Component.literal(title));
	}

	/** Рисует содержимое в единицах интерфейса. */
	protected abstract void draw();

	/** Размер содержимого, чтобы оно всегда помещалось в окно. */
	protected abstract float contentWidth();

	protected abstract float contentHeight();

	protected float computeUnit() {
		var window = this.minecraft.getWindow();
		float wanted = Modules.MENU_SCALE.getFloat() * window.getHeight() / 1080F;
		float fits = Math.min((window.getWidth() - 24) / this.contentWidth(), (window.getHeight() - 24) / this.contentHeight());
		return Math.max(Math.min(wanted, fits), 0.1F) / window.getGuiScale();
	}

	@Override
	public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseXGui, int mouseYGui, float partial) {
		var window = this.minecraft.getWindow();
		long now = Util.getNanos();
		this.dt = Math.min((now - this.lastFrame) / 1e9F, 0.1F);
		this.lastFrame = now;
		this.unit = this.computeUnit();
		this.mouseX = (float) this.minecraft.mouseHandler.getScaledXPos(window) / this.unit;
		this.mouseY = (float) this.minecraft.mouseHandler.getScaledYPos(window) / this.unit;
		this.screenWidth = this.width / this.unit;
		this.screenHeight = this.height / this.unit;
		this.opened = Theme.progress(this.opened, this.dt, this.closing ? -CLOSE_TIME : OPEN_TIME);
		this.pageTime += this.dt;
		if (this.closing && this.opened == 0) {
			// Экран нельзя сменить посреди сборки кадра
			this.minecraft.schedule(this::finishClosing);
		}
		if (this.drag != null) {
			this.drag.run();
		}
		this.zones.clear();
		this.r.begin(graphics, this.unit);
		float t = this.shown();
		this.r.push(t, 1 - this.entrance() * (1 - t), this.screenWidth / 2, this.screenHeight / 2, 0, this.entrance() * 160 * (1 - t));
		this.draw();
		this.r.pop();
		this.r.end();
	}

	/** Насколько экран открыт, от 0 до 1. */
	protected final float shown() {
		return Theme.ease(this.opened);
	}

	/** На какую долю окно меньше в начале открытия. */
	protected float entrance() {
		return 0.07F;
	}

	protected final boolean isClosing() {
		return this.closing;
	}

	/** Окно сначала уменьшается и гаснет. Повторное закрытие срабатывает сразу. */
	@Override
	public void onClose() {
		if (this.closing || !Modules.ANIMATIONS.get()) {
			this.closing = true;
			this.finishClosing();
			return;
		}
		this.closing = true;
		this.focus = null;
		this.capture = null;
		this.drag = null;
	}

	private void finishClosing() {
		if (this.minecraft.gui.screen() == this) {
			super.onClose();
		}
	}

	/** Содержимое заново выезжает со сдвигом dx, dy. */
	protected final void turnPage(float dx, float dy) {
		this.pageTime = 0;
		this.pageX = dx;
		this.pageY = dy;
	}

	/** Начинает появление строки: каждая следующая чуть позже. Закрывается через r.pop. */
	protected final void pushRow(int index) {
		float t = Modules.ANIMATIONS.get() ? Theme.ease((this.pageTime - Math.min(index, PAGE_STEPS) * PAGE_STEP) / PAGE_TIME) : 1;
		this.r.push(t, this.pageX * (1 - t), this.pageY * (1 - t));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---- Зоны и анимации ----

	protected final void zone(float x, float y, float w, float h, Click click) {
		this.zones.add(new Zone(x, y, w, h, click));
	}

	protected final boolean hovered(float x, float y, float w, float h) {
		return this.drag == null && this.inside(x, y, w, h) && !this.r.isClipped(this.mouseX, this.mouseY);
	}

	private boolean inside(float x, float y, float w, float h) {
		return this.mouseX >= x && this.mouseY >= y && this.mouseX < x + w && this.mouseY < y + h;
	}

	/** Зона внутри прокрутки: невидимая часть не нажимается. */
	protected final void clippedZone(float x, float y, float w, float h, float top, float bottom, Click click) {
		float y0 = Math.max(y, top);
		float y1 = Math.min(y + h, bottom);
		if (y1 > y0) {
			this.zone(x, y0, w, y1 - y0, click);
		}
	}

	protected final float animate(String key, boolean on) {
		float value = Theme.approach(this.animations.getOrDefault(key, on ? 1F : 0F), on ? 1 : 0, this.dt, 16);
		this.animations.put(key, value);
		return value;
	}

	/** Плавно ведёт число к target. */
	protected final float glide(String key, float target, float speed) {
		float value = Theme.approach(this.animations.getOrDefault(key, target), target, this.dt, speed);
		this.animations.put(key, value);
		return value;
	}

	protected final void startDrag(Runnable drag) {
		this.drag = drag;
		drag.run();
	}

	// ---- Общие элементы ----

	protected final void toggle(String key, float x, float y, boolean on) {
		float t = this.animate("toggle." + key, on);
		this.r.rect(x, y, 28, 16, 8, Theme.mix(Theme.TRACK, Theme.accent(), t));
		// В движении ручка вытягивается
		float stretch = 5 * Theme.pulse(t);
		this.r.rect(x + 3 + 12 * t - stretch * t, y + 3, 10 + stretch, 10, 5, Theme.mix(Theme.KNOB_OFF, 0xFFFFFFFF, t));
	}

	protected final void button(String text, float x, float y, float w, float h, boolean primary) {
		float hover = this.animate("button." + text, this.hovered(x, y, w, h));
		float main = this.animate("primary." + text, primary);
		this.r.rect(x, y, w, h, 6, Theme.mix(Theme.mix(0x14FFFFFF, 0x28FFFFFF, hover), Theme.alpha(Theme.accent(), 0.85F + 0.15F * hover), main));
		this.r.text(Renderer2D.SEMIBOLD, text, x + (w - this.r.width(Renderer2D.SEMIBOLD, text, 12)) / 2, y + h / 2, 12, primary ? 0xFFFFFFFF : Theme.TEXT);
	}

	protected final void iconButton(Icon icon, float cx, float cy, float size, int color, float top, float bottom, Click click) {
		float half = size / 2 + 5;
		if (this.hovered(cx - half, cy - half, half * 2, half * 2)) {
			this.r.rect(cx - half, cy - half, half * 2, half * 2, 6, Theme.HOVER);
		}
		this.r.icon(icon, cx, cy, size, color);
		this.clippedZone(cx - half, cy - half, half * 2, half * 2, top, bottom, click);
	}

	/** Поле ввода. Пока фокуса нет, показывает value, при фокусе рисует редактор. */
	protected final void field(String key, String value, String hint, int maxLength, float x, float y, float w, float top, float bottom, Consumer<String> onChange) {
		boolean active = this.focus != null && this.focus.key.equals(key);
		this.r.rect(x, y, w, 26, 6, Theme.TRACK);
		float focused = this.animate("focus." + key, active);
		float hover = this.animate("hover." + key, this.hovered(x, y, w, 26));
		this.r.stroke(x, y, w, 26, 6, 1, Theme.mix(Theme.mix(Theme.LINE, 0x2CFFFFFF, hover), Theme.alpha(Theme.accent(), 0.7F), focused));
		if (active) {
			this.focus.draw(this.r, x + 9, y + 13, w - 18);
		} else {
			boolean empty = value.isEmpty();
			this.r.text(Renderer2D.MEDIUM, this.r.fit(Renderer2D.MEDIUM, empty ? hint : value, 12, w - 18), x + 9, y + 13, 12, empty ? Theme.FAINT : Theme.TEXT);
		}
		this.clippedZone(x, y, w, 26, top, bottom, button -> {
			TextInput input = active ? this.focus : new TextInput(key, value, maxLength, onChange);
			this.focus = input;
			input.click(this.r, this.mouseX, x + 9);
		});
	}

	// ---- Ввод ----

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.closing) {
			return true;
		}
		this.mouseX = (float) event.x() / this.unit;
		this.mouseY = (float) event.y() / this.unit;
		if (this.capture != null) {
			this.capture.set(InputConstants.Type.MOUSE.getOrCreate(event.button()));
			this.capture = null;
			return true;
		}
		TextInput before = this.focus;
		for (int i = this.zones.size() - 1; i >= 0; i--) {
			Zone zone = this.zones.get(i);
			if (this.inside(zone.x, zone.y, zone.w, zone.h)) {
				this.focus = null;
				zone.click.run(event.button());
				return true;
			}
		}
		this.focus = null;
		return before != null;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.drag = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.closing) {
			if (event.isEscape()) {
				this.onClose();
			}
			return true;
		}
		if (this.capture != null) {
			if (event.isEscape()) {
				this.capture.set(InputConstants.UNKNOWN);
			} else if (this.capture.mouseOnly) {
				return true;
			} else {
				this.capture.set(InputConstants.getKey(event));
			}
			this.capture = null;
			return true;
		}
		if (this.focus != null) {
			if (event.isEscape() || event.isConfirmation()) {
				this.focus = null;
			} else {
				this.focus.keyPressed(event);
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.focus != null) {
			this.focus.insert(event.codepointAsString());
			return true;
		}
		return super.charTyped(event);
	}
}
