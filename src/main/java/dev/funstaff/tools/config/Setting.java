package dev.funstaff.tools.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Одна настройка модуля. fromJson обязан сам приводить значение к допустимому. */
public abstract sealed class Setting {
	public final String id;
	public final String name;

	protected Setting(String id, String name) {
		this.id = id;
		this.name = name;
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement json);

	public static final class Bool extends Setting {
		private boolean value;

		public Bool(String id, String name, boolean value) {
			super(id, name);
			this.value = value;
		}

		public boolean get() {
			return this.value;
		}

		public void set(boolean value) {
			this.value = value;
			ConfigStore.markDirty();
		}

		@Override
		public JsonElement toJson() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void fromJson(JsonElement json) {
			this.value = json.getAsBoolean();
		}
	}

	public static final class Num extends Setting {
		public final double min;
		public final double max;
		public final double step;
		public final String unit;
		private double value;

		public Num(String id, String name, double value, double min, double max, double step, String unit) {
			super(id, name);
			this.min = min;
			this.max = max;
			this.step = step;
			this.unit = unit;
			this.value = value;
		}

		public float getFloat() {
			return (float) this.value;
		}

		public int getInt() {
			return (int) Math.round(this.value);
		}

		public void set(double value) {
			this.value = this.clean(value);
			ConfigStore.markDirty();
		}

		private double clean(double raw) {
			return Double.isFinite(raw) ? Math.clamp(this.min + Math.round((raw - this.min) / this.step) * this.step, this.min, this.max) : this.min;
		}

		public String display() {
			String number = this.step >= 1 ? String.valueOf(this.getInt()) : String.format(Locale.ROOT, "%.2f", this.value);
			return this.unit.isEmpty() ? number : number + " " + this.unit;
		}

		@Override
		public JsonElement toJson() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void fromJson(JsonElement json) {
			this.value = this.clean(json.getAsDouble());
		}
	}

	public static final class Text extends Setting {
		public final int maxLength;
		private String value;
		private String outdated;

		public Text(String id, String name, String value, int maxLength) {
			super(id, name);
			this.value = value;
			this.maxLength = maxLength;
		}

		/** Прежнее значение по умолчанию: если в файле оно, берётся новое. */
		Text replaces(String outdated) {
			this.outdated = outdated;
			return this;
		}

		public String get() {
			return this.value;
		}

		public void set(String value) {
			this.value = value;
			ConfigStore.markDirty();
		}

		/** Значение как список через запятую: без пустых частей, в нижнем регистре. */
		public List<String> words() {
			List<String> out = new ArrayList<>();
			for (String part : this.value.split(",")) {
				String word = part.strip().toLowerCase(Locale.ROOT);
				if (!word.isEmpty()) {
					out.add(word);
				}
			}
			return out;
		}

		@Override
		public JsonElement toJson() {
			return new JsonPrimitive(this.value);
		}

		@Override
		public void fromJson(JsonElement json) {
			String text = json.getAsString();
			if (text.equals(this.outdated)) {
				return;
			}
			this.value = text.substring(0, Math.min(text.length(), this.maxLength));
		}
	}

	public static final class Key extends Setting {
		/** Только кнопки мыши: например, для клика по нику в чате. */
		public final boolean mouseOnly;
		private InputConstants.Key value;

		public Key(String id, String name, InputConstants.Type type, int code, boolean mouseOnly) {
			super(id, name);
			this.value = type.getOrCreate(code);
			this.mouseOnly = mouseOnly;
		}

		public InputConstants.Key get() {
			return this.value;
		}

		public boolean isBound() {
			return !this.value.equals(InputConstants.UNKNOWN);
		}

		public boolean matches(InputConstants.Key key) {
			return this.isBound() && this.value.equals(key);
		}

		public void set(InputConstants.Key value) {
			this.value = value;
			ConfigStore.markDirty();
		}

