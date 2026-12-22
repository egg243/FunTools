package dev.funstaff.tools.chat;

import dev.funstaff.tools.config.Modules;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Проверка аккаунтов с того же IP. Формат ответа зависит от сервера, поэтому собираются
 * все системные строки, пришедшие за заданное время после отправки команды.
 */
public final class DupeIp {
	private static final int MAX_LINES = 100;
	private static @Nullable DupeIp active;
	private final String command;
	private final List<String> lines = new ArrayList<>();
	private boolean sent;
	private boolean done;
	private int ticksLeft;

	private DupeIp(String command) {
		this.command = command;
	}

	/** Ставит команду в очередь. Предыдущая проверка на этом заканчивается. */
	public static DupeIp start(String player) {
		clear();
		DupeIp check = new DupeIp(CommandQueue.build(Modules.DUPEIP_COMMAND.get(), player, "", ""));
		if (check.command.isEmpty()) {
			check.done = true;
		} else {
			active = check;
			CommandQueue.add(check.command);
		}
		return check;
	}

	/** Команда в настройках пустая, отправлять нечего. */
	public boolean isEmptyCommand() {
		return this.command.isEmpty();
	}

	public boolean isDone() {
		return this.done;
	}

	public List<String> lines() {
		return Collections.unmodifiableList(this.lines);
	}

	static void onCommand(String command) {
		if (active != null && !active.sent && active.command.equals(command)) {
			active.sent = true;
			active.ticksLeft = Modules.DUPEIP_WAIT.getInt() * 20;
		}
	}

	static void onMessage(String message) {
		if (active == null || !active.sent) {
			return;
		}
		for (String line : message.split("\\R")) {
			String clean = line.replaceAll("§.", "").replaceAll("\\p{Cntrl}", " ").strip();
			if (!clean.isEmpty() && active.lines.size() < MAX_LINES) {
				active.lines.add(clean);
			}
		}
	}

	static void tick() {
		if (active != null && active.sent && --active.ticksLeft <= 0) {
			clear();
		}
	}

	public static void clear() {
		if (active != null) {
			active.done = true;
			active = null;
		}
	}
}
