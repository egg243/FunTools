package dev.funstaff.tools.chat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.ChatMouse;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.gui.PunishScreen;
import dev.funstaff.tools.hud.HudDrag;
import dev.funstaff.tools.hud.HudManager;
import dev.funstaff.tools.hud.Notifications;
import dev.funstaff.tools.punish.PunishType;
import dev.funstaff.tools.punish.Punishments;
import dev.funstaff.tools.render.Icon;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/** Всё, что связано с чатом: входящие сообщения, отправленные команды и клики. */
public final class ChatHooks {
	private static final Map<String, Long> LAST_SPEC = new HashMap<>();

	private ChatHooks() {
	}

	public static void register() {
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> {
			String author = sender != null ? Game.name(sender) : null;
			onSpec(message.getString(), author, signed != null ? signed.signedContent() : null);
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			String text = message.getString();
			VanishTracker.onMessage(text);
			if (!overlay) {
				DupeIp.onMessage(message);
				onSpec(text, null, null);
			}
		});
		ClientSendMessageEvents.COMMAND.register(command -> {
			VanishTracker.onCommand(command);
			DupeIp.onCommand(command);
			Punishments.onCommandSent(command);
		});
		ClientTickEvents.END_CLIENT_TICK.register(VanishTracker::tick);
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> DupeIp.tick());
		ChatMouse.register(ChatHooks::onChatClick, (x, y, button) -> {
			if (button == InputConstants.MOUSE_BUTTON_LEFT) {
				HudDrag.release(x, y);
			}
		}, HudManager::drawInChat);
	}

	private static void onSpec(String line, @Nullable String author, @Nullable String content) {
		if (!Modules.SPEC.isEnabled()) {
			return;
		}
		String name;
		if (author != null && content != null) {
			name = SpecMatcher.contains(content, Modules.SPEC_WORDS.words()) ? author : null;
		} else {
			name = SpecMatcher.author(line, Modules.SPEC_WORDS.words(), PlayerNames::resolve);
		}
		if (name == null || PlayerNames.isSelf(name)) {
			return;
		}
		long now = Game.millis();
		Long last = LAST_SPEC.get(name);
		if (last != null && now - last < Modules.SPEC_COOLDOWN.getInt() * 1000L) {
			return;
		}
		LAST_SPEC.put(name, now);
		Notifications.player(Icon.EYE, name, name + " пишет спек", "Клик: телепорт к игроку", Modules.SPEC_SOUND.get());
	}

	/** true: клик обработан модом. Чат нарисован поверх HUD, поэтому его строки проверяются раньше. */
	private static boolean onChatClick(Minecraft minecraft, double x, double y, int button, boolean shift) {
		boolean left = button == InputConstants.MOUSE_BUTTON_LEFT;
		ChatLine line = ChatLineFinder.find(minecraft, x, y);
		if (left) {
			String notified = line == null ? null : line.notified();
			if (notified != null) {
				Notifications.accept(notified);
				return true;
			}
		}
		// С Shift остаётся обычное поведение игры: вставка ника в строку
		if (Modules.MUTE.isEnabled() && !shift && Modules.MUTE_BUTTON.matches(InputConstants.Type.MOUSE.getOrCreate(button))) {
			String name = line == null ? null : line.name();
			if (name != null && !PlayerNames.isSelf(name)) {
				Game.setScreen(minecraft, new PunishScreen(name, PunishType.MUTE));
				return true;
			}
		}
		return left && HudDrag.press(minecraft, x, y);
	}
}
