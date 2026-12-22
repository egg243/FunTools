package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.Module;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Панель с заголовком и строками «иконка, название, значение». */
abstract class ListElement extends HudElement {
	private static final float ROW = 20;
	private static final float PAD = 10;
	private static final float ICON = 13;
	private static final float MIN_WIDTH = 150;
	private static final float MAX_LABEL = 170;
	private final Icon icon;
	private final String title;
	/** Строка узнаётся по названию: при смене порядка она переезжает, а не прыгает. */
	private final Map<String, Place> places = new HashMap<>();
	private float width;
	private float height;
	private int frame;

	private static final class Place {
		float y;
		float shown;
		int frame;
	}

	record Row(Icon icon, String label, String value, int color) {
	}

	ListElement(String id, Module module, float x, float y, Icon icon, String title) {
		super(id, module, x, y);
		this.icon = icon;
		this.title = title;
	}

	abstract List<Row> rows(boolean preview);

	@Override
	public final boolean isVisible(boolean preview) {
		return !this.rows(preview).isEmpty();
	}

	@Override
	protected final void update(Renderer2D r, float dt, boolean preview, boolean fresh) {
		List<Row> rows = this.rows(preview);
		float targetWidth = MIN_WIDTH;
		for (Row row : rows) {
			float label = Math.min(MAX_LABEL, r.width(Renderer2D.MEDIUM, row.label, SIZE));
			targetWidth = Math.max(targetWidth, PAD * 2 + ICON + 6 + label + 16 + r.width(Renderer2D.SEMIBOLD, row.value, SIZE));
		}
		float targetHeight = HEIGHT + 4 + rows.size() * ROW + 4;
		this.width = fresh ? targetWidth : Theme.approach(this.width, targetWidth, dt, 14);
		this.height = fresh ? targetHeight : Theme.approach(this.height, targetHeight, dt, 14);
		if (fresh) {
			this.places.clear();
		}
		this.frame++;
		for (int i = 0; i < rows.size(); i++) {
			Place place = this.places.get(rows.get(i).label);
			if (place == null) {
				place = new Place();
				place.y = i * ROW;
				place.shown = fresh ? 1 : 0;
				this.places.put(rows.get(i).label, place);
			}
			place.frame = this.frame;
			place.y = Theme.approach(place.y, i * ROW, dt, 14);
			place.shown = Theme.approach(place.shown, 1, dt, 12);
		}
		if (this.places.size() > rows.size()) {
			this.places.values().removeIf(place -> place.frame != this.frame);
		}
	}

	@Override
	public final float height(Renderer2D r, boolean preview) {
		return this.height;
	}

	@Override
	public final float width(Renderer2D r, boolean preview) {
		return this.width;
	}

	@Override
	public final void draw(Renderer2D r, float x, float y, float dt, boolean preview) {
		float width = this.width;
		pill(r, x, y, width, this.height);
		r.icon(this.icon, x + PAD + ICON / 2, y + HEIGHT / 2, ICON + 1, Theme.accent());
		r.text(Renderer2D.SEMIBOLD, this.title, x + PAD + ICON + 6, y + HEIGHT / 2, SIZE, Theme.TEXT);
		r.rect(x, y + HEIGHT, width, 1, 0, Theme.LINE);
		// Пока панель растёт или сжимается, строки не вылезают за неё
		r.pushClip(x, y + HEIGHT, width, this.height - HEIGHT);
		for (Row row : this.rows(preview)) {
			Place place = this.places.get(row.label);
			if (place == null) {
				continue;
			}
			float middle = y + HEIGHT + 4 + ROW / 2 + place.y;
			r.push(place.shown, -10 * (1 - place.shown), 0);
			r.icon(row.icon, x + PAD + ICON / 2, middle, ICON, Theme.accent());
			r.text(Renderer2D.MEDIUM, r.fit(Renderer2D.MEDIUM, row.label, SIZE, MAX_LABEL), x + PAD + ICON + 6, middle, SIZE, Theme.TEXT);
			r.text(Renderer2D.SEMIBOLD, row.value, x + width - PAD - r.width(Renderer2D.SEMIBOLD, row.value, SIZE), middle, SIZE, row.color);
			r.pop();
		}
		r.popClip();
	}
}
