package dev.funstaff.tools.chat;

import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

/** Разбор строки чата: кто написал и есть ли в самом сообщении нужное слово. */
public final class SpecMatcher {
	private SpecMatcher() {
	}

	/** Первый известный ник в строке считается автором: плагины чата ставят его перед сообщением. */
	public static @Nullable String author(String line, List<String> words, UnaryOperator<@Nullable String> resolver) {
		int at = 0;
		while (at < line.length()) {
			int start = next(line, at, true);
			int end = next(line, start, false);
			if (start == end) {
				return null;
			}
			String name = resolver.apply(line.substring(start, end));
			if (name != null) {
				return contains(line.substring(end), words) ? name : null;
			}
			at = end;
		}
		return null;
	}

	/** Слово ищется целиком: «special» и «inspect» не подходят. */
	public static boolean contains(String text, List<String> words) {
		String lower = text.toLowerCase(Locale.ROOT);
		for (String word : words) {
			for (int at = lower.indexOf(word); at >= 0; at = lower.indexOf(word, at + 1)) {
				int end = at + word.length();
				if ((at == 0 || !isWord(lower.charAt(at - 1))) && (end == lower.length() || !isWord(lower.charAt(end)))) {
					return true;
				}
			}
		}
		return false;
	}

	/** Слово под позицией index, пустая строка, если там не буква. */
	public static String wordAt(String line, int index) {
		if (index < 0 || index >= line.length() || !isWord(line.charAt(index))) {
			return "";
		}
		int start = index;
		while (start > 0 && isWord(line.charAt(start - 1))) {
			start--;
		}
		return line.substring(start, next(line, index, false));
	}

	private static int next(String line, int at, boolean word) {
		while (at < line.length() && isWord(line.charAt(at)) != word) {
			at++;
		}
		return at;
	}

	private static boolean isWord(char c) {
		return Character.isLetterOrDigit(c) || c == '_';
	}
}
