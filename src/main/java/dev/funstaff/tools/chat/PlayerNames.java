package dev.funstaff.tools.chat;

import dev.funstaff.tools.game.Game;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Ники, замеченные за время подключения. Нарушитель мог уже выйти, а замутить его всё ещё нужно. */
public final class PlayerNames {
	private static final int REFRESH = 20;
	private static final Map<String, String> SEEN = new HashMap<>();
	private static int timer;

	private PlayerNames() {
	}

	public static void tick(Minecraft minecraft) {
		if (--timer <= 0) {
			timer = REFRESH;
			refresh(minecraft);
		}
	}

	private static void refresh(Minecraft minecraft) {
		ClientPacketListener connection = minecraft.getConnection();
		if (connection == null || minecraft.level == null) {
			return;
		}
		for (PlayerInfo info : connection.getOnlinePlayers()) {
			remember(Game.name(info.getProfile()));
		}
		for (Player player : minecraft.level.players()) {
			remember(Game.name(player.getGameProfile()));
		}
	}

	private static void remember(String name) {
		SEEN.putIfAbsent(name.toLowerCase(Locale.ROOT), name);
	}

	/** Ник в точном написании или null, если такого игрока не было. */
	public static @Nullable String resolve(@Nullable String word) {
		if (word == null || word.isEmpty()) {
			return null;
		}
		String key = word.toLowerCase(Locale.ROOT);
		String name = SEEN.get(key);
		if (name == null) {
			// Игрок мог войти после последнего обновления
			refresh(Minecraft.getInstance());
			name = SEEN.get(key);
		}
		return name;
	}

	public static boolean isSelf(String name) {
		return Minecraft.getInstance().getUser().getName().equalsIgnoreCase(name);
	}

	public static void clear() {
		SEEN.clear();
		timer = 0;
	}
}
