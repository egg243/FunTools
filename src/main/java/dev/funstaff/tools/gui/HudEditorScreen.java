package dev.funstaff.tools.gui;

import dev.funstaff.tools.hud.HudElement;
import dev.funstaff.tools.hud.HudManager;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Перетаскивание элементов HUD мышью. */
public final class HudEditorScreen extends UiScreen {
	public HudEditorScreen() {
		super("Расположение HUD");
	}

	/** Масштаб здесь как у самого HUD, поэтому размеры содержимого не нужны. */
	@Override
	protected float computeUnit() {
		return HudManager.unit();
	}

	@Override
	protected float contentWidth() {
		return 1;
	}

	@Override
	protected float contentHeight() {
		return 1;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		graphics.fill(0, 0, this.width, this.height, Theme.alpha(0x60000000, this.shown()));
	}

	/** Элементы должны стоять там же, где в игре, поэтому без масштаба. */
	@Override
	protected float entrance() {
		return 0;
	}

	@Override
	protected void draw() {
		String hint = "Перетащи элементы мышью. Esc: сохранить и вернуться";
		float w = this.r.width(Renderer2D.MEDIUM, hint, 13);
		this.r.text(Renderer2D.MEDIUM, hint, (this.screenWidth - w) / 2, this.screenHeight * 0.62F, 13, Theme.TEXT);
		HudManager.draw(this.r, this.screenWidth, this.screenHeight, this.dt, true);
		for (HudElement element : HudManager.ELEMENTS) {
			if (!element.module.isEnabled() || !element.isVisible(true)) {
				continue;
			}
			float x = HudManager.left(element, this.r, this.screenWidth, true);
			float y = HudManager.top(element, this.r, this.screenHeight, true);
			float width = element.width(this.r, true);
			float height = element.height(this.r, true);
			this.r.stroke(x - 2, y - 2, width + 4, height + 4, 9, 1, this.hovered(x, y, width, height) ? Theme.accent() : 0x40FFFFFF);
			this.zone(x, y, width, height, button -> {
				float grabX = this.mouseX - x;
				float grabY = this.mouseY - y;
				this.startDrag(() -> HudManager.move(element, this.r, this.mouseX - grabX, this.mouseY - grabY, this.screenWidth, this.screenHeight, true));
			});
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(new ClickGuiScreen());
	}
}
