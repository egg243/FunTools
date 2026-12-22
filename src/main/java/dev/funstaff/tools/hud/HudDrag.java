package dev.funstaff.tools.hud;

import com.mojang.blaze3d.platform.Window;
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
	private static @Nullable HudElement outlined;
	private static float outline;

	private HudDrag() {
	}

	/** Нажата левая кнопка, x и y в координатах GUI. true: под курсором элемент HUD. */
	public static boolean press(Minecraft minecraft, double x, double y) {
		dragged = null;
		if (minecraft.gui.hud.isHidden()) {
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

	static void update(Minecraft minecraft, Renderer2D r, float screenWidth, float screenHeight) {
		if (dragged == null) {
			return;
		}
		// Чат закрыли, не отпустив кнопку, или элемент пропал
		if (!(minecraft.gui.screen() instanceof ChatScreen) || !shown(dragged)) {
			dragged = null;
			return;
		}
		float x = mouseX(minecraft);
		float y = mouseY(minecraft);
		moved |= Math.abs(x - pressX) > THRESHOLD || Math.abs(y - pressY) > THRESHOLD;
		if (moved) {
			HudManager.move(dragged, r, x - grabX, y - grabY, screenWidth, screenHeight, false);
		}
	}

	/** Рамка вокруг элемента, который можно взять. */
	static void outline(Minecraft minecraft, Renderer2D r, float dt, float screenWidth, float screenHeight) {
		HudElement target = dragged;
		if (target == null && minecraft.gui.screen() instanceof ChatScreen) {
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
		Window window = minecraft.getWindow();
		return (float) minecraft.mouseHandler.getScaledXPos(window) / HudManager.unit();
	}

	private static float mouseY(Minecraft minecraft) {
		Window window = minecraft.getWindow();
		return (float) minecraft.mouseHandler.getScaledYPos(window) / HudManager.unit();
	}
}
