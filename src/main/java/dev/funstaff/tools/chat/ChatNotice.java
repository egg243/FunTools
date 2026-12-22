package dev.funstaff.tools.chat;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.render.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

/** Строка мода в чате: «Название --> ник текст — подсказка» в цветах темы. Видна только самому модератору. */
public final class ChatNotice {
	private ChatNotice() {
	}

	/** Если title начинается с ника player, выделяется только ник, иначе весь title. */
	public static Component build(@Nullable String player, String title, String text) {
		int from = Theme.mix(Theme.accent(), 0xFFFFFFFF, 0.35F);
		int to = Theme.accent();
		int split = player != null && title.startsWith(player) ? player.length() : title.length();
		MutableComponent line = Component.empty();
		int[] name = Modules.MARK_NAME.get().strip().codePoints().toArray();
		for (int i = 0; i < name.length; i++) {
			line.append(part(Character.toString(name[i]), Theme.mix(from, to, i / (float) name.length)).withStyle(style -> style.withBold(true)));
		}
		line.append(part(name.length == 0 ? "--> " : " --> ", to));
		line.append(part(title.substring(0, split), from));
		line.append(part(title.substring(split) + " — " + text, Theme.TEXT));
		if (player != null) {
			line.withStyle(style -> style.withClickEvent(TeleportClick.to(player)));
		}
		return line;
	}

	private static MutableComponent part(String text, int color) {
		return Component.literal(text).withStyle(style -> style.withColor(color & 0xFFFFFF));
	}

	/** Выводится через очередь клиента: событие чата приходит раньше, чем само сообщение игрока попадает на экран. */
	public static void show(@Nullable String player, String title, String text) {
		Minecraft minecraft = Minecraft.getInstance();
		Component line = build(player, title, text);
		minecraft.schedule(() -> Game.addChat(minecraft, line));
	}
}
