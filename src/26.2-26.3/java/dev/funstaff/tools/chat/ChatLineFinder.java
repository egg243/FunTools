package dev.funstaff.tools.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/** Находит строку чата под курсором. */
final class ChatLineFinder implements ActiveTextCollector {
	private static final int LINE_HEIGHT = 9;
	private final Font font;
	private final float mouseX;
	private final float mouseY;
	private Parameters parameters = new Parameters(new Matrix3x2f());
	private @Nullable ChatLine result;

	private ChatLineFinder(Font font, double mouseX, double mouseY) {
		this.font = font;
		this.mouseX = (float) mouseX;
		this.mouseY = (float) mouseY;
	}

	static @Nullable ChatLine find(Minecraft minecraft, double mouseX, double mouseY) {
		ChatLineFinder finder = new ChatLineFinder(minecraft.font, mouseX, mouseY);
		minecraft.gui.hud.getChat().captureClickableText(finder, minecraft.getWindow().getGuiScaledHeight(), minecraft.gui.hud.getGuiTicks(), ChatComponent.DisplayMode.FOREGROUND);
		return finder.result;
	}

	@Override
	public Parameters defaultParameters() {
		return this.parameters;
	}

	@Override
	public void defaultParameters(Parameters newParameters) {
		this.parameters = newParameters;
	}

	@Override
	public void accept(TextAlignment alignment, int anchorX, int y, Parameters parameters, FormattedCharSequence text) {
		if (this.result != null) {
			return;
		}
		Vector2f mouse = parameters.pose().invert(new Matrix3x2f()).transformPosition(new Vector2f(this.mouseX, this.mouseY));
		float x = mouse.x - alignment.calculateLeft(anchorX, this.font, text);
		if (mouse.y < y || mouse.y >= y + LINE_HEIGHT || x < 0) {
			return;
		}
		this.result = new ChatLine(this.font, text, x);
	}

	@Override
	public void acceptScrolling(Component message, int centerX, int left, int right, int top, int bottom, Parameters parameters) {
		// В чате бегущих строк нет
	}
}
