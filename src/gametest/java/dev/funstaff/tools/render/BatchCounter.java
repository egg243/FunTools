package dev.funstaff.tools.render;

import net.minecraft.client.Minecraft;

/** Считает пачки вместо отрисовки. */
public final class BatchCounter extends Canvas {
	public int batches;

	public BatchCounter() {
		super(null);
	}

	@Override
	public int width() {
		return Minecraft.getInstance().getWindow().getGuiScaledWidth();
	}

	@Override
	public int height() {
		return Minecraft.getInstance().getWindow().getGuiScaledHeight();
	}

	@Override
	void submit(UiBatch batch) {
		this.batches++;
		Renderer2D.recycle(batch);
	}
}
