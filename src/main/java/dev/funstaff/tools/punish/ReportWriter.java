package dev.funstaff.tools.punish;

import dev.funstaff.tools.FunStaffTools;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Desktop;
import dev.funstaff.tools.hud.Notifications;
import dev.funstaff.tools.punish.Punishments.Entry;
import dev.funstaff.tools.render.Icon;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;

/** Дописывает отчёты в config/funstafftools/reports. Один поток, поэтому записи не перемешиваются. */
public final class ReportWriter {
	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
	private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(Thread.ofPlatform().name("FunStaffTools reports").daemon(false).factory());

	private ReportWriter() {
	}

	public static Path folder() {
		return FunStaffTools.directory().resolve("reports");
	}

	public static String format(String template, Entry entry, LocalDateTime date) {
		// Значения подставляются последними, чтобы причина с «{date}» не менялась
		StringBuilder out = new StringBuilder();
		String text = template.replace("\\n", System.lineSeparator());
		int at = 0;
		while (at < text.length()) {
			int open = text.indexOf('{', at);
			int close = open < 0 ? -1 : text.indexOf('}', open);
			if (close < 0) {
				break;
			}
			String value = switch (text.substring(open + 1, close)) {
				case "player" -> entry.player();
				case "reason" -> entry.reason().isBlank() ? "не указана" : entry.reason();
				case "time" -> entry.time().isBlank() ? "навсегда" : entry.time();
				case "type" -> entry.type().title;
				case "date" -> DATE.format(date);
				default -> text.substring(open, close + 1);
			};
			out.append(text, at, open).append(value);
			at = close + 1;
		}
		return out.append(text, at, text.length()).append(System.lineSeparator()).append(System.lineSeparator()).toString();
	}

	public static CompletableFuture<Void> write(Entry entry) {
		String text = format(Modules.REPORT_TEMPLATE.get(), entry, LocalDateTime.now());
		Path file = folder().resolve(entry.type().file);
		return CompletableFuture.runAsync(() -> {
			try {
				Files.createDirectories(file.getParent());
				Files.writeString(file, text, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			} catch (IOException e) {
				FunStaffTools.LOGGER.error("Не удалось записать отчёт в {}", file, e);
				Minecraft.getInstance().execute(() -> Notifications.info(Icon.FILE, "Отчёт не записан", "Проверь доступ к папке reports"));
			}
		}, WRITER);
	}

	public static void openFolder() {
		try {
			Files.createDirectories(folder());
			Desktop.openPath(folder());
		} catch (IOException e) {
			FunStaffTools.LOGGER.error("Не удалось открыть {}", folder(), e);
			Notifications.info(Icon.FILE, "Папка не открылась", folder().toString());
		}
	}

	/** Дожидается записи последних отчётов при выходе из игры. */
	public static void shutdown() {
		WRITER.shutdown();
	}
}
