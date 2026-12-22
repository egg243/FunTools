package dev.funstaff.tools.chat;

import dev.funstaff.tools.game.Game;
import java.util.Optional;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ClickEvent;
import org.jspecify.annotations.Nullable;

/** Метка строки уведомления: клик по ней телепортирует к игроку. */
final class TeleportClick {
	private TeleportClick() {
	}

	static ClickEvent to(String player) {
		return new ClickEvent.Custom(Game.id("teleport"), Optional.of(StringTag.valueOf(player)));
	}

	static @Nullable String player(@Nullable ClickEvent event) {
		return event instanceof ClickEvent.Custom custom && custom.id().equals(Game.id("teleport"))
			? custom.payload().flatMap(tag -> tag.asString()).orElse(null)
			: null;
	}
}
