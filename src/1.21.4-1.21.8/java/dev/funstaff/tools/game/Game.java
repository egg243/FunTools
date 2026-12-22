package dev.funstaff.tools.game;

import com.mojang.authlib.GameProfile;
import dev.funstaff.tools.FunStaffTools;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringUtil;
import org.jspecify.annotations.Nullable;

/** Обращения к игре, которые в разных версиях устроены по-разному. */
public final class Game {
	private Game() {
	}

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(FunStaffTools.ID, path);
	}

	public static @Nullable Screen screen(Minecraft minecraft) {
		return minecraft.screen;
	}

	public static void setScreen(Minecraft minecraft, @Nullable Screen screen) {
		minecraft.setScreen(screen);
	}

	public static boolean isHudHidden(Minecraft minecraft) {
		return minecraft.options.hideGui;
	}

	public static void addChat(Minecraft minecraft, Component line) {
		minecraft.gui.getChat().addMessage(line);
	}

	public static String name(GameProfile profile) {
		return profile.getName();
	}

	public static float guiScale(Minecraft minecraft) {
		return (float) minecraft.getWindow().getGuiScale();
	}

	/** Мышь в координатах GUI. */
	public static double mouseX(Minecraft minecraft) {
		return minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
	}

	public static double mouseY(Minecraft minecraft) {
		return minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
	}

	public static boolean isAllowedInChat(int codepoint) {
		return codepoint > Character.MAX_VALUE || StringUtil.isAllowedChatCharacter((char) codepoint);
	}

	public static long millis() {
		return Util.getMillis();
	}

	public static long nanos() {
		return Util.getNanos();
	}
}
