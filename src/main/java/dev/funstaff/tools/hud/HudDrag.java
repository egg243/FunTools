package dev.funstaff.tools.hud;

import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.jspecify.annotations.Nullable;

/** Перетаскивание элементов HUD мышью при открытом чате. */
public final class HudDrag {
	/** Меньший сдвиг считается кликом, а не перетаскиванием. */
	private static final float THRESHOLD = 3;
	private static @Nullable HudElement dragged;
	private static float pressX;
	private static float pressY;
	private static float grabX;
	private static float grabY;
	private static boolean moved;
	/** Рисуется вместе с чатом: его тащат или только что отпустили. */
	private static @Nullable HudElement lifted;
	/** Сколько раз слой HUD нарисовал отпущенный элемент. */
	private static int landed;
	private static @Nullable HudElement outlined;
	private static float outline;

	private HudDrag() {
	}

	/** Нажата левая кнопка, x и y в координатах GUI. true: под курсором элемент HUD. */
	public static boolean press(Minecraft minecraft, double x, double y) {
		dragged = null;
		if (Game.isHudHidden(minecraft)) {
			return false;
		}
		Renderer2D r = Renderer2D.INSTANCE;
		float unit = HudManager.unit();
		float width = minecraft.getWindow().getGuiScaledWidth() / unit;
		float height = minecraft.getWindow().getGuiScaledHeight() / unit;
		pressX = (float) x / unit;
		pressY = (float) y / unit;
		// Уведомлений может быть несколько, взяться можно за любое
		dragged = Notifications.hit(x, y) ? Notifications.ELEMENT : at(r, pressX, pressY, width, height);
		if (dragged == null) {
			return false;
		}
		grabX = pressX - HudManager.left(dragged, r, width, false);
		grabY = pressY - HudManager.top(dragged, r, height, false);
		moved = false;
		return true;
	}

	/** Кнопка отпущена. Если элемент не сдвинули, это был клик. */
	public static void release(double x, double y) {
		if (dragged == Notifications.ELEMENT && !moved) {
			Notifications.click(x, y);
		}
		dragged = null;
	}

	static @Nullable HudElement lifted() {
		return lifted;
	}

	/** Элемент сейчас едет за мышью, слой HUD его пропускает. */
	static boolean isMoving(HudElement element) {
		return element == dragged && element == lifted;
	}

	/** Вызывается на каждый кадр слоя HUD. */
	static void onHudFrame(Minecraft minecraft) {
		if (!(Game.screen(minecraft) instanceof ChatScreen)) {
			dragged = null;
			lifted = null;
			outlined = null;
			outline = 0;
		} else if (lifted != null && lifted != dragged && ++landed > 2) {
			// Слой мог показать отпущенный элемент не сразу, до этого его рисует чат
			lifted = null;
		}
	}

	static void update(Minecraft minecraft, Renderer2D r, float screenWidth, float screenHeight) {
		if (dragged == null) {
			return;
		}
		// Элемент пропал
		if (!shown(dragged)) {
			dragged = null;
			return;
		}
		float x = mouseX(minecraft);
		float y = mouseY(minecraft);
		moved |= Math.abs(x - pressX) > THRESHOLD || Math.abs(y - pressY) > THRESHOLD;
		if (moved) {
			lifted = dragged;
			landed = 0;
			HudManager.move(dragged, r, x - grabX, y - grabY, screenWidth, screenHeight, false);
		}
	}

	/** Рамка вокруг элемента, который можно взять. */
	static void outline(Minecraft minecraft, Renderer2D r, float dt, float screenWidth, float screenHeight) {
		HudElement target = dragged;
		if (target == null) {
			target = at(r, mouseX(minecraft), mouseY(minecraft), screenWidth, screenHeight);
		}
		if (target != null && target != outlined) {
			outlined = target;
			outline = 0;
		}
		outline = Theme.approach(outline, target != null ? 1 : 0, dt, 16);
		HudElement element = outlined;
		if (element != null && outline > 0 && shown(element)) {
			// Рамка сжимается к элементу
			float gap = 2 + 4 * (1 - outline);
			float x = HudManager.left(element, r, screenWidth, false);
			float y = HudManager.top(element, r, screenHeight, false);
			r.stroke(x - gap, y - gap, element.width(r, false) + gap * 2, element.height(r, false) + gap * 2, 9, 1, Theme.alpha(Theme.accent(), outline));
		}
	}

	private static boolean shown(HudElement element) {
		return element.module.isEnabled() && element.isVisible(false);
	}

	/** Верхний элемент под точкой: последний нарисованный. */
	private static @Nullable HudElement at(Renderer2D r, float x, float y, float screenWidth, float screenHeight) {
		for (int i = HudManager.ELEMENTS.size() - 1; i >= 0; i--) {
			HudElement element = HudManager.ELEMENTS.get(i);
			if (!shown(element)) {
				continue;
			}
			float left = x - HudManager.left(element, r, screenWidth, false);
			float top = y - HudManager.top(element, r, screenHeight, false);
			if (left >= 0 && top >= 0 && left < element.width(r, false) && top < element.height(r, false)) {
				return element;
			}
		}
		return null;
	}

	private static float mouseX(Minecraft minecraft) {
		return (float) Game.mouseX(minecraft) / HudManager.unit();
	}

	private static float mouseY(Minecraft minecraft) {
		return (float) Game.mouseY(minecraft) / HudManager.unit();
	}
}
