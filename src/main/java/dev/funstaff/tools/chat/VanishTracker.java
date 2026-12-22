package dev.funstaff.tools.chat;

import dev.funstaff.tools.config.Modules;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;

/**
 * Клиент не знает, виден ли он другим. Состояние выводится из команд ваниша и ответов сервера,
 * причём ответ сервера важнее.
 */
public final class VanishTracker {
	private static boolean vanished;
	private static int joinTimer = -1;

	private VanishTracker() {
	}

	public static boolean isVanished() {
		return vanished;
	}

	public static void onJoin(boolean singleplayer) {
		if (Modules.AUTOVANISH.isEnabled() && !singleplayer) {
			joinTimer = Modules.VANISH_DELAY.getInt() * 20;
		}
	}

	static void tick(Minecraft minecraft) {
		if (joinTimer >= 0 && minecraft.player != null && joinTimer-- == 0) {
			sendVanish();
		}
	}

	public static void sendVanish() {
		CommandQueue.add(CommandQueue.build(Modules.VANISH_COMMAND.get(), "", "", ""));
	}

	static void onCommand(String command) {
		String[] parts = command.toLowerCase(Locale.ROOT).split("\\s+");
		if (!Modules.VANISH_ALIASES.words().contains(parts[0])) {
			return;
		}
		switch (parts.length > 1 ? parts[1] : "") {
			case "" -> vanished = !vanished;
			case "on", "enable" -> vanished = true;
			case "off", "disable" -> vanished = false;
			default -> {
				// Подкоманда или чужой ник на наше состояние не влияет
			}
		}
	}

	static void onMessage(String message) {
		String lower = message.toLowerCase(Locale.ROOT);
		if (!containsAny(lower, Modules.VANISH_TOPIC.words())) {
			return;
		}
		if (containsAny(lower, Modules.VANISH_OFF.words())) {
			vanished = false;
		} else if (containsAny(lower, Modules.VANISH_ON.words())) {
			vanished = true;
		}
	}

	private static boolean containsAny(String text, List<String> words) {
		for (String word : words) {
			if (text.contains(word)) {
				return true;
			}
		}
		return false;
	}

	public static void reset() {
		vanished = false;
		joinTimer = -1;
	}
}
