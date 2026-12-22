package dev.funstaff.tools.test;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.funstaff.tools.chat.CommandQueue;
import dev.funstaff.tools.chat.SpecMatcher;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting.Reason;
import dev.funstaff.tools.detect.Cheat;
import dev.funstaff.tools.detect.RotationAnalyzer;
import dev.funstaff.tools.detect.RotationAnalyzer.Limits;
import dev.funstaff.tools.detect.RotationAnalyzer.Target;
import dev.funstaff.tools.punish.PunishType;
import dev.funstaff.tools.punish.Punishments;
import dev.funstaff.tools.punish.Punishments.Entry;
import dev.funstaff.tools.punish.ReportWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Проверки без мира: анализ ротаций, разбор чата, команды и отчёт. */
public final class LogicTest implements FabricClientGameTest {
	private static final Limits LIMITS = new Limits(40, 1.7F, 7);
	private static final double EYE = 1.62;

	static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	/** Без параметра funstaff.part выполняются все части. */
	static boolean runs(String part) {
		return System.getProperty("funstaff.part", part).equals(part);
	}

	private static void equal(Object expected, Object actual) {
		check(expected.equals(actual), "Ожидалось <" + expected + ">, получено <" + actual + ">");
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!runs("Moderation")) {
			return;
		}
		this.commands();
		this.chat();
		this.reports();
		this.oldConfig();
		this.legitPlayers();
		this.killAura();
		this.aimAssist();
		this.triggerBot();
	}

	private void commands() {
		equal("ban Steve Читы", CommandQueue.build("/ban {player} {time} {reason}", "Steve", "Читы", ""));
		equal("mute Steve 30m Спам в чате", CommandQueue.build("/mute {player} {time} {reason}", "Steve", "Спам  в чате", "30m"));
		equal("ban Steve a b", CommandQueue.build("/ban {player} {reason}", "Steve", "a\n§b", ""));
		equal("", CommandQueue.build("  ", "Steve", "x", ""));
		check(CommandQueue.build("/ban {player} {reason}", "Steve", "я".repeat(500), "").length() == 256, "Команда не обрезана");
	}

	private void chat() {
		List<String> words = List.of("spec", "спек");
		java.util.function.UnaryOperator<String> names = w -> w.equalsIgnoreCase("Steve") ? "Steve" : null;
		equal("Steve", SpecMatcher.author("[VIP] steve » дайте СПЕК!", words, names));
		equal("Steve", SpecMatcher.author("<Steve> spec", words, names));
		check(SpecMatcher.author("<Steve> special inspect", words, names) == null, "Часть слова не считается");
		check(SpecMatcher.author("<Alex> spec", words, names) == null, "Неизвестный ник");
		check(SpecMatcher.author("", words, names) == null, "Пустая строка");
		equal("Steve", SpecMatcher.wordAt("<Steve> hi", 3));
		equal("", SpecMatcher.wordAt("<Steve> hi", 0));
		equal("", SpecMatcher.wordAt("hi", 5));
	}

	private void reports() {
		List<String> bans = List.of("ban", "tempban");
		List<String> mutes = List.of("mute");
		equal(new Entry(PunishType.BAN, "Steve", "грубые читы", ""), Punishments.parse("ban Steve грубые читы", bans, mutes));
		equal(new Entry(PunishType.BAN, "Steve", "читы", "7d"), Punishments.parse("tempban -s Steve 7d читы", bans, mutes));
		equal(new Entry(PunishType.MUTE, "Steve", "", ""), Punishments.parse("mute Steve", bans, mutes));
		check(Punishments.parse("ban", bans, mutes) == null, "Команда без ника");
		check(Punishments.parse("tp Steve", bans, mutes) == null, "Чужая команда");
		String n = System.lineSeparator();
		LocalDateTime date = LocalDateTime.of(2026, 12, 22, 14, 5, 9);
		equal("Ник: Steve" + n + "Причина: {date}" + n + "Дата: 22.12.2026 14:05:09" + n + n, ReportWriter.format(Modules.REPORT_TEMPLATE.get(), new Entry(PunishType.BAN, "Steve", "{date}", ""), date));
		equal("a {b" + n + n, ReportWriter.format("a {b", new Entry(PunishType.BAN, "Steve", "", ""), date));
	}

	/** Нетронутый старый список меняется на правила сервера, а изменённый остаётся. */
	private void oldConfig() {
		var before = Modules.MUTE_REASONS.toJson();
		String old = "{'text':'Спам','time':'30m'},{'text':'Оскорбления','time':'1h'},{'text':'Реклама','time':'1d'}";
		Modules.MUTE_REASONS.fromJson(JsonParser.parseString("[" + old + ",{'text':'Капс','time':'15m'}]"));
		equal(before, Modules.MUTE_REASONS.toJson());
		Modules.MUTE_REASONS.fromJson(JsonParser.parseString("[" + old + "]"));
		equal(3, Modules.MUTE_REASONS.get().size());
		equal(new Reason("Спам", "30m", false), Modules.MUTE_REASONS.get().getFirst());
		Modules.MUTE_REASONS.fromJson(before);
		equal(before, Modules.MUTE_REASONS.toJson());
		check(Modules.MUTE_REASONS.get().getLast().ip(), "Мут по IP не сохранился");
		Modules.REPORT_MUTE_WORDS.fromJson(new JsonPrimitive("mute, tempmute, ipmute"));
		check(Modules.REPORT_MUTE_WORDS.words().contains("muteip"), "Команда muteip не попадает в отчёт");
	}

	// ---- Ротации ----

	private static float quantize(double degrees) {
		return Math.round(degrees * 256 / 360) * 360F / 256;
	}

	private static Target box(int id, double x, double z) {
		return new Target(id, x - 0.3, 0, z - 0.3, x + 0.3, 1.8, z + 0.3);
	}

	private static double yawTo(double x, double z) {
		return Math.toDegrees(Math.atan2(-x, z));
	}

	private static String levels(RotationAnalyzer a) {
		return " KA=" + a.level(Cheat.KILLAURA) + " AIM=" + a.level(Cheat.AIMASSIST) + " TB=" + a.level(Cheat.TRIGGERBOT);
	}

	/** Живой игрок ведёт цель с задержкой, промахами и дрожанием. */
	private void legitPlayers() {
		for (int seed = 0; seed < 60; seed++) {
			Random random = new Random(seed);
			RotationAnalyzer a = new RotationAnalyzer();
			double yaw = 0;
			double speed = 0;
			double offset = 0;
			float max = 0;
			float sent = 0;
			Target[] targets = new Target[1];
			for (int t = 0; t < 2400; t++) {
				double angle = Math.sin(t * 0.05 + seed) * 70 + Math.sin(t * 0.021) * 50;
				double x = -Math.sin(Math.toRadians(angle)) * 3;
				double z = Math.cos(Math.toRadians(angle)) * 3;
				if (t % 12 == 0) {
					offset = random.nextGaussian() * 6;
				}
				speed = speed * 0.6 + (angle + offset - yaw) * 0.16;
				yaw += speed + random.nextGaussian() * 0.8;
				if (t % 2 == 0) {
					sent = quantize(yaw);
				}
				targets[0] = box(1, x, z);
				boolean aimed = Math.abs(yaw - angle) < 6;
				if (random.nextInt(aimed ? 9 : 25) == 0) {
					a.swing(t);
					if (aimed) {
						a.hit(t, 1);
					}
				}
				a.sample(t, sent, 10, 0, EYE, 0, targets, 1, LIMITS);
				for (Cheat cheat : Cheat.values()) {
					max = Math.max(max, a.level(cheat));
				}
			}
			check(max < 60, "Ложное срабатывание, seed " + seed + ", максимум " + max + levels(a));
		}
	}

	private void killAura() {
		// Удары в спину: взгляд всё время в другую сторону
		RotationAnalyzer silent = new RotationAnalyzer();
		Target[] one = {box(1, 0, 3)};
		for (int t = 0; t < 120; t++) {
			if (t % 12 == 0) {
				silent.swing(t);
				silent.hit(t, 1);
			}
			silent.sample(t, 120, 0, 0, EYE, 0, one, 1, LIMITS);
		}
		check(silent.level(Cheat.KILLAURA) >= 60, "Не найдены удары мимо цели:" + levels(silent));

		// Рывок на цель и обратно
		RotationAnalyzer snap = new RotationAnalyzer();
		for (int t = 0; t < 160; t++) {
			boolean strike = t % 14 == 0;
			if (strike) {
				snap.swing(t);
				snap.hit(t, 1);
			}
			snap.sample(t, strike || t % 14 == 1 ? 0 : 100, 10, 0, EYE, 0, one, 1, LIMITS);
		}
		check(snap.level(Cheat.KILLAURA) >= 60, "Не найдены рывки:" + levels(snap));

		// Размашистая атака: четыре удара в одном тике, взгляд на первую цель
		RotationAnalyzer sweep = new RotationAnalyzer();
		Target[] four = {box(1, 0, 3), box(2, 2, 2), box(3, -2, 2), box(4, 3, 0)};
		for (int t = 0; t < 300; t++) {
			if (t % 13 == 0) {
				sweep.swing(t);
				for (int id = 1; id <= 4; id++) {
					sweep.hit(t, id);
				}
			}
			sweep.sample(t, 0, 10, 0, EYE, 0, four, 4, LIMITS);
		}
		check(sweep.level(Cheat.KILLAURA) < 20, "Размашистая атака принята за чит:" + levels(sweep));

		// Три цели вокруг по очереди каждые 6 тиков
		RotationAnalyzer multi = new RotationAnalyzer();
		Target[] around = {box(1, 0, 3), box(2, 2.6, -1.5), box(3, -2.6, -1.5)};
		for (int t = 0; t < 160; t++) {
			int index = t / 6 % 3;
			if (t % 6 == 3) {
				multi.swing(t);
				multi.hit(t, index + 1);
			}
			double x = (around[index].minX() + around[index].maxX()) / 2;
			double z = (around[index].minZ() + around[index].maxZ()) / 2;
			multi.sample(t, quantize(yawTo(x, z)), 10, 0, EYE, 0, around, 3, LIMITS);
		}
		check(multi.level(Cheat.KILLAURA) >= 60, "Не найдены удары по целям вокруг:" + levels(multi));
	}

	private void aimAssist() {
		RotationAnalyzer a = new RotationAnalyzer();
		Target[] one = new Target[1];
		float max = 0;
		for (int t = 0; t < 400; t++) {
			double angle = Math.sin(t * 0.08) * 75;
			one[0] = box(1, -Math.sin(Math.toRadians(angle)) * 3, Math.cos(Math.toRadians(angle)) * 3);
			if (t % 11 == 0) {
				a.swing(t);
			}
			a.sample(t, quantize(angle), 10, 0, EYE, 0, one, 1, LIMITS);
			max = Math.max(max, a.level(Cheat.AIMASSIST));
		}
		check(max >= 60, "Не найдено ровное ведение, максимум " + max + levels(a));
	}

	private void triggerBot() {
		RotationAnalyzer a = new RotationAnalyzer();
		Target[] one = {box(1, 0, 3)};
		float max = 0;
		for (int t = 0; t < 500; t++) {
			// Прицел проходит через цель, удар на первом же тике
			int phase = t % 20;
			if (phase == 10) {
				a.swing(t);
			}
			a.sample(t, phase >= 10 && phase < 14 ? 0 : 40, 10, 0, EYE, 0, one, 1, LIMITS);
			max = Math.max(max, a.level(Cheat.TRIGGERBOT));
		}
		check(max >= 60, "Не найден триггербот, максимум " + max + levels(a));
	}
}
