package dev.funstaff.tools.chat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/** Находит в чате под курсором ник, даже присланный обычным текстом, и уведомления мода. */
final class ChatNameFinder implements ActiveTextCollector {
	private static final int LINE_HEIGHT = 9;
	private final Font font;
	private final float mouseX;
	private final float mouseY;
	private Parameters parameters = new Parameters(new Matrix3x2f());
	private @Nullable Line result;

	private ChatNameFinder(Font font, double mouseX, double mouseY) {
		this.font = font;
		this.mouseX = (float) mouseX;
		this.mouseY = (float) mouseY;
	}

	static @Nullable String find(Minecraft minecraft, double mouseX, double mouseY) {
		Line line = line(minecraft, mouseX, mouseY);
		return line == null ? null : line.name();
	}

	/** Игрок из уведомления мода под курсором. */
	static @Nullable String findNotified(Minecraft minecraft, double mouseX, double mouseY) {
		Line line = line(minecraft, mouseX, mouseY);
		return line == null || line.style == null ? null : ChatNotice.player(line.style);
	}

	private static @Nullable Line line(Minecraft minecraft, double mouseX, double mouseY) {
		ChatNameFinder finder = new ChatNameFinder(minecraft.font, mouseX, mouseY);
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
		Line line = new Line(x);
		text.accept((index, style, codepoint) -> {
			line.add(this.font, style, codepoint);
			return true;
		});
		this.result = line;
	}

	@Override
	public void acceptScrolling(Component message, int centerX, int left, int right, int top, int bottom, Parameters parameters) {
		// В чате бегущих строк нет
	}

	private static final class Line {
		private final StringBuilder text = new StringBuilder();
		private final float x;
		private float width;
		private int hovered = -1;
		private @Nullable Style style;

		private Line(float x) {
			this.x = x;
		}

		private void add(Font font, Style style, int codepoint) {
			this.width += font.width(FormattedCharSequence.codepoint(codepoint, style));
			if (this.hovered < 0 && this.x < this.width) {
				this.hovered = this.text.length();
				this.style = style;
			}
			this.text.appendCodePoint(codepoint);
		}

		private @Nullable String name() {
			String name = PlayerNames.resolve(SpecMatcher.wordAt(this.text.toString(), this.hovered));
			// У изменённых ников настоящее имя обычно лежит в тексте для вставки
			return name != null || this.style == null ? name : PlayerNames.resolve(this.style.getInsertion());
		}
	}
}
