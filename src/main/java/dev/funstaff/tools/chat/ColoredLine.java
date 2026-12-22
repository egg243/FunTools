package dev.funstaff.tools.chat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;

/** Строка сообщения с цветом каждого символа. Цвет 0: сервер его не задал. */
public record ColoredLine(String text, int[] colors) {
	/** Делит сообщение на непустые строки. Цвета берутся и из стилей, и из кодов §. */
	static List<ColoredLine> split(Component message) {
		StringBuilder text = new StringBuilder();
		List<Integer> colors = new ArrayList<>();
		message.visit((base, part) -> {
			StringDecomposer.iterateFormatted(part, base, (index, style, codepoint) -> {
				text.appendCodePoint(codepoint);
				int color = style.getColor() == null ? 0 : 0xFF000000 | style.getColor().getValue();
				while (colors.size() < text.length()) {
					colors.add(color);
				}
				return true;
			});
			return Optional.empty();
		}, Style.EMPTY);
		ColoredLine whole = new ColoredLine(text.toString(), colors.stream().mapToInt(Integer::intValue).toArray());
		List<ColoredLine> lines = new ArrayList<>();
		int from = 0;
		for (int i = 0; i <= text.length(); i++) {
			if (i == text.length() || text.charAt(i) == '\n') {
				ColoredLine line = whole.part(from, i);
				if (!line.text.isEmpty()) {
					lines.add(line);
				}
				from = i + 1;
			}
		}
		return lines;
	}

	/** Часть строки без пробелов по краям. */
	public ColoredLine part(int from, int to) {
		while (from < to && Character.isWhitespace(this.text.charAt(from))) {
			from++;
		}
		while (to > from && Character.isWhitespace(this.text.charAt(to - 1))) {
			to--;
		}
		return new ColoredLine(this.text.substring(from, to), Arrays.copyOfRange(this.colors, from, to));
	}
}
