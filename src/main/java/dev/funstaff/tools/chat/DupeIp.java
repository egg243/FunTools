package dev.funstaff.tools.chat;

import dev.funstaff.tools.config.Modules;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Проверка аккаунтов с того же IP. Ответ сервера: «Scanning ник.», затем
 * «[Online] [Offline] [Banned] [IPBanned] (число)» и ники через запятую.
 */
public final class DupeIp {
	private static final Pattern SCANNING = Pattern.compile("Scanning \\S+", Pattern.CASE_INSENSITIVE);
	private static final Pattern LEGEND = Pattern.compile("\\[Online].*?(?:\\((\\d{1,6})\\))?", Pattern.CASE_INSENSITIVE);
	private static final Pattern NAMES = Pattern.compile("[\\w.*+-]{1,32}(?:\\s*,\\s*[\\w.*+-]{1,32})*,?");
	private static @Nullable DupeIp active;
	private final String command;
	private final List<ColoredLine> lines = new ArrayList<>();
	private boolean sent;
	private boolean legend;
	private int expected;
	private int names;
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

	public List<ColoredLine> lines() {
		return Collections.unmodifiableList(this.lines);
	}

	static void onCommand(String command) {
		if (active != null && !active.sent && active.command.equals(command)) {
			active.sent = true;
			active.ticksLeft = Modules.DUPEIP_WAIT.getInt() * 20;
		}
	}

	static void onMessage(Component message) {
		if (active == null || !active.sent) {
			return;
		}
		for (ColoredLine line : ColoredLine.split(message)) {
			active.accept(line);
		}
		if (active.isComplete()) {
			clear();
		}
	}

	/** Берёт только строки самого DupeIP, остальной чат пропускает. */
	private void accept(ColoredLine line) {
		Matcher legend = LEGEND.matcher(line.text());
		if (this.lines.isEmpty() && SCANNING.matcher(line.text()).matches()) {
			this.lines.add(line);
		} else if (!this.legend && legend.matches()) {
			this.legend = true;
			this.expected = legend.group(1) == null ? 0 : Integer.parseInt(legend.group(1));
			this.lines.add(line);
		} else if (this.legend && !this.isComplete() && NAMES.matcher(line.text()).matches()) {
			this.names += line.text().split(",").length;
			this.lines.add(line);
		}
	}

	/** Число в скобках говорит, сколько ников ждать. Без него хватает первой строки с никами. */
	private boolean isComplete() {
		return this.legend && this.names >= Math.max(1, this.expected);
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
