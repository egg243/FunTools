package dev.funstaff.tools.render;

import dev.funstaff.tools.config.Modules;

public final class Theme {
	public static final int TEXT = 0xFFEDE7E7;
	public static final int MUTED = 0xFF92898B;
	public static final int FAINT = 0xFF655C5F;
	public static final int LINE = 0x12FFFFFF;
	public static final int CARD = 0x0BFFFFFF;
	public static final int HOVER = 0x16FFFFFF;
	public static final int TRACK = 0xFF150F11;
	public static final int KNOB_OFF = 0xFF9A9294;
	public static final int GOOD = 0xFF6FCF97;
	private static final int BACKGROUND = 0x1C1416;

	private Theme() {
	}

	public static int accent() {
		return 0xFF000000 | Modules.ACCENT.get();
	}

	/** Фон ClickGUI. */
	public static int panel() {
		return Math.round(Modules.OPACITY.getFloat() / 100 * 255) << 24 | BACKGROUND;
	}

	/** Фон элементов HUD. */
	public static int pill() {
		return Math.round(Modules.HUD_OPACITY.getFloat() / 100 * 255) << 24 | BACKGROUND;
	}

	public static int alpha(int color, float alpha) {
		return Math.round((color >>> 24) * Math.clamp(alpha, 0, 1)) << 24 | color & 0xFFFFFF;
	}

	public static int mix(int from, int to, float t) {
		int result = 0;
		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 255;
			int b = to >>> shift & 255;
			result |= Math.round(a + (b - a) * t) << shift;
		}
		return result;
	}

	/** Равномерный ход от 0 к 1 за seconds или обратно, если seconds меньше нуля. */
	public static float progress(float value, float dt, float seconds) {
		if (!Modules.ANIMATIONS.get()) {
			return seconds > 0 ? 1 : 0;
		}
		return Math.clamp(value + dt / seconds, 0, 1);
	}

	/** Быстрое начало и мягкая остановка. */
	public static float ease(float t) {
		float left = 1 - Math.clamp(t, 0, 1);
		return 1 - left * left * left;
	}

	/** Всплеск от 0 к 1 и обратно, пока t идёт от 0 к 1. */
	public static float pulse(float t) {
		return (float) Math.sin(Math.PI * Math.clamp(t, 0, 1));
	}

	/** Плавное движение к цели, не зависящее от FPS. */
	public static float approach(float value, float target, float dt, float speed) {
		if (!Modules.ANIMATIONS.get()) {
			return target;
		}
		float next = target + (value - target) * (float) Math.exp(-dt * speed);
		return Math.abs(next - target) < 0.002F ? target : next;
	}
}
