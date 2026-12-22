package dev.funstaff.tools.config;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.config.Setting.Action;
import dev.funstaff.tools.config.Setting.Bool;
import dev.funstaff.tools.config.Setting.Color;
import dev.funstaff.tools.config.Setting.Key;
import dev.funstaff.tools.config.Setting.Num;
import dev.funstaff.tools.config.Setting.Reason;
import dev.funstaff.tools.config.Setting.Reasons;
import dev.funstaff.tools.config.Setting.Text;
import dev.funstaff.tools.game.Desktop;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.gui.HudEditorScreen;
import dev.funstaff.tools.punish.ReportWriter;
import dev.funstaff.tools.render.Icon;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Все модули и их настройки. */
public final class Modules {
	// Античит
	public static final Num KILLAURA_SENS = sensitivity("killaura_sens");
	public static final Num KILLAURA_ANGLE = new Num("killaura_angle", "Угол удара мимо цели", 40, 20, 90, 1, "°");
	public static final Module KILLAURA = new Module("killaura", "KillAura", "Удары не глядя на цель, рывки прицела, удары по разным целям", Icon.SWORDS, Category.ANTICHEAT, true, true, KILLAURA_SENS, KILLAURA_ANGLE);

	public static final Num AIM_SENS = sensitivity("aim_sens");
	public static final Num AIM_DEVIATION = new Num("aim_deviation", "Допустимый разброс прицела", 1.7, 0.8, 4, 0.1, "°");
	public static final Module AIMASSIST = new Module("aimassist", "AimAssist", "Слишком ровное ведение цели в бою", Icon.MAGNET, Category.ANTICHEAT, true, true, AIM_SENS, AIM_DEVIATION);

	public static final Num TRIGGER_SENS = sensitivity("trigger_sens");
	public static final Num TRIGGER_HITS = new Num("trigger_hits", "Ударов подряд для вывода", 7, 5, 15, 1, "");
	public static final Module TRIGGERBOT = new Module("triggerbot", "TriggerBot", "Мгновенный удар, как только прицел попал на цель", Icon.BOLT, Category.ANTICHEAT, true, true, TRIGGER_SENS, TRIGGER_HITS);

	public static final Num ALERT_LEVEL = new Num("alert_level", "Порог уведомления", 60, 20, 100, 5, "%");
	public static final Num ALERT_COOLDOWN = new Num("alert_cooldown", "Пауза между уведомлениями", 15, 5, 120, 5, "с");
	public static final Bool ALERT_SOUND = new Bool("alert_sound", "Звук", true);
	public static final Module ALERTS = new Module("alerts", "Уведомления", "Ник, тип чита и процент подозрения. Клик телепортирует к игроку", Icon.BELL, Category.ANTICHEAT, true, true, ALERT_LEVEL, ALERT_COOLDOWN, ALERT_SOUND);

	// Наказания
	public static final Key BAN_KEY = new Key("ban_key", "Бинд", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_MIDDLE, false);
	public static final Num BAN_RANGE = new Num("ban_range", "Дальность наведения", 64, 4, 128, 1, "бл.");
	public static final Bool BAN_WALLS = new Bool("ban_walls", "Наводиться сквозь блоки", false);
	public static final Text BAN_COMMAND = new Text("ban_command", "Команда", "/ban {player} {time} {reason}", 200);
	public static final Text BAN_IP_COMMAND = new Text("ban_ip_command", "Команда по IP", "/banip {player} {time} {reason}", 200);
	public static final Reasons BAN_REASONS = new Reasons("ban_reasons", "Причины и сроки, ? спросит срок",
		new Reason("3.1 Использование читов", ""),
		new Reason("3.2 Тим с читером", "10d"),
		new Reason("3.3 Злоупотребление багами", Reason.ASK),
		new Reason("3.4 Лаг-машины и вред серверу", Reason.ASK),
		new Reason("3.5 Передача аккаунта", ""),
		new Reason("3.5.2 Взлом аккаунта", ""),
		new Reason("3.5.3 Обман ради доступа к данным", ""),
		new Reason("3.6 Сделки за реальные деньги", "", true),
		new Reason("4.1 Варп-ловушка", "1d"),
		new Reason("5.1 Злоупотребление правами", Reason.ASK),
		new Reason("5.2 Наказание без доказательств", Reason.ASK)
	).replaces(new Reason("Читы", ""), new Reason("KillAura", ""), new Reason("AimAssist", ""), new Reason("TriggerBot", ""), new Reason("Отказ от проверки", ""));
	public static final Module BAN = new Module("ban", "Бан по бинду", "Наведись на игрока и нажми бинд, затем выбери причину", Icon.BAN, Category.PUNISH, true, true, BAN_KEY, BAN_RANGE, BAN_WALLS, BAN_COMMAND, BAN_IP_COMMAND, BAN_REASONS);