		public String display() {
			if (!this.isBound()) {
				return "Нет";
			}
			if (this.value.getType() == InputConstants.Type.MOUSE) {
				return switch (this.value.getValue()) {
					case InputConstants.MOUSE_BUTTON_LEFT -> "ЛКМ";
					case InputConstants.MOUSE_BUTTON_MIDDLE -> "СКМ";
					case InputConstants.MOUSE_BUTTON_RIGHT -> "ПКМ";
					default -> "Мышь " + this.value.getValue();
				};
			}
			return this.value.getDisplayName().getString();
		}

		@Override
		public JsonElement toJson() {
			return new JsonPrimitive(this.value.getName());
		}

		@Override
		public void fromJson(JsonElement json) {
			this.value = InputConstants.getKey(json.getAsString());
		}
	}

	public static final class Color extends Setting {
		private int value;

		public Color(String id, String name, int value) {
			super(id, name);
			this.value = value;
		}

		public int get() {
			return this.value;
		}

		public void set(int value) {
			this.value = value & 0xFFFFFF;
			ConfigStore.markDirty();
		}

		@Override
		public JsonElement toJson() {
			return new JsonPrimitive(String.format("%06X", this.value));
		}

		@Override
		public void fromJson(JsonElement json) {
			this.value = Integer.parseInt(json.getAsString(), 16) & 0xFFFFFF;
		}
	}

	/** Причина наказания. Пустой срок просто выпадает из команды, срок ASK модератор вписывает сам. */
	public record Reason(String text, String time, boolean ip) {
		public static final String ASK = "?";

		public Reason(String text, String time) {
			this(text, time, false);
		}

		public boolean asksTime() {
			return this.time.strip().equals(ASK);
		}
	}

	public static final class Reasons extends Setting {
		public static final int LIMIT = 24;
		private final List<Reason> value;
		private List<Reason> outdated = List.of();

		public Reasons(String id, String name, Reason... value) {
			super(id, name);
			this.value = new ArrayList<>(List.of(value));
		}

		/** Прежний список по умолчанию: если в файле он, берётся новый. */
		Reasons replaces(Reason... outdated) {
			this.outdated = List.of(outdated);
			return this;
		}

		public List<Reason> get() {
			return this.value;
		}

		public void add(Reason reason) {
			if (this.value.size() < LIMIT) {
				this.value.add(reason);
				ConfigStore.markDirty();
			}
		}

		public void set(int index, Reason reason) {
			this.value.set(index, reason);
			ConfigStore.markDirty();
		}

		public void remove(int index) {
			this.value.remove(index);
			ConfigStore.markDirty();
		}

		@Override
		public JsonElement toJson() {
			JsonArray array = new JsonArray();
			for (Reason reason : this.value) {
				JsonObject row = new JsonObject();
				row.addProperty("text", reason.text);
				row.addProperty("time", reason.time);
				row.addProperty("ip", reason.ip);
				array.add(row);
			}
			return array;
		}

		@Override
		public void fromJson(JsonElement json) {
			List<Reason> loaded = new ArrayList<>();
			for (JsonElement row : json.getAsJsonArray()) {
				if (loaded.size() < LIMIT) {
					JsonObject saved = row.getAsJsonObject();
					loaded.add(new Reason(saved.get("text").getAsString(), saved.get("time").getAsString(), saved.has("ip") && saved.get("ip").getAsBoolean()));
				}
			}
			if (!loaded.isEmpty() && loaded.equals(this.outdated)) {
				return;
			}
			this.value.clear();
			this.value.addAll(loaded);
		}
	}

	/** Кнопка в настройках, в файл не пишется. */
	public static final class Action extends Setting {
		public final String button;
		public final Runnable run;

		public Action(String id, String name, String button, Runnable run) {
			super(id, name);
			this.button = button;
			this.run = run;
		}

		@Override
		public JsonElement toJson() {
			return JsonNull.INSTANCE;
		}

		@Override
		public void fromJson(JsonElement json) {
		}
	}
}
