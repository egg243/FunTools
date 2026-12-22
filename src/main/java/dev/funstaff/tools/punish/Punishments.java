package dev.funstaff.tools.punish;

import dev.funstaff.tools.chat.CommandQueue;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting.Reason;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** Отправляет наказания и записывает в отчёт как свои команды, так и набранные в чате вручную. */
public final class Punishments {
	private static final Pattern DURATION = Pattern.compile("\\d+[a-zа-я]*|perm|permanent|forever", Pattern.CASE_INSENSITIVE);
	private static final int PENDING_LIMIT = 32;
	private static final Deque<Pending> PENDING = new ArrayDeque<>();

	public record Entry(PunishType type, String player, String reason, String time) {
	}

	private record Pending(String command, Entry entry) {
	}

	private Punishments() {
	}

	public static void punish(PunishType type, String player, Reason reason) {
		String command = CommandQueue.build((reason.ip() ? type.ipCommand : type.command).get(), player, reason.text(), reason.time());
		if (command.isEmpty()) {
			return;
		}
		if (PENDING.size() >= PENDING_LIMIT) {
			PENDING.removeFirst();
		}
		PENDING.addLast(new Pending(command, new Entry(type, player, reason.text(), reason.time())));
		CommandQueue.add(command);
	}

	/** Вызывается на каждую команду, реально уходящую на сервер. */
	public static void onCommandSent(String command) {
		Entry entry = null;
		for (Pending pending : PENDING) {
			if (pending.command.equals(command)) {
				entry = pending.entry;
				PENDING.remove(pending);
				break;
			}
		}
		if (entry == null) {
			entry = parse(command, Modules.REPORT_BAN_WORDS.words(), Modules.REPORT_MUTE_WORDS.words());
		}
		if (entry != null && entry.type == PunishType.BAN) {
			BanCooldown.onBan();
		}
		if (entry != null && Modules.REPORT.isEnabled()) {
			ReportWriter.write(entry);
		}
	}

	/** Разбирает «ban ник [срок] причина». Флаги вида -s пропускаются. */
	public static @Nullable Entry parse(String command, List<String> banWords, List<String> muteWords) {
		String[] parts = command.strip().split("\\s+");
		String root = parts[0].toLowerCase(Locale.ROOT);
		PunishType type = banWords.contains(root) ? PunishType.BAN : muteWords.contains(root) ? PunishType.MUTE : null;
		if (type == null) {
			return null;
		}
		String player = null;
		String time = "";
		StringBuilder reason = new StringBuilder();
		for (int i = 1; i < parts.length; i++) {
			String part = parts[i];
			if (part.matches("-[a-zA-Z]")) {
				continue;
			}
			if (player == null) {
				player = part;
			} else if (reason.isEmpty() && time.isEmpty() && DURATION.matcher(part).matches()) {
				time = part;
			} else {
				reason.append(reason.isEmpty() ? "" : " ").append(part);
			}
		}
		return player == null ? null : new Entry(type, player, reason.toString(), time);
	}
}
