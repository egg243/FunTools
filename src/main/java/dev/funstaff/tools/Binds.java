package dev.funstaff.tools;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.gui.ClickGuiScreen;
import dev.funstaff.tools.gui.PunishScreen;
import dev.funstaff.tools.hud.Notifications;
import dev.funstaff.tools.punish.PunishType;
import dev.funstaff.tools.punish.TargetFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Бинды в игре, без открытого экрана. */
public final class Binds {
	private Binds() {
	}

	/** true: нажатие обработано, игре его передавать не нужно. */
	public static boolean onGameKey(InputConstants.Key key) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return false;
		}
		if (Modules.MENU_KEY.matches(key)) {
			Game.setScreen(minecraft, new ClickGuiScreen());
			return true;
		}
		if (Modules.BAN.isEnabled() && Modules.BAN_KEY.matches(key)) {
			Player target = TargetFinder.find(minecraft, Modules.BAN_RANGE.getFloat(), Modules.BAN_WALLS.get());
			if (target != null) {
				Game.setScreen(minecraft, new PunishScreen(Game.name(target.getGameProfile()), PunishType.BAN));
				return true;
			}
		}
		if (Modules.SPEC.isEnabled() && Modules.SPEC_KEY.matches(key)) {
			return Notifications.acceptLatest();
		}
		return false;
	}
}
