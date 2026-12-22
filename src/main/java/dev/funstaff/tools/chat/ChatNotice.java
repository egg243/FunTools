package dev.funstaff.tools.chat;

import dev.funstaff.tools.FunStaffTools;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.render.Theme;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Строка мода в чате: «Название --> ник текст — подсказка» в цветах темы. Видна только самому модератору. */
public final class ChatNotice {
	private static final Identifier TELEPORT = FunStaffTools.id("teleport");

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
			line.withStyle(style -> style.withClickEvent(new ClickEvent.Custom(TELEPORT, Optional.of(StringTag.valueOf(player)))));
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
		minecraft.schedule(() -> minecraft.gui.hud.getChat().addClientSystemMessage(line));
	}

	static @Nullable String player(Style style) {
		return style.getClickEvent() instanceof ClickEvent.Custom custom && custom.id().equals(TELEPORT)
			? custom.payload().flatMap(tag -> tag.asString()).orElse(null)
			: null;
	}
}
