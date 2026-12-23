package dev.funstaff.tools.test;

import static dev.funstaff.tools.test.LogicTest.check;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.FunStaffTools;
import dev.funstaff.tools.chat.ChatNotice;
import dev.funstaff.tools.chat.ColoredLine;
import dev.funstaff.tools.chat.DupeIp;
import dev.funstaff.tools.chat.VanishTracker;
import dev.funstaff.tools.config.Category;
import dev.funstaff.tools.config.ConfigStore;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.detect.Cheat;
import dev.funstaff.tools.detect.DetectorService;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.gui.ClickGuiScreen;
import dev.funstaff.tools.gui.HudEditorScreen;
import dev.funstaff.tools.gui.PunishScreen;
import dev.funstaff.tools.hud.HudElement;
import dev.funstaff.tools.hud.HudManager;
import dev.funstaff.tools.hud.Notifications;
import dev.funstaff.tools.punish.BanCooldown;
import dev.funstaff.tools.punish.PunishType;
import dev.funstaff.tools.punish.ReportWriter;
import dev.funstaff.tools.render.BatchCounter;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Renderer2D;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

/** Проверка в настоящем клиенте: бинды, чат, команды, отчёт, меню. Снимки лежат в build/run/<часть>/screenshots. */
public final class GameTest implements FabricClientGameTest {
	private static final int WIDTH = 1600;
	private static final int HEIGHT = 900;
	private static final int DUMMY = 900001;
	private static final String NAME = "Cheater_1";
	private final List<String> sent = new CopyOnWriteArrayList<>();
	private ClientGameTestContext context;
	private TestInput input;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		this.input = context.getInput();
		ClientSendMessageEvents.COMMAND.register(this.sent::add);
		this.input.resizeWindow(WIDTH, HEIGHT);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(60);
			this.spawnDummy();
			context.waitTicks(5);
			context.takeScreenshot("01-hud");
			if (LogicTest.runs("Moderation")) {
				this.ban();
				this.banTimer();
				this.rules();
				this.dupeIp(world);
				this.mute(world);
				this.spec(world);
				this.vanish(world);
				this.suspects();
			}
			if (LogicTest.runs("Interface")) {
				this.icon();
				this.noticeTheme();
				this.drawCalls();
				this.animations();
				this.menu();
				this.rebind();
				this.editor();
				this.dragInChat();
				this.config();
				this.smallWindow();
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private void lookAt(float yaw, float pitch) {
		this.context.runOnClient(minecraft -> {
			minecraft.player.setYRot(yaw);
			minecraft.player.setXRot(pitch);
		});
	}

	private void spawnDummy() {
		this.lookAt(0, 0);
		this.context.runOnClient(minecraft -> {
			RemotePlayer dummy = new RemotePlayer(minecraft.level, new GameProfile(UUID.nameUUIDFromBytes(NAME.getBytes()), NAME));
			dummy.setId(DUMMY);
			double x = minecraft.player.getX();
			double y = minecraft.player.getY();
			double z = minecraft.player.getZ() + 6;
			dummy.getPositionCodec().setBase(new net.minecraft.world.phys.Vec3(x, y, z));
			GameDriver.place(dummy, x, y, z, 180);
			minecraft.level.addEntity(dummy);
		});
	}

	private void ban() throws IOException {
		Path file = ReportWriter.folder().resolve("bans.txt");
		String before = Files.exists(file) ? Files.readString(file) : "";
		this.input.pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE);
		this.context.waitForScreen(PunishScreen.class);
		this.context.waitTicks(10);
		this.context.takeScreenshot("02-ban");
		// Первая причина: под заголовком и вкладками
		float unit = Modules.MENU_SCALE.getFloat() * HEIGHT / 1080F;
		float height = 104 + Math.min(Modules.BAN_REASONS.get().size(), 7) * 34 + 52;
		this.click(WIDTH / 2F, HEIGHT / 2F + (-height / 2 + 104 + 15) * unit);
		this.context.waitTicks(10);
		check(this.sent.contains("ban " + NAME + " 3.1 Использование читов"), "Команда бана не ушла: " + this.sent);
		this.context.waitTicks(10);
		String added = Files.readString(file).substring(before.length());
		check(added.startsWith("Ник: " + NAME) && added.contains("Причина: 3.1 Использование читов") && added.contains("Дата: "), "Неверный отчёт: " + added);
		this.lookAt(90, 0);
		this.context.waitTicks(2);
		this.input.pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE);
		this.context.waitTicks(10);
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) == null), "Меню открылось без цели");
		this.lookAt(0, 0);
	}

	/** Таймер уже запущен баном из меню. */
	private void banTimer() {
		int first = this.context.computeOnClient(minecraft -> BanCooldown.seconds());
		check(first > 150 && first <= 190, "Таймер бана не запустился: " + first);
		this.context.takeScreenshot("02-ban-timer");
		this.context.waitTicks(30);
		this.command("ban " + NAME + " ещё раз");
		int second = this.context.computeOnClient(minecraft -> BanCooldown.seconds());
		check(second < first, "Бан во время КД перезапустил таймер: " + first + " " + second);

		this.context.runOnClient(minecraft -> Modules.BAN_COOLDOWN.set(5));
		this.context.waitFor(minecraft -> BanCooldown.seconds() == 0, 400);
		this.context.waitTicks(12);
		this.context.takeScreenshot("02-ban-ready");
		// Мут таймер не трогает, а бан по IP из чата запускает
		this.command("mute " + NAME + " 1h спам");
		check(this.context.computeOnClient(minecraft -> BanCooldown.seconds()) == 0, "Мут запустил таймер бана");
		this.command("banip " + NAME + " 3.6");
		check(this.context.computeOnClient(minecraft -> BanCooldown.seconds()) > 0, "Бан из чата не запустил таймер");
		this.context.runOnClient(minecraft -> Modules.BAN_TIMER.setEnabled(false));
		this.context.waitTicks(2);
		this.command("ban " + NAME);
		check(this.context.computeOnClient(minecraft -> BanCooldown.seconds()) == 0, "Выключенный таймер работает");
		this.context.runOnClient(minecraft -> {
			Modules.BAN_TIMER.setEnabled(true);
			Modules.BAN_COOLDOWN.set(190);
		});
	}

	private void command(String command) {
		this.context.runOnClient(minecraft -> minecraft.player.connection.sendCommand(command));
		this.context.waitTicks(2);
	}

	/** Правила со сроком, без срока и по IP. */
	private void rules() {
		this.sent.clear();
		float unit = Modules.MENU_SCALE.getFloat() * HEIGHT / 1080F;
		float top = HEIGHT / 2F - (104 + 7 * 34 + 52) / 2F * unit;
		this.openPunish(PunishType.BAN);
		this.click(WIDTH / 2F, top + (104 + 2 * 34 + 15) * unit);
		this.context.waitTicks(5);
		this.context.takeScreenshot("02-ban-time");
		// «Выдать» и Enter без срока ничего не отправляют
		this.click(WIDTH / 2F + (170 - 16 - 35) * unit, top + (104 + 7 * 34 + 12 + 13) * unit);
		this.context.waitTicks(20);
		check(this.sent.isEmpty() && this.context.computeOnClient(minecraft -> Game.screen(minecraft) instanceof PunishScreen), "Бан ушёл без срока: " + this.sent);
		this.click(WIDTH / 2F, top + (104 + 2 * 34 + 15) * unit);
		this.input.typeChars("5d");
		this.input.pressKey(InputConstants.KEY_RETURN);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("ban " + NAME + " 5d 3.3 Злоупотребление багами")), "Бан со своим сроком: " + this.sent);

		this.sent.clear();
		this.openPunish(PunishType.BAN);
		this.click(WIDTH / 2F, top + (104 + 3 * 34 + 15) * unit);
		this.input.typeChars("навсегда");
		this.input.pressKey(InputConstants.KEY_RETURN);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("ban " + NAME + " 3.4 Лаг-машины и вред серверу")), "Бан навсегда: " + this.sent);

		this.sent.clear();
		float muteTop = HEIGHT / 2F - (104 + 3 * 34 + 52) / 2F * unit;
		this.openPunish(PunishType.MUTE);
		this.click(WIDTH / 2F, muteTop + (104 + 2 * 34 + 15) * unit);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("muteip " + NAME + " 7d 2.3 Реклама")), "Мут по IP: " + this.sent);

		this.sent.clear();
		this.openPunish(PunishType.BAN);
		this.context.runOnClient(minecraft -> Game.screen(minecraft).mouseScrolled(0, 0, 0, -10));
		this.context.waitTicks(20);
		this.context.takeScreenshot("02-ban-scrolled");
		// Прокручено до конца: 3.6 четвёртая сверху
		this.click(WIDTH / 2F, top + (104 + 3 * 34 + 15) * unit);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("banip " + NAME + " 3.6 Сделки за реальные деньги")), "Бан по IP: " + this.sent);
		this.sent.clear();
	}

	/** Вкладка DupeIP: команда уходит один раз, ответ собирается только в отведённое время. */
	private void dupeIp(TestSingleplayerContext world) {
		int wait = Modules.DUPEIP_WAIT.getInt() * 20;
		List<String> once = List.of("dupeip " + NAME);
		float unit = Modules.MENU_SCALE.getFloat() * HEIGHT / 1080F;
		float tabs = HEIGHT / 2F + (-(104 + 7 * 34 + 52) / 2F + 62 + 15) * unit;
		float tabX = WIDTH / 2F + 105 * unit;
		this.openPunish(PunishType.BAN);
		this.click(tabX, tabs);
		this.context.waitTicks(10);
		check(this.sent.equals(once), "DupeIP не отправлен: " + this.sent);
		this.context.takeScreenshot("02-dupeip-wait");
		this.dupeAnswer(world, 8, "{text:'zarabotok40',color:'green'},{text:', zarabotok39, zarabotok38, zarabotok37',color:'gray'},{text:', zarabotok36, zarabotok35',color:'red'},{text:', zarabotok34, zarabotok33',color:'yellow'}");
		this.context.waitTicks(15);
		this.context.takeScreenshot("02-dupeip");
		// Пока окно открыто, возврат на вкладку не шлёт команду заново, а кнопка шлёт
		float height = this.dupeHeight();
		float top = HEIGHT / 2F - (104 + height + 52) / 2 * unit;
		this.click(WIDTH / 2F - 105 * unit, top + 77 * unit);
		this.context.waitTicks(20);
		this.click(tabX, tabs);
		this.context.waitTicks(20);
		check(this.sent.equals(once), "Возврат на вкладку повторил команду: " + this.sent);
		this.click(WIDTH / 2F, top + (104 + height + 12 + 13) * unit);
		this.context.waitTicks(10);
		check(this.sent.size() == 2, "«Проверить снова» не сработало: " + this.sent);
		StringBuilder names = new StringBuilder("Alt_0");
		for (int i = 1; i < 90; i++) {
			names.append(", Alt_").append(i);
		}
		this.dupeAnswer(world, 90, "{text:'" + names + "',color:'gray'}");
		this.context.waitTicks(20);
		this.context.runOnClient(minecraft -> Game.screen(minecraft).mouseScrolled(0, 0, 0, -30));
		this.context.waitTicks(20);
		this.context.takeScreenshot("02-dupeip-long");
		this.closePunish();
		this.context.waitTicks(wait);

		// Ники двумя сообщениями с кодами §, вокруг чужие строки
		DupeIp check = this.context.computeOnClient(minecraft -> DupeIp.start(NAME));
		this.context.waitTicks(10);
		say(world, "'Игрок зашёл'");
		say(world, "'Scanning Alt_1.\\n[Online] [Offline] [Banned] [IPBanned] (3)'");
		say(world, "'Анти-Чит » zarabotok39 не прошёл проверку Hitboxes (x1) , type=armor_stand'");
		say(world, "'§aAlt_1§7, Alt_2,'");
		this.context.waitTicks(5);
		this.context.runOnClient(minecraft -> check(!check.isDone(), "Проверка закончилась раньше последнего ника"));
		say(world, "'§cAlt_3'");
		say(world, "'Alt_4'");
		this.context.waitTicks(5);
		this.context.runOnClient(minecraft -> {
			check(check.isDone(), "Проверка не закончилась после последнего ника");
			List<String> lines = check.lines().stream().map(ColoredLine::text).toList();
			check(lines.equals(List.of("Scanning Alt_1.", "[Online] [Offline] [Banned] [IPBanned] (3)", "Alt_1, Alt_2,", "Alt_3")), "Неверный ответ: " + lines);
			int[] colors = check.lines().get(2).colors();
			check(colors[0] == 0xFF55FF55 && colors[7] == 0xFFAAAAAA && check.lines().get(3).colors()[0] == 0xFFFF5555 && check.lines().get(0).colors()[0] == 0, "Неверные цвета: " + Arrays.toString(colors));
		});

		// Без ответа проверка заканчивается по времени и не берёт чужие строки
		DupeIp silent = this.context.computeOnClient(minecraft -> DupeIp.start(NAME));
		this.context.waitTicks(10);
		say(world, "'Игрок вышел'");
		this.context.waitTicks(wait + 5);
		this.context.runOnClient(minecraft -> {
			check(silent.isDone() && silent.lines().isEmpty(), "Чужие строки в ответе: " + silent.lines());
			Modules.DUPEIP_COMMAND.set("");
			DupeIp empty = DupeIp.start(NAME);
			check(empty.isDone() && empty.isEmptyCommand(), "Пустая команда ждёт ответ");
			Modules.DUPEIP_COMMAND.set("/dupeip {player}");
			Modules.DUPEIP.setEnabled(false);
		});

		// Выключенный модуль убирает вкладку: на её месте «Мут»
		this.sent.clear();
		this.openPunish(PunishType.BAN);
		this.click(tabX, tabs);
		this.context.waitTicks(20);
		this.context.takeScreenshot("02-dupeip-off");
		check(this.sent.isEmpty(), "Выключенный DupeIP отправил команду: " + this.sent);
		this.context.runOnClient(minecraft -> Modules.DUPEIP.setEnabled(true));
		this.closePunish();
	}

	/** Ответ в том виде, как его пишет сервер, с посторонней строкой в конце. */
	private void dupeAnswer(TestSingleplayerContext world, int count, String names) {
		say(world, "'Scanning " + NAME + ".'");
		say(world, "['[',{text:'Online',color:'gold'},'] [',{text:'Offline',color:'gray'},'] [',{text:'Banned',color:'red'},'] [',{text:'IPBanned',color:'yellow'},'] ',{text:'(" + count + ")',color:'gray'}]");
		say(world, "['Анти-Чит » zarabotok39 не прошёл проверку Hitboxes (x1) , type=armor_stand']");
		say(world, "[''," + names + "]");
	}

	private static void say(TestSingleplayerContext world, String text) {
		world.getServer().runCommand("tellraw @a " + text.replace("text:", "\"text\":").replace("color:", "\"color\":").replace('\'', '"'));
	}

	/** Ответ занимает 5 строк. */
	private float dupeHeight() {
		return 5 * 19 + 16;
	}

	private void closePunish() {
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(10);
	}

	private void openPunish(PunishType type) {
		this.context.setScreen(() -> new PunishScreen(NAME, type));
		this.context.waitTicks(12);
	}

	private void mute(TestSingleplayerContext world) {
		world.getServer().runCommand("tellraw @a \"[VIP] " + NAME + ": купите у меня алмазы\"");
		this.context.waitTicks(5);
		this.input.pressKey(options -> options.keyChat);
		this.context.waitForScreen(ChatScreen.class);
		this.context.waitTicks(3);
		int scale = this.context.computeOnClient(minecraft -> (int) minecraft.getWindow().getGuiScale());
		int nick = this.context.computeOnClient(minecraft -> minecraft.font.width("[VIP] Che"));
		// Нижняя строка чата: 40 px от низа, сама строка 9 px
		this.click((4 + nick) * scale, HEIGHT - (40 + 5) * scale);
		this.context.waitForScreen(PunishScreen.class);
		this.context.waitTicks(10);
		this.context.takeScreenshot("03-mute");
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(10);
	}

	private void spec(TestSingleplayerContext world) {
		this.sent.clear();
		world.getServer().runCommand("tellraw @a \"" + NAME + ": дайте спек пожалуйста\"");
		this.context.waitTicks(20);
		this.context.takeScreenshot("04-spec");
		this.input.pressKey(options -> options.keyChat);
		this.context.waitForScreen(ChatScreen.class);
		this.context.waitTicks(3);
		int scale = this.context.computeOnClient(minecraft -> (int) minecraft.getWindow().getGuiScale());
		List<FormattedCharSequence> lines = this.context.computeOnClient(minecraft -> minecraft.font.split(
			ChatNotice.build(NAME, NAME + " пишет спек", "Клик: телепорт к игроку"), 320));
		// Ник в первой строке уведомления: телепорт, а не меню мута
		int nick = this.context.computeOnClient(minecraft -> minecraft.font.width(Component.literal(Modules.MARK_NAME.get()).withStyle(ChatFormatting.BOLD)) + minecraft.font.width(" --> Che"));
		this.click((4 + nick) * scale, HEIGHT - (40 + 5 + 9 * (lines.size() - 1)) * scale);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("gm 3", "tp " + NAME)), "Неверные команды телепорта: " + this.sent);
		// Правее текста строки клик ничего не делает
		this.sent.clear();
		int width = this.context.computeOnClient(minecraft -> minecraft.font.width(lines.getLast()));
		this.click((4 + width + 12) * scale, HEIGHT - 45 * scale);
		this.context.waitTicks(20);
		check(this.sent.isEmpty(), "Клик мимо текста сработал: " + this.sent);
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(3);

		// Бинд и окно на экране, если его включить
		this.context.runOnClient(minecraft -> {
			Modules.NOTIFY_WINDOW.set(true);
			Notifications.player(Icon.EYE, NAME, NAME + " пишет спек", "Клик: телепорт к игроку", false);
		});
		this.context.waitTicks(20);
		this.context.takeScreenshot("04-spec-window");
		this.input.pressKey(options -> options.keyChat);
		this.context.waitForScreen(ChatScreen.class);
		this.context.waitTicks(3);
		float[] at = this.context.computeOnClient(minecraft -> {
			HudElement element = HudManager.ELEMENTS.getLast();
			float unit = HudManager.unit();
			float x = HudManager.left(element, Renderer2D.INSTANCE, minecraft.getWindow().getGuiScaledWidth() / unit, false);
			float y = HudManager.top(element, Renderer2D.INSTANCE, minecraft.getWindow().getGuiScaledHeight() / unit, false);
			return new float[]{(x + 100) * unit * scale, (y + 20) * unit * scale};
		});
		this.click(at[0], at[1]);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("gm 3", "tp " + NAME)), "Клик по окну не сработал: " + this.sent);
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(3);
		this.sent.clear();
		this.context.runOnClient(minecraft -> {
			Modules.NOTIFY_WINDOW.set(false);
			Notifications.player(Icon.EYE, NAME, NAME + " пишет спек", "Клик: телепорт к игроку", false);
		});
		this.input.pressKey(InputConstants.KEY_Y);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("gm 3", "tp " + NAME)), "Бинд не сработал: " + this.sent);
	}

	private void vanish(TestSingleplayerContext world) {
		this.sent.clear();
		this.context.runOnClient(minecraft -> VanishTracker.sendVanish());
		this.context.waitTicks(10);
		check(this.sent.equals(List.of("vanish")), "Ваниш не отправлен: " + this.sent);
		check(this.context.computeOnClient(minecraft -> VanishTracker.isVanished()), "Индикатор не включился");
		world.getServer().runCommand("tellraw @a \"Режим ваниш выключен\"");
		this.context.waitTicks(5);
		check(!this.context.computeOnClient(minecraft -> VanishTracker.isVanished()), "Индикатор не выключился");

		// AutoVanish: в одиночной игре молчит, на сервере шлёт команду один раз после задержки
		this.sent.clear();
		int delay = Modules.VANISH_DELAY.getInt() * 20;
		this.context.runOnClient(minecraft -> VanishTracker.onJoin(true));
		this.context.waitTicks(delay + 10);
		check(this.sent.isEmpty(), "AutoVanish сработал в одиночной игре: " + this.sent);
		this.context.runOnClient(minecraft -> {
			Modules.AUTOVANISH.setEnabled(false);
			VanishTracker.onJoin(false);
			Modules.AUTOVANISH.setEnabled(true);
		});
		this.context.waitTicks(delay + 10);
		check(this.sent.isEmpty(), "Выключенный AutoVanish сработал: " + this.sent);
		this.context.runOnClient(minecraft -> VanishTracker.onJoin(false));
		this.context.waitTicks(delay / 2);
		check(this.sent.isEmpty(), "AutoVanish не выждал задержку: " + this.sent);
		this.context.waitTicks(delay);
		check(this.sent.equals(List.of("vanish")), "AutoVanish не сработал: " + this.sent);
		this.context.runOnClient(minecraft -> VanishTracker.reset());
	}

	/** Манекен бьёт игрока, глядя в другую сторону: проверяется вся цепочка до уведомления. */
	private void suspects() {
		for (int i = 0; i < 90; i++) {
			boolean strike = i % 12 == 0;
			this.context.runOnClient(minecraft -> {
				Entity dummy = minecraft.level.getEntity(DUMMY);
				double x = minecraft.player.getX();
				double z = minecraft.player.getZ() + 3;
				dummy.getPositionCodec().setBase(new net.minecraft.world.phys.Vec3(x, minecraft.player.getY(), z));
				GameDriver.place(dummy, x, minecraft.player.getY(), z, 0);
				DetectorService.INSTANCE.onRotation(dummy, 0, 0);
				if (strike) {
					DetectorService.INSTANCE.onSwing(dummy);
					DetectorService.INSTANCE.onHit(dummy, minecraft.player);
				}
			});
			this.context.waitTick();
		}
		var suspects = this.context.computeOnClient(minecraft -> DetectorService.INSTANCE.suspects());
		check(suspects.size() == 1 && suspects.getFirst().cheat() == Cheat.KILLAURA && suspects.getFirst().level() >= 60, "Чит не найден: " + suspects);
		this.context.takeScreenshot("05-suspect");
	}

	/** Строка в чате следует за акцентом темы. */
	private void noticeTheme() {
		this.context.runOnClient(minecraft -> {
			int accent = Modules.ACCENT.get();
			for (int color : new int[]{accent, 0x3FBF7F}) {
				Modules.ACCENT.set(color);
				Component arrow = ChatNotice.build(NAME, NAME + " пишет спек", "Клик").getSiblings().stream().filter(c -> c.getString().contains("-->")).findFirst().orElseThrow();
				check(arrow.getStyle().getColor().getValue() == color, "Цвет строки не из темы: " + arrow.getStyle().getColor());
				Notifications.player(Icon.EYE, NAME, NAME + " пишет спек", "Клик: телепорт к игроку", false);
			}
			Modules.ACCENT.set(accent);
		});
		this.context.waitTicks(5);
		this.context.takeScreenshot("05-notice-theme");
	}

	private void icon() {
		var mod = FabricLoader.getInstance().getModContainer(FunStaffTools.ID).orElseThrow();
		String path = mod.getMetadata().getIconPath(128).orElseThrow();
		check(mod.findPath(path).isPresent(), "Нет файла иконки " + path);
	}

	private void menu() {
		this.input.pressKey(InputConstants.KEY_RSHIFT);
		this.context.waitForScreen(ClickGuiScreen.class);
		float unit = Modules.MENU_SCALE.getFloat() * HEIGHT / 1080F;
		float left = WIDTH / 2F - 380 * unit;
		float top = HEIGHT / 2F - 240 * unit;
		float y = 62 + 12;
		String group = "";
		for (Category category : Category.values()) {
			if (!category.group.equals(group)) {
				y += group.isEmpty() ? 12 : 24;
				group = category.group;
			}
			this.click(left + 80 * unit, top + (y + 15) * unit);
			this.input.setCursorPos(5, 5);
			this.context.waitTicks(12);
			this.context.takeScreenshot("06-menu-" + category.name().toLowerCase());
			y += 32;
		}
		// Вкладка «Наказания»: выключатель и настройки первой карточки
		this.click(left + 80 * unit, top + (62 + 12 + 12 + 15) * unit);
		this.context.waitTicks(2);
		this.click(left + (170 + 18 + 272 - 26) * unit, top + (62 + 4 + 19) * unit);
		this.context.waitTicks(2);
		check(!Modules.BAN.isEnabled(), "Выключатель не сработал");
		this.click(left + (170 + 18 + 272 - 26) * unit, top + (62 + 4 + 19) * unit);
		this.context.waitTicks(2);
		check(Modules.BAN.isEnabled(), "Выключатель не включился обратно");
		this.click(left + (170 + 18 + 60) * unit, top + (62 + 4 + 40) * unit);
		this.context.waitTicks(12);
		this.context.takeScreenshot("07-settings");
		this.input.scroll(-20);
		this.context.waitTicks(15);
		this.context.takeScreenshot("08-settings-scrolled");
		this.click(left + 80 * unit, top + (174 + 15) * unit);
		this.context.waitTicks(2);
		this.click(left + (170 + 18 + 60) * unit, top + (62 + 4 + 132 + 40) * unit);
		this.context.waitTicks(12);
		this.context.takeScreenshot("08-notify-settings");
		// TestInput шлёт клавиши без модификаторов. Код символа здесь от русской раскладки
		this.context.runOnClient(minecraft -> GameDriver.pressShortcut(Game.screen(minecraft), InputConstants.KEY_F, 'а'));
		this.input.typeChars("ваниш");
		this.context.waitTicks(10);
		this.context.takeScreenshot("09-search");
		check(this.context.computeOnClient(minecraft -> TextMode.matches(minecraft, true)), "Игра не присылает символы в поле поиска");
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) instanceof ClickGuiScreen), "Поиск закрыл меню");
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(2);
		check(this.context.computeOnClient(minecraft -> TextMode.matches(minecraft, false)), "Ввод текста не выключился");
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(10);
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) == null), "Меню не закрылось");
	}

	private void editor() {
		this.context.setScreen(HudEditorScreen::new);
		this.context.waitTicks(12);
		this.context.takeScreenshot("10-editor");
		HudElement mark = HudManager.ELEMENTS.getFirst();
		this.input.setCursorPos(40, 20);
		this.context.waitTicks(2);
		this.input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(2);
		this.input.setCursorPos(500, 300);
		this.context.waitTicks(3);
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		check(mark.x() > 0.2F && mark.y() > 0.2F, "Элемент не перетащился: " + mark.x() + " " + mark.y());
		this.context.runOnClient(minecraft -> {
			mark.setX(0);
			mark.setY(0);
			Game.setScreen(minecraft, null);
		});
	}

	/** Весь HUD должен собираться в одну пачку, то есть в один draw call. */
	private void drawCalls() {
		this.context.runOnClient(minecraft -> {
			Renderer2D r = Renderer2D.INSTANCE;
			long[] times = new long[2000];
			for (int i = 0; i < times.length; i++) {
				BatchCounter canvas = new BatchCounter();
				long start = System.nanoTime();
				r.begin(canvas, HudManager.unit());
				HudManager.draw(r, 1391, 782, 0.01F, true);
				r.end();
				times[i] = System.nanoTime() - start;
				check(canvas.batches == 1, "HUD разбит на пачки: " + canvas.batches);
			}
			Arrays.sort(times);
			System.out.println("HUD: одна пачка, медиана " + times[times.length / 2] / 1000F + " мкс на кадр");
		});
	}

	/** Кадры открытия и закрытия, быстрый клик во время открытия и режим без анимаций. */
	private void animations() {
		this.context.runOnClient(minecraft -> Game.setScreen(minecraft, new ClickGuiScreen()));
		this.context.waitTicks(2);
		this.context.takeScreenshot("14-opening");
		this.context.waitTicks(10);
		this.context.runOnClient(minecraft -> Game.screen(minecraft).onClose());
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) instanceof ClickGuiScreen), "Закрытие без анимации");
		this.context.waitTicks(10);
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) == null), "Меню не закрылось после анимации");

		// Причина выбирается один раз, даже если кликнуть дважды, пока окно закрывается
		this.sent.clear();
		this.context.runOnClient(minecraft -> Game.setScreen(minecraft, new PunishScreen(NAME, PunishType.BAN)));
		this.context.waitTicks(1);
		float unit = Modules.MENU_SCALE.getFloat() * HEIGHT / 1080F;
		float height = 104 + Math.min(Modules.BAN_REASONS.get().size(), 7) * 34 + 52;
		this.input.setCursorPos(WIDTH / 2F, HEIGHT / 2F + (-height / 2 + 104 + 15) * unit);
		this.input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(20);
		check(this.sent.equals(List.of("ban " + NAME + " 3.1 Использование читов")), "Двойной клик: " + this.sent);

		this.context.runOnClient(minecraft -> {
			Modules.ANIMATIONS.set(false);
			Game.setScreen(minecraft, new ClickGuiScreen());
		});
		this.context.waitTicks(2);
		this.context.runOnClient(minecraft -> Game.screen(minecraft).onClose());
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) == null), "Без анимаций меню закрывается не сразу");
		this.context.runOnClient(minecraft -> Modules.ANIMATIONS.set(true));
	}

	private void rebind() {
		this.input.pressKey(InputConstants.KEY_RSHIFT);
		this.context.waitForScreen(ClickGuiScreen.class);
		this.context.waitTicks(5);
		float unit = Modules.MENU_SCALE.getFloat() * HEIGHT / 1080F;
		float left = WIDTH / 2F - 380 * unit;
		float top = HEIGHT / 2F - 240 * unit;
		// Меню помнит последнюю вкладку, нужна «Наказания»
		this.click(left + 80 * unit, top + (86 + 15) * unit);
		this.context.waitTicks(2);
		this.click(left + (170 + 18 + 60) * unit, top + (62 + 4 + 40) * unit);
		float bindX = left + (760 - 18 - 14 - 25) * unit;
		float bindY = top + (62 + 4 + 32 + 21) * unit;
		this.click(bindX, bindY);
		this.input.pressKey(InputConstants.KEY_G);
		this.context.waitTicks(2);
		check(Modules.BAN_KEY.get().getValue() == InputConstants.KEY_G, "Клавиша не назначилась: " + Modules.BAN_KEY.display());
		this.click(bindX, bindY);
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(2);
		check(!Modules.BAN_KEY.isBound(), "Esc не снял бинд");
		this.click(bindX, bindY);
		this.input.pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE);
		this.context.waitTicks(2);
		check(Modules.BAN_KEY.display().equals("СКМ"), "Кнопка мыши не назначилась: " + Modules.BAN_KEY.display());
		this.input.pressKey(InputConstants.KEY_RSHIFT);
		this.context.waitTicks(10);
		check(this.context.computeOnClient(minecraft -> Game.screen(minecraft) == null), "Меню не закрылось своим биндом");
	}

	private void drag(float fromX, float fromY, float toX, float toY) {
		this.input.setCursorPos(fromX, fromY);
		this.context.waitTicks(2);
		this.input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(2);
		this.input.setCursorPos(toX, toY);
		this.context.waitTicks(3);
	}

	private void openChat() {
		this.input.pressKey(options -> options.keyChat);
		this.context.waitForScreen(ChatScreen.class);
		this.context.waitTicks(3);
	}

	private void dragInChat() {
		HudElement mark = HudManager.ELEMENTS.getFirst();
		HudElement window = HudManager.ELEMENTS.getLast();
		this.openChat();
		// Клик без движения ничего не сдвигает
		this.click(40, 20);
		check(mark.x() == 0 && mark.y() == 0, "Клик сдвинул элемент");
		this.drag(40, 20, 700, 300);
		this.context.takeScreenshot("13-chat-drag");
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		float x = mark.x();
		float y = mark.y();
		check(x > 0.3F && y > 0.2F, "Элемент не перетащился в чате: " + x + " " + y);
		this.input.setCursorPos(100, 500);
		this.context.waitTicks(3);
		check(mark.x() == x && mark.y() == y, "Элемент едет за мышью после отпускания");
		this.context.runOnClient(minecraft -> {
			ConfigStore.flush();
			mark.setX(0);
			ConfigStore.load();
		});
		check(Math.abs(mark.x() - x) < 0.001F, "Положение не сохранилось: " + mark.x());

		// Слой HUD могут обновлять реже кадра: элемент едет и без него
		this.input.setCursorPos(700, 300);
		this.input.holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(2);
		this.input.setCursorPos(900, 300);
		this.context.waitTicks(2);
		this.context.runOnClient(minecraft -> {
			mark.setX(0);
			BatchCounter canvas = new BatchCounter();
			HudManager.drawInChat(canvas);
			check(canvas.batches == 1 && mark.x() > 0.3F, "Чат не рисует перетаскиваемый элемент");
		});
		this.input.setCursorPos(700, 300);
		this.context.waitTicks(2);
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(5);

		// За край экрана элемент не уходит
		this.drag(700, 300, 1599, 899);
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		check(mark.x() == 1 && mark.y() == 1, "Элемент не прижался к углу: " + mark.x() + " " + mark.y());
		this.context.runOnClient(minecraft -> {
			mark.setX(0);
			mark.setY(0);
		});

		// Чат закрыли, не отпустив кнопку
		this.context.waitTicks(2);
		this.drag(40, 20, 45, 100);
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(3);
		float left = mark.y();
		this.input.setCursorPos(700, 700);
		this.context.waitTicks(3);
		check(mark.y() == left, "Элемент едет после закрытия чата");
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);

		// Окно уведомлений: перетаскивание не должно телепортировать
		this.sent.clear();
		this.context.runOnClient(minecraft -> {
			mark.setX(0);
			mark.setY(0);
			Modules.NOTIFY_WINDOW.set(true);
			Notifications.player(Icon.EYE, NAME, NAME + " пишет спек", "Клик: телепорт к игроку", false);
		});
		this.openChat();
		this.context.waitTicks(15);
		float before = window.y();
		this.drag(1450, 130, 1000, 400);
		this.input.releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(15);
		check(window.x() < 0.9F && window.y() > before + 0.1F, "Окно уведомлений не перетащилось: " + window.x() + " " + window.y());
		check(this.sent.isEmpty(), "Перетаскивание сработало как клик: " + this.sent);
		this.click(1000, 400);
		this.context.waitTicks(15);
		check(this.sent.equals(List.of("gm 3", "tp " + NAME)), "Клик по перенесённому окну не сработал: " + this.sent);
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.runOnClient(minecraft -> {
			Modules.NOTIFY_WINDOW.set(false);
			window.setX(1);
			window.setY(before);
		});
	}

	private void config() throws IOException {
		Path file = FunStaffTools.directory().resolve("config.json");
		this.context.runOnClient(minecraft -> {
			Modules.TP_COMMAND.set("/tpo {player}");
			ConfigStore.flush();
			Modules.TP_COMMAND.set("/tp {player}");
			ConfigStore.load();
		});
		check(Modules.TP_COMMAND.get().equals("/tpo {player}"), "Настройка не сохранилась: " + Modules.TP_COMMAND.get());
		this.context.runOnClient(minecraft -> Modules.REPORT.setEnabled(false));
		check(Modules.REPORT.isEnabled(), "Авто-отчёт выключился");
		String saved = Files.readString(file);
		check(!saved.contains("killaura") && !saved.contains("favorite"), "В файле остались античит или избранное");
		// Файл прошлой версии: выключенный античит и избранное не мешают загрузке
		saved = saved.replaceFirst("\"modules\": \\{", "\"modules\": {\"killaura\": {\"enabled\": false, \"favorite\": true, \"killaura_sens\": 50.0},");
		check(saved.contains("killaura_sens"), "Старые записи не подставились");
		Files.writeString(file, saved.replace("\"/tpo {player}\"", "[]").replace("\"queue_gap\": 5.0", "\"queue_gap\": 9999"));
		this.context.runOnClient(minecraft -> ConfigStore.load());
		check(Modules.QUEUE_GAP.getInt() == 40, "Число вне границ принято: " + Modules.QUEUE_GAP.getInt());
		Files.writeString(file, "{ не json");
		this.context.runOnClient(minecraft -> ConfigStore.load());
		check(Files.exists(file.resolveSibling("config.broken.json")), "Повреждённый файл не сохранён");
		this.context.runOnClient(minecraft -> {
			Modules.TP_COMMAND.set("/tp {player}");
			Modules.QUEUE_GAP.set(5);
		});
	}

	private void smallWindow() {
		this.input.resizeWindow(640, 480);
		this.context.waitTicks(5);
		this.input.pressKey(InputConstants.KEY_RSHIFT);
		this.context.waitForScreen(ClickGuiScreen.class);
		this.context.waitTicks(12);
		this.context.takeScreenshot("11-small");
		this.input.pressKey(InputConstants.KEY_ESCAPE);
		this.context.waitTicks(10);
		this.context.setScreen(() -> new PunishScreen(NAME, PunishType.MUTE));
		this.context.waitTicks(12);
		this.context.takeScreenshot("12-small-punish");
	}

	private void click(float x, float y) {
		this.input.setCursorPos(x, y);
		this.context.waitTicks(2);
		this.input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(2);
	}
}
