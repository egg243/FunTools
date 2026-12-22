package dev.funstaff.tools.chat;

import dev.funstaff.tools.config.Modules;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.GameType;

/** Отправляет команды по одной с паузой. */
public final class CommandQueue {
	private static final int MAX_LENGTH = 256;
	private static final Deque<String> QUEUE = new ArrayDeque<>();
	private static int wait;

	private CommandQueue() {
	}

	/** Подставляет значения и убирает «/», переносы, § и лишние пробелы. */
	public static String build(String template, String player, String reason, String time) {
		StringBuilder out = new StringBuilder();
		for (String part : template.strip().split("\\s+")) {
			String value = part.replace("{player}", player).replace("{time}", time).replace("{reason}", reason);
			if (!value.isBlank()) {
				out.append(' ').append(value);
			}
		}
		String command = out.toString().replaceAll("[\\p{Cntrl}§]", " ").replaceAll("\\s+", " ").strip();
		while (command.startsWith("/")) {
			command = command.substring(1);
		}
		return command.substring(0, Math.min(command.length(), MAX_LENGTH)).strip();
	}

	public static void add(String command) {
		if (!command.isEmpty()) {
			QUEUE.addLast(command);
		}
	}

	/** Режим наблюдателя включается до телепорта, чтобы модератора не увидели и не ударили. */
	public static void teleportTo(String player) {
		Minecraft minecraft = Minecraft.getInstance();
		if (Modules.TP_SPECTATOR.get() && minecraft.gameMode != null && minecraft.gameMode.getPlayerMode() != GameType.SPECTATOR) {
			add(build(Modules.TP_GAMEMODE.get(), player, "", ""));
		}
		add(build(Modules.TP_COMMAND.get(), player, "", ""));
	}

	public static void tick(Minecraft minecraft) {
		if (wait > 0) {
			wait--;
		} else if (minecraft.player != null && !QUEUE.isEmpty()) {
			wait = Modules.QUEUE_GAP.getInt() - 1;
			minecraft.player.connection.sendCommand(QUEUE.removeFirst());
		}
	}

	public static void clear() {
		QUEUE.clear();
		wait = 0;
	}
}