	public static final Key MUTE_BUTTON = new Key("mute_button", "Кнопка мыши", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_LEFT, true);
	public static final Text MUTE_COMMAND = new Text("mute_command", "Команда", "/mute {player} {time} {reason}", 200);
	public static final Text MUTE_IP_COMMAND = new Text("mute_ip_command", "Команда по IP", "/muteip {player} {time} {reason}", 200);
	public static final Reasons MUTE_REASONS = new Reasons("mute_reasons", "Причины и сроки, ? спросит срок",
		new Reason("2.1 Угрозы, вымогательство, рознь", "1h"),
		new Reason("2.2 Оскорбление проекта или КП", "1d"),
		new Reason("2.3 Реклама", "7d", true)
	).replaces(new Reason("Спам", "30m"), new Reason("Оскорбления", "1h"), new Reason("Реклама", "1d"), new Reason("Капс", "15m"));
	public static final Module MUTE = new Module("mute", "Мут из чата", "Нажми на ник в открытом чате и выбери причину", Icon.MUTE, Category.PUNISH, true, true, MUTE_BUTTON, MUTE_COMMAND, MUTE_IP_COMMAND, MUTE_REASONS);

	public static final Text DUPEIP_COMMAND = new Text("dupeip_command", "Команда", "/dupeip {player}", 200);
	public static final Num DUPEIP_WAIT = new Num("dupeip_wait", "Собирать ответ сервера", 3, 1, 15, 1, "с");
	public static final Module DUPEIP = new Module("dupeip", "DupeIP", "Вкладка в меню наказаний: аккаунты с того же IP", Icon.SEARCH, Category.PUNISH, true, true, DUPEIP_COMMAND, DUPEIP_WAIT);

	public static final Num BAN_COOLDOWN = new Num("ban_cooldown", "КД на бан", 190, 5, 600, 5, "с");
	public static final Bool BAN_TIMER_SOUND = new Bool("ban_timer_sound", "Звук, когда КД вышло", true);
	public static final Module BAN_TIMER = new Module("ban_timer", "Таймер бана", "Отсчёт КД в HUD и уведомление, когда снова можно банить", Icon.CLOCK, Category.PUNISH, true, true, BAN_COOLDOWN, BAN_TIMER_SOUND, editor());

	public static final Text REPORT_TEMPLATE = new Text("report_template", "Шаблон, \\n переносит строку", "Ник: {player}\\nПричина: {reason}\\nДата: {date}", 300);
	public static final Text REPORT_BAN_WORDS = new Text("report_ban_words", "Команды бана", "ban, tempban, banip, ban-ip, ipban", 200);
	public static final Text REPORT_MUTE_WORDS = new Text("report_mute_words", "Команды мута", "mute, tempmute, ipmute, muteip, mute-ip", 200).replaces("mute, tempmute, ipmute");
	public static final Module REPORT = new Module("report", "Авто-отчёт", "Пишет каждый бан и мут в bans.txt и mutes.txt", Icon.FILE, Category.PUNISH, true, true, REPORT_TEMPLATE, REPORT_BAN_WORDS, REPORT_MUTE_WORDS, new Action("report_open", "Папка с отчётами", "Открыть", ReportWriter::openFolder));

