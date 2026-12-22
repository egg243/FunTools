package dev.funstaff.tools.hud;

import com.mojang.blaze3d.platform.Window;
import dev.funstaff.tools.FunStaffTools;
import dev.funstaff.tools.config.ConfigStore;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.gui.HudEditorScreen;
import dev.funstaff.tools.render.Renderer2D;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

public final class HudManager {
	public static final float MARGIN = 8;
	private static final float SNAP = 6;
	public static final List<HudElement> ELEMENTS = List.of(new WatermarkElement(), new VanishElement(), new SuspectsElement(), new KeybindsElement(), Notifications.ELEMENT);
	private static long lastFrame;

	private HudManager() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, FunStaffTools.id("hud"), (graphics, delta) -> extract(graphics));
	}

	/** Сколько координат GUI в одной единице HUD. */
	public static float unit() {
		Window window = Minecraft.getInstance().getWindow();
		return Modules.HUD_SCALE.getFloat() * Math.max(window.getHeight() / 1080F, 0.5F) / window.getGuiScale();
	}

	private static void extract(GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.gui.hud.isHidden() || minecraft.gui.screen() instanceof HudEditorScreen) {
			return;
		}
		long now = Util.getNanos();
		float dt = Math.min((now - lastFrame) / 1e9F, 0.1F);
		lastFrame = now;
		float unit = unit();
		Renderer2D r = Renderer2D.INSTANCE;
		r.begin(graphics, unit);
		float width = graphics.guiWidth() / unit;
		float height = graphics.guiHeight() / unit;
		HudDrag.update(minecraft, r, width, height);
		draw(r, width, height, dt, false);
		HudDrag.outline(minecraft, r, dt, width, height);
		r.end();
	}

	public static void draw(Renderer2D r, float screenWidth, float screenHeight, float dt, boolean preview) {
		for (HudElement element : ELEMENTS) {
			element.advance(r, dt, preview);
			float shown = element.shown();
			if (shown > 0) {
				float side = element.x() > 0.5F ? 1 : -1;
				r.push(shown, side * element.slide() * (1 - shown), 0);
				element.draw(r, left(element, r, screenWidth, preview), top(element, r, screenHeight, preview), dt, preview);
				r.pop();
			}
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
