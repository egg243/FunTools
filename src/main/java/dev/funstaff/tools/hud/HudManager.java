package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.ConfigStore;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.game.HudLayer;
import dev.funstaff.tools.gui.HudEditorScreen;
import dev.funstaff.tools.render.Canvas;
import dev.funstaff.tools.render.Renderer2D;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class HudManager {
	public static final float MARGIN = 8;
	private static final float SNAP = 6;
	public static final List<HudElement> ELEMENTS = List.of(new WatermarkElement(), new VanishElement(), new BanTimerElement(), new SuspectsElement(), new KeybindsElement(), Notifications.ELEMENT);
	private static long lastFrame;
	private static long lastChatFrame;

	private HudManager() {
	}

	public static void register() {
		HudLayer.register(HudManager::drawHud);
	}

	/** Сколько координат GUI в одной единице HUD. */
	public static float unit() {
		Minecraft minecraft = Minecraft.getInstance();
		return Modules.HUD_SCALE.getFloat() * Math.max(minecraft.getWindow().getHeight() / 1080F, 0.5F) / Game.guiScale(minecraft);
	}

	private static void drawHud(Canvas canvas) {
		Minecraft minecraft = Minecraft.getInstance();
		HudDrag.onHudFrame(minecraft);
		if (Game.isHudHidden(minecraft) || Game.screen(minecraft) instanceof HudEditorScreen) {
			return;
		}
		long now = Game.nanos();
		float dt = Math.min((now - lastFrame) / 1e9F, 0.1F);
		lastFrame = now;
		float unit = unit();
		Renderer2D r = Renderer2D.INSTANCE;
		r.begin(canvas, unit);
		float width = canvas.width() / unit;
		float height = canvas.height() / unit;
		draw(r, width, height, dt, false);
		r.end();
	}

	/**
	 * Элемент под мышью рисуется вместе с чатом, а не в слое HUD: моды на оптимизацию
	 * обновляют этот слой реже, чем кадр, и элемент ехал бы рывками.
	 */
	public static void drawInChat(Canvas canvas) {
		Minecraft minecraft = Minecraft.getInstance();
		if (Game.isHudHidden(minecraft)) {
			return;
		}
		long now = Game.nanos();
		float dt = Math.min((now - lastChatFrame) / 1e9F, 0.1F);
		lastChatFrame = now;
		float unit = unit();
		Renderer2D r = Renderer2D.INSTANCE;
		r.begin(canvas, unit);
		float width = canvas.width() / unit;
		float height = canvas.height() / unit;
		HudDrag.update(minecraft, r, width, height);
		HudElement lifted = HudDrag.lifted();
		if (lifted != null) {
			drawElement(lifted, r, width, height, dt, false);
		}
		HudDrag.outline(minecraft, r, dt, width, height);
		r.end();
	}

	public static void draw(Renderer2D r, float screenWidth, float screenHeight, float dt, boolean preview) {
		for (HudElement element : ELEMENTS) {
			element.advance(r, dt, preview);
			if (!HudDrag.isMoving(element)) {
				drawElement(element, r, screenWidth, screenHeight, dt, preview);
			}
		}
	}

	private static void drawElement(HudElement element, Renderer2D r, float screenWidth, float screenHeight, float dt, boolean preview) {
		float shown = element.shown();
		if (shown > 0) {
			float side = element.x() > 0.5F ? 1 : -1;
			r.push(shown, side * element.slide() * (1 - shown), 0);
			element.draw(r, left(element, r, screenWidth, preview), top(element, r, screenHeight, preview), dt, preview);
			r.pop();
		}
	}

	/** Ставит элемент левым верхним углом в точку x, y. */
	public static void move(HudElement element, Renderer2D r, float x, float y, float screenWidth, float screenHeight, boolean preview) {
		element.setX(fraction(x, screenWidth - element.width(r, preview)));
		element.setY(fraction(y, screenHeight - element.height(r, preview)));
		ConfigStore.positionsChanged();
	}

	/** Доля свободного места. Рядом с краем и центром элемент прилипает. */
	private static float fraction(float at, float room) {
		float free = room - MARGIN * 2;
		if (free <= 0) {
			return 0;
		}
		float offset = at - MARGIN;
		if (offset < SNAP) {
			return 0;
		}
		if (free - offset < SNAP) {
			return 1;
		}
		return Math.abs(offset - free / 2) < SNAP ? 0.5F : offset / free;
	}

	public static float left(HudElement element, Renderer2D r, float screenWidth, boolean preview) {
		return MARGIN + element.x() * Math.max(0, screenWidth - MARGIN * 2 - element.width(r, preview));
	}

	public static float top(HudElement element, Renderer2D r, float screenHeight, boolean preview) {
		return MARGIN + element.y() * Math.max(0, screenHeight - MARGIN * 2 - element.height(r, preview));
	}
}
