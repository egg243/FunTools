package dev.funstaff.tools.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.render.Renderer2D;
import dev.funstaff.tools.render.Theme;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.StringUtil;
import net.minecraft.util.Util;

/** Поле ввода одной строки. onChange вызывается на каждое изменение. */
final class TextInput {
	private static final float SIZE = 12;
	private static final long BLINK = 500;
	final String key;
	private final int maxLength;
	private final Consumer<String> onChange;
	private String value;
	private int caret;
	private boolean selected;
	private float scroll;
	private long touched = Util.getMillis();

	TextInput(String key, String value, int maxLength, Consumer<String> onChange) {
		this.key = key;
		this.value = value;
		this.maxLength = maxLength;
		this.onChange = onChange;
		this.caret = value.length();
	}

	String value() {
		return this.value;
	}

	void insert(String text) {
		StringBuilder clean = new StringBuilder();
		text.codePoints().filter(StringUtil::isAllowedChatCharacter).forEach(clean::appendCodePoint);
		if (this.selected) {
			this.value = "";
			this.caret = 0;
			this.selected = false;
		}
		int room = Math.min(clean.length(), this.maxLength - this.value.length());
		if (room > 0) {
			this.value = this.value.substring(0, this.caret) + clean.substring(0, room) + this.value.substring(this.caret);
			this.caret += room;
		}
		this.changed();
	}

	private void changed() {
		this.touched = Util.getMillis();
		this.onChange.accept(this.value);
	}

	private void remove(int from, int to) {
		if (this.selected) {
			from = 0;
			to = this.value.length();
			this.selected = false;
		}
		if (from >= 0 && to <= this.value.length() && from < to) {
			this.value = this.value.substring(0, from) + this.value.substring(to);
			this.caret = from;
			this.changed();
		}
	}

	private void move(int to) {
		this.caret = Math.clamp(to, 0, this.value.length());
		this.selected = false;
		this.touched = Util.getMillis();
	}

	boolean keyPressed(KeyEvent event) {
		var keyboard = Minecraft.getInstance().keyboardHandler;
		// Сравниваются физические клавиши: на русской раскладке символы другие
		int shortcut = event.hasControlDownWithQuirk() ? event.key() : -1;
		if (shortcut == InputConstants.KEY_A) {
			this.selected = !this.value.isEmpty();
		} else if (shortcut == InputConstants.KEY_C) {
			keyboard.setClipboard(this.value);
		} else if (shortcut == InputConstants.KEY_X) {
			keyboard.setClipboard(this.value);
			this.remove(0, this.value.length());
		} else if (shortcut == InputConstants.KEY_V) {
			this.insert(keyboard.getClipboard());
		} else {
			switch (event.key()) {
				case InputConstants.KEY_BACKSPACE -> this.remove(this.caret - 1, this.caret);
				case InputConstants.KEY_DELETE -> this.remove(this.caret, this.caret + 1);
				case InputConstants.KEY_LEFT -> this.move(this.caret - 1);
				case InputConstants.KEY_RIGHT -> this.move(this.caret + 1);
				case InputConstants.KEY_HOME -> this.move(0);
				case InputConstants.KEY_END -> this.move(this.value.length());
				default -> {
					return false;
				}
			}
		}
		return true;
	}

	/** Ставит курсор под мышь, textX задаёт начало текста. */
	void click(Renderer2D r, float mouseX, float textX) {
		float at = mouseX - textX + this.scroll;
		int best = 0;
		for (int i = 1; i <= this.value.length(); i++) {
			float middle = (r.width(Renderer2D.MEDIUM, this.value.substring(0, i - 1), SIZE) + r.width(Renderer2D.MEDIUM, this.value.substring(0, i), SIZE)) / 2;
			if (at >= middle) {
				best = i;
			}
		}
		this.move(best);
	}

	void draw(Renderer2D r, float x, float middle, float width) {
		float caretX = r.width(Renderer2D.MEDIUM, this.value.substring(0, this.caret), SIZE);
		this.scroll = Math.clamp(this.scroll, Math.max(0, caretX - width + 2), caretX);
		r.pushClip(x - 1, middle - 10, width + 2, 20);
		if (this.selected) {
			r.rect(x - this.scroll, middle - 8, r.width(Renderer2D.MEDIUM, this.value, SIZE), 16, 2, Theme.alpha(Theme.accent(), 0.4F));
		}
		r.text(Renderer2D.MEDIUM, this.value, x - this.scroll, middle, SIZE, Theme.TEXT);
		if ((Util.getMillis() - this.touched) / BLINK % 2 == 0) {
			r.rect(x + caretX - this.scroll, middle - 7, 1.2F, 14, 0, Theme.accent());
		}
		r.popClip();
	}
}
