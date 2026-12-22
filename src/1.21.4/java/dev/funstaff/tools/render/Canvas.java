package dev.funstaff.tools.render;

import net.minecraft.client.gui.GuiGraphics;

/** Кадр интерфейса, в который рисует мод. */
public class Canvas {
	public final GuiGraphics graphics;

	public Canvas(GuiGraphics graphics) {
		this.graphics = graphics;
	}

	void submit(UiBatch batch) {
		// Сначала то, что игра успела накопить, иначе оно окажется поверх
		this.graphics.flush();
		batch.draw();
	}

	public int width() {
		return this.graphics.guiWidth();
	}

	public int height() {
		return this.graphics.guiHeight();
	}

	/** Заливает весь экран. */
	public void fill(int color) {
		this.graphics.fill(0, 0, this.width(), this.height(), color);
	}
}
