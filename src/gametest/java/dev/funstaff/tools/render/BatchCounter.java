package dev.funstaff.tools.render;

/** Считает пачки вместо отрисовки. */
public final class BatchCounter extends Canvas {
	public int batches;

	public BatchCounter() {
		super(null);
	}

	@Override
	void submit(UiBatch batch) {
		this.batches++;
		Renderer2D.recycle(batch);
	}
}
