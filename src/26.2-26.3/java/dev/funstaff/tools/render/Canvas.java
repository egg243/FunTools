package dev.funstaff.tools.render;

import dev.funstaff.tools.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Кадр интерфейса, в который рисует мод. */
public class Canvas {
	public final GuiGraphicsExtractor graphics;

	public Canvas(GuiGraphicsExtractor graphics) {
		this.graphics = graphics;
	}

	void submit(UiBatch batch) {
		((GuiGraphicsExtractorAccessor) this.graphics).funstaff$renderState().addGuiElement(batch);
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
