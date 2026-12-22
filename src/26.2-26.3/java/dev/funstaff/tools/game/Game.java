package dev.funstaff.tools.game;

import com.mojang.authlib.GameProfile;
import dev.funstaff.tools.FunStaffTools;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/** Обращения к игре, которые в разных версиях устроены по-разному. */
public final class Game {
	private Game() {
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(FunStaffTools.ID, path);
	}

	public static @Nullable Screen screen(Minecraft minecraft) {
		return minecraft.gui.screen();
	}

	public static void setScreen(Minecraft minecraft, @Nullable Screen screen) {
		minecraft.gui.setScreen(screen);
	}

	public static boolean isHudHidden(Minecraft minecraft) {
		return minecraft.gui.hud.isHidden();
	}

	public static void addChat(Minecraft minecraft, Component line) {
		minecraft.gui.hud.getChat().addClientSystemMessage(line);
	}

	public static String name(GameProfile profile) {
		return profile.name();
	}

	public static float guiScale(Minecraft minecraft) {
		return minecraft.getWindow().getGuiScale();
	}

	/** Мышь в координатах GUI. */
	public static double mouseX(Minecraft minecraft) {
		return minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
	}

	public static double mouseY(Minecraft minecraft) {
		return minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
	}

	public static boolean isAllowedInChat(int codepoint) {
		return StringUtil.isAllowedChatCharacter(codepoint);
	}

	public static long millis() {
		return Util.getMillis();
	}

	public static long nanos() {
		return Util.getNanos();
	}
}