	// Чат
	public static final Text SPEC_WORDS = new Text("spec_words", "Слова", "spec, спек", 200);
	public static final Key SPEC_KEY = new Key("spec_key", "Бинд: принять последнее", Desktop.KEYBOARD, InputConstants.KEY_Y, false);
	public static final Num SPEC_COOLDOWN = new Num("spec_cooldown", "Пауза на одного игрока", 10, 0, 120, 5, "с");
	public static final Bool SPEC_SOUND = new Bool("spec_sound", "Звук", true);
	public static final Module SPEC = new Module("spec", "Spec-уведомления", "Показывает, кто просит спек. Клик телепортирует к игроку", Icon.EYE, Category.CHAT, true, true, SPEC_WORDS, SPEC_KEY, SPEC_COOLDOWN, SPEC_SOUND);

	public static final Text TP_COMMAND = new Text("tp_command", "Команда телепорта", "/tp {player}", 200);
	public static final Bool TP_SPECTATOR = new Bool("tp_spectator", "Включать режим наблюдателя", true);
	public static final Text TP_GAMEMODE = new Text("tp_gamemode", "Команда режима", "/gm 3", 200);
	public static final Module TELEPORT = new Module("teleport", "Телепорт к игроку", "Команды, которые отправляет клик по уведомлению", Icon.TELEPORT, Category.CHAT, false, true, TP_COMMAND, TP_SPECTATOR, TP_GAMEMODE);

	// Подключение
	public static final Text VANISH_COMMAND = new Text("vanish_command", "Команда", "/vanish", 200);
	public static final Num VANISH_DELAY = new Num("vanish_delay", "Задержка после входа", 2, 0, 30, 1, "с");
	public static final Module AUTOVANISH = new Module("autovanish", "AutoVanish", "Сам включает ваниш при входе на сервер", Icon.EYE_OFF, Category.SERVER, true, true, VANISH_COMMAND, VANISH_DELAY);

	public static final Num QUEUE_GAP = new Num("queue_gap", "Пауза между командами", 5, 1, 40, 1, "т.");
	public static final Module COMMANDS = new Module("commands", "Очередь команд", "Пауза, чтобы сервер не принял команды мода за спам", Icon.CLOCK, Category.SERVER, false, true, QUEUE_GAP);

	// HUD
	public static final Text MARK_NAME = new Text("mark_name", "Название", "FunStaffTools", 32);
	public static final Bool MARK_FPS = new Bool("mark_fps", "FPS", true);
	public static final Bool MARK_PING = new Bool("mark_ping", "Пинг", true);
	public static final Bool MARK_TIME = new Bool("mark_time", "Время", true);
	public static final Module WATERMARK = new Module("watermark", "Watermark", "Название мода, FPS, пинг и время", Icon.GAUGE, Category.DESIGN, true, true, MARK_NAME, MARK_FPS, MARK_PING, MARK_TIME, editor());

	public static final Bool VANISH_ONLY_ON = new Bool("vanish_only_on", "Показывать только в ванише", false);
	public static final Text VANISH_ALIASES = new Text("vanish_aliases", "Команды ваниша", "vanish, v", 200);
	public static final Text VANISH_TOPIC = new Text("vanish_topic", "Сообщение сервера содержит", "vanish, ваниш, невидим", 200);
	public static final Text VANISH_ON = new Text("vanish_on", "Слова включения", "включ, enabled, now vanished", 200);
	public static final Text VANISH_OFF = new Text("vanish_off", "Слова выключения", "выключ, отключ, disabled, no longer", 200);
	public static final Module VANISH_HUD = new Module("vanish_hud", "Индикатор Vanish", "Показывает, включён ли ваниш", Icon.EYE_OFF, Category.DESIGN, true, true, VANISH_ONLY_ON, VANISH_ALIASES, VANISH_TOPIC, VANISH_ON, VANISH_OFF, editor());

