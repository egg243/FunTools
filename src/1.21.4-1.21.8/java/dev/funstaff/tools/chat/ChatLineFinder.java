package dev.funstaff.tools.chat;

import dev.funstaff.tools.mixin.ChatComponentAccessor;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/** Находит строку чата под курсором. */
final class ChatLineFinder {
	private ChatLineFinder() {
	}

	static @Nullable ChatLine find(Minecraft minecraft, double mouseX, double mouseY) {
		ChatComponentAccessor chat = (ChatComponentAccessor) minecraft.gui.getChat();
		double x = chat.funstaff$toChatX(mouseX);
		List<GuiMessage.Line> lines = chat.funstaff$lines();
		int index = chat.funstaff$lineAt(x, chat.funstaff$toChatY(mouseY));
		return x < 0 || index < 0 || index >= lines.size() ? null : new ChatLine(minecraft.font, lines.get(index).content(), (float) x);
	}
}
