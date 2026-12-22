package dev.funstaff.tools.chat;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/** Строка чата и место в ней, на которое указывает мышь. */
final class ChatLine {
	private final StringBuilder text = new StringBuilder();
	private final float x;
	private float width;
	private int hovered = -1;
	private @Nullable Style style;

	/** x отсчитывается от начала строки. */
	ChatLine(Font font, FormattedCharSequence line, float x) {
		this.x = x;
		line.accept((index, style, codepoint) -> {
			this.add(font, style, codepoint);
			return true;
		});
	}

	private void add(Font font, Style style, int codepoint) {
		this.width += font.width(FormattedCharSequence.codepoint(codepoint, style));
		if (this.hovered < 0 && this.x < this.width) {
			this.hovered = this.text.length();
			this.style = style;
		}
		this.text.appendCodePoint(codepoint);
	}

	/** Ник под мышью, даже присланный обычным текстом. */
	@Nullable String name() {
		String name = PlayerNames.resolve(SpecMatcher.wordAt(this.text.toString(), this.hovered));
		// У изменённых ников настоящее имя обычно лежит в тексте для вставки
		return name != null || this.style == null ? name : PlayerNames.resolve(this.style.getInsertion());
	}

	/** Игрок из уведомления мода. */
	@Nullable String notified() {
		return this.style == null ? null : TeleportClick.player(this.style.getClickEvent());
	}
}