	public static final Num SUSPECT_ROWS = new Num("suspect_rows", "Строк в списке", 5, 1, 10, 1, "");
	public static final Num SUSPECT_LEVEL = new Num("suspect_level", "Показывать от", 25, 5, 100, 5, "%");
	public static final Module SUSPECTS = new Module("suspects", "Подозреваемые", "Игроки с наибольшим подозрением", Icon.TARGET, Category.DESIGN, true, true, SUSPECT_ROWS, SUSPECT_LEVEL, editor());

	public static final Module KEYBINDS = new Module("keybinds", "Бинды", "Список действующих биндов мода", Icon.KEYBOARD, Category.DESIGN, true, true, editor());

	public static final Num NOTIFY_TIME = new Num("notify_time", "Время окна и бинда", 12, 3, 60, 1, "с");
	public static final Num NOTIFY_LIMIT = new Num("notify_limit", "Одновременно на экране", 4, 1, 8, 1, "");
	public static final Bool NOTIFY_WINDOW = new Bool("notify_window", "Показывать ещё и окно на экране", false);
	public static final Module NOTIFICATIONS = new Module("notifications", "Вид уведомлений", "Окно на экране вдобавок к строке в чате", Icon.BELL, Category.DESIGN, false, true, NOTIFY_WINDOW, NOTIFY_TIME, NOTIFY_LIMIT, editor());

	// Тема
	public static final Color ACCENT = new Color("accent", "Цвет акцента", 0xF0705A);
	public static final Num OPACITY = new Num("opacity", "Плотность фона меню", 90, 40, 100, 1, "%");
	public static final Num HUD_OPACITY = new Num("hud_opacity", "Плотность фона HUD", 85, 20, 100, 1, "%");
	public static final Module COLORS = new Module("colors", "Цвета", "Акцент и прозрачность", Icon.PALETTE, Category.DESIGN, false, true, ACCENT, OPACITY, HUD_OPACITY);

	public static final Key MENU_KEY = new Key("menu_key", "Открыть меню", Desktop.KEYBOARD, InputConstants.KEY_RSHIFT, false);
	public static final Num MENU_SCALE = new Num("menu_scale", "Масштаб меню", 1.25, 0.75, 2.5, 0.05, "×");
	public static final Num HUD_SCALE = new Num("hud_scale", "Масштаб HUD", 1.15, 0.75, 2.5, 0.05, "×");
	public static final Bool BLUR = new Bool("blur", "Размытие за меню", true);
	public static final Bool ANIMATIONS = new Bool("animations", "Анимации", true);
	public static final Module INTERFACE = new Module("interface", "Интерфейс", "Бинд меню, масштаб, размытие и анимации", Icon.SLIDERS, Category.DESIGN, false, true, MENU_KEY, MENU_SCALE, HUD_SCALE, BLUR, ANIMATIONS);

	public static final List<Module> ALL = List.of(
		KILLAURA, AIMASSIST, TRIGGERBOT, ALERTS, BAN, MUTE, DUPEIP, BAN_TIMER, REPORT, SPEC, TELEPORT, AUTOVANISH, COMMANDS,
		WATERMARK, VANISH_HUD, SUSPECTS, KEYBINDS, NOTIFICATIONS, COLORS, INTERFACE
	);

	private Modules() {
	}

	private static Num sensitivity(String id) {
		return new Num(id, "Чувствительность", 100, 50, 200, 5, "%");
	}

	private static Action editor() {
		return new Action("editor", "Расположение на экране", "Изменить", () -> Game.setScreen(Minecraft.getInstance(), new HudEditorScreen()));
	}
}
