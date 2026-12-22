package dev.funstaff.tools.game;

import dev.funstaff.tools.render.Canvas;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Кадр экрана: сначала фон, затем содержимое. */
public abstract class GameScreen extends InputScreen {
	protected GameScreen(Component title) {
		super(title);
	}

	protected abstract void drawBackground(Canvas canvas);

	protected abstract void drawFrame(Canvas canvas);

	/** Размывает мир за экраном. */
	protected final void blur(Canvas canvas) {
		this.extractBlurredBackground(canvas.graphics);
	}

	@Override
	public final void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		this.drawBackground(new Canvas(graphics));
	}

	@Override
	public final void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial) {
		this.drawFrame(new Canvas(graphics));
	}
}
