package dev.funstaff.tools.hud;

import dev.funstaff.tools.chat.ChatNotice;
import dev.funstaff.tools.chat.CommandQueue;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.jspecify.annotations.Nullable;

/** Уведомления: строка в чате и, по желанию, окно на экране. Кликабельны при открытом чате, последнее также принимается биндом. */
public final class Notifications {
	private static final float WIDTH = 250;
	private static final float ROW = 46;
	private static final float GAP = 6;
	static final HudElement ELEMENT = new Element();
	private static final List<Note> NOTES = new ArrayList<>();
	/** Уже не действуют, но ещё уезжают с экрана. */
	private static final List<Note> LEAVING = new ArrayList<>();
	private static final Note SAMPLE = new Note(Icon.EYE, null, "Player_1 пишет спек", "Клик: телепорт к игроку", Long.MAX_VALUE);

	private static final class Note {
		final Icon icon;
		final @Nullable String player;
		final String title;
		final String text;
		final long created;
		float shown;
		/** Номер места в стопке, при сдвиге меняется плавно. */
		float slot = -1;
		/** Место на экране в координатах GUI, чтобы проверить клик. */
		float x;
		float y;
		float w;
		float h;

		Note(Icon icon, @Nullable String player, String title, String text, long created) {
			this.icon = icon;
			this.player = player;
			this.title = title;
			this.text = text;
			this.created = created;
		}
	}

	private Notifications() {
	}

	public static void info(Icon icon, String title, String text) {
		info(icon, title, text, false);
	}

	public static void info(Icon icon, String title, String text, boolean sound) {
		add(new Note(icon, null, title, text, Game.millis()), sound);
	}

	/** Клик по такому уведомлению телепортирует к игроку. */
	public static void player(Icon icon, String player, String title, String text, boolean sound) {
		add(new Note(icon, player, title, text, Game.millis()), sound);
	}

	private static void add(Note note, boolean sound) {
		NOTES.add(note);
		ChatNotice.show(note.player, note.title, note.text);
		while (NOTES.size() > Modules.NOTIFY_LIMIT.getInt()) {
			leave(NOTES.removeFirst());
		}
		if (sound) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.4F));
		}
	}

	private static void leave(Note note) {
		if (Modules.NOTIFY_WINDOW.get()) {
			LEAVING.add(note);
		}
	}

	private static void removeExpired() {
		long limit = Game.millis() - Modules.NOTIFY_TIME.getInt() * 1000L;
		NOTES.removeIf(note -> note.created < limit);
	}

	/** x, y в координатах GUI. */
	static void click(double x, double y) {
		Note note = at(x, y);
		if (note != null) {
			accept(note);
		}
	}

	static boolean hit(double x, double y) {
		return at(x, y) != null;
	}

	private static @Nullable Note at(double x, double y) {
		if (!Modules.NOTIFY_WINDOW.get()) {
			return null;
		}
		removeExpired();
		for (int i = NOTES.size() - 1; i >= 0; i--) {
			Note note = NOTES.get(i);
			if (x >= note.x && y >= note.y && x < note.x + note.w && y < note.y + note.h) {
				return note;
			}
		}
		return null;
	}

	/** Принимает последнее уведомление об игроке. */
	public static boolean acceptLatest() {
		removeExpired();
		for (int i = NOTES.size() - 1; i >= 0; i--) {
			if (NOTES.get(i).player != null) {
				accept(NOTES.get(i));
				return true;
			}
		}
		return false;
	}

	private static void accept(Note note) {
		NOTES.remove(note);
		leave(note);
		if (note.player != null) {
			CommandQueue.teleportTo(note.player);
		}
	}

	/** Клик по строке в чате. Она остаётся рабочей и после того, как уведомление истекло. */
	public static void accept(String player) {
		NOTES.removeIf(note -> {
			boolean same = player.equals(note.player);
			if (same) {
				leave(note);
			}
			return same;
		});
		CommandQueue.teleportTo(player);
	}

	public static void clear() {
		NOTES.clear();
		LEAVING.clear();
	}

	private static final class Element extends HudElement {
		Element() {
			super("notifications", Modules.NOTIFICATIONS, 1, 0.12F);
		}

		private static List<Note> notes(boolean preview) {
			return preview && NOTES.isEmpty() ? List.of(SAMPLE) : NOTES;
		}

		@Override
		public boolean isVisible(boolean preview) {
			removeExpired();
			return Modules.NOTIFY_WINDOW.get() && !notes(preview).isEmpty();
		}

		@Override
		public float width(Renderer2D r, boolean preview) {
			return WIDTH;
		}

		/** Высота одной строки: список растёт вниз или вверх, а место не прыгает. */
		@Override
		public float height(Renderer2D r, boolean preview) {
			return ROW;
		}

		/** Каждое уведомление выезжает само. */
		@Override
		protected float slide() {
			return 0;
		}

		@Override
		protected void update(Renderer2D r, float dt, boolean preview, boolean fresh) {
			if (fresh) {
				LEAVING.clear();
			}
			for (Note note : LEAVING) {
				note.shown = Theme.approach(note.shown, 0, dt, 14);
			}
			LEAVING.removeIf(note -> note.shown <= 0);
			List<Note> notes = notes(preview);
			for (int i = 0; i < notes.size(); i++) {
				Note note = notes.get(i);
				int place = notes.size() - 1 - i;
				note.slot = note.slot < 0 ? place : Theme.approach(note.slot, place, dt, 14);
				note.shown = note == SAMPLE ? 1 : Theme.approach(note.shown, 1, dt, 10);
			}
		}

		@Override
		public void draw(Renderer2D r, float x, float y, float dt, boolean preview) {
			for (Note note : LEAVING) {
				this.drawNote(r, note, x, y);
			}
			List<Note> notes = notes(preview);
			for (int i = notes.size() - 1; i >= 0; i--) {
				this.drawNote(r, notes.get(i), x, y);
			}
		}

		private void drawNote(Renderer2D r, Note note, float x, float y) {
			float unit = HudManager.unit();
			float life = Modules.NOTIFY_TIME.getInt() * 1000F;
			float left = note == SAMPLE ? 1 : Math.clamp(1 - (Game.millis() - note.created) / life, 0, 1);
			y += note.slot * (this.y() > 0.5F ? -(ROW + GAP) : ROW + GAP);
			note.x = x * unit;
			note.y = y * unit;
			note.w = WIDTH * unit;
			note.h = ROW * unit;
			float side = this.x() > 0.5F ? 1 : -1;
			// Истекая, уведомление уезжает туда же, откуда появилось
			float t = note.shown * Math.min(1, left * life / 300);
			r.push(t, 0.92F + 0.08F * t, x + WIDTH / 2, y + ROW / 2, (1 - t) * 48 * side, 0);
			pill(r, x, y, WIDTH, ROW);
			r.rect(x + 9, y + 9, 28, 28, 7, Theme.alpha(Theme.accent(), 0.16F));
			r.icon(note.icon, x + 23, y + 23, 16 + 6 * Theme.pulse(note.shown), Theme.accent());
			r.text(Renderer2D.SEMIBOLD, r.fit(Renderer2D.SEMIBOLD, note.title, 12.5F, WIDTH - 56), x + 46, y + 16, 12.5F, Theme.TEXT);
			r.text(Renderer2D.MEDIUM, r.fit(Renderer2D.MEDIUM, note.text, 11, WIDTH - 56), x + 46, y + 31, 11, Theme.MUTED);
			r.rect(x + 10, y + ROW - 3, (WIDTH - 20) * left, 1.5F, 0.75F, Theme.accent());
			r.pop();
		}
	}
}
