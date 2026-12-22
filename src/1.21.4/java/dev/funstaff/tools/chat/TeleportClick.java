package dev.funstaff.tools.chat;

import net.minecraft.network.chat.ClickEvent;
import org.jspecify.annotations.Nullable;

/** Метка строки уведомления: клик по ней телепортирует к игроку. Своих действий у ClickEvent в этой версии нет. */
final class TeleportClick extends ClickEvent {
	private TeleportClick(String player) {
		// Смену страницы чат не выполняет, поэтому сама игра на клик не отвечает
		super(ClickEvent.Action.CHANGE_PAGE, player);
	}

	static ClickEvent to(String player) {
		return new TeleportClick(player);
	}

	static @Nullable String player(@Nullable ClickEvent event) {
		return event instanceof TeleportClick click ? click.getValue() : null;
	}
}
