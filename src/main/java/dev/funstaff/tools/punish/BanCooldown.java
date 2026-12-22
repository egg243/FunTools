package dev.funstaff.tools.punish;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.hud.Notifications;
import dev.funstaff.tools.render.Icon;
import net.minecraft.client.Minecraft;

/**
 * КД на бан после отправленной команды. Сервер считает его сам, поэтому перезаход таймер не сбрасывает,
 * а бан, отправленный раньше срока, не запускает заново.
 */
public final class BanCooldown {
	private static boolean running;
	private static long started;

	private BanCooldown() {
	}

	static void onBan() {
		if (Modules.BAN_TIMER.isEnabled() && !running) {
			running = true;
			started = Game.millis();
		}
	}

	private static long left() {
		return running ? Math.max(0, Modules.BAN_COOLDOWN.getInt() * 1000L - (Game.millis() - started)) : 0;
	}

	/** Сколько секунд осталось, с округлением вверх. 0: банить можно. */
	public static int seconds() {
		return (int) ((left() + 999) / 1000);
	}

	/** Оставшаяся доля КД, от 1 до 0. */
	public static float fraction() {
		return left() / (Modules.BAN_COOLDOWN.getInt() * 1000F);
	}

	public static void tick(Minecraft minecraft) {
		if (!running) {
			return;
		}
		if (!Modules.BAN_TIMER.isEnabled()) {
			running = false;
		} else if (left() == 0) {
			running = false;
			if (minecraft.player != null) {
				Notifications.info(Icon.BAN, "КД на бан вышло", "Можно банить снова", Modules.BAN_TIMER_SOUND.get());
			}
		}
	}
}
