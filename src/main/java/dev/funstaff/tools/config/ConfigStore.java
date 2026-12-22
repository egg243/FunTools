package dev.funstaff.tools.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.funstaff.tools.FunStaffTools;
import dev.funstaff.tools.hud.HudElement;
import dev.funstaff.tools.hud.HudManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** config/funstafftools/config.json. Повреждённый файл сохраняется рядом с именем config.broken.json. */
public final class ConfigStore {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final int SAVE_DELAY = 40;
	private static int dirtyTicks = -1;

	private ConfigStore() {
	}

	private static Path file() {
		return FunStaffTools.directory().resolve("config.json");
	}

	static void markDirty() {
		dirtyTicks = SAVE_DELAY;
	}

	public static void positionsChanged() {
		markDirty();
	}

	/** Запись откладывается, чтобы ползунок не писал файл на каждое движение. */
	public static void tick() {
		if (dirtyTicks > 0 && --dirtyTicks == 0) {
			save();
		}
	}

	public static void flush() {
		if (dirtyTicks > 0) {
			save();
		}
	}

	public static void load() {
		Path file = file();
		if (!Files.exists(file)) {
			return;
		}
		JsonObject root;
		try {
			root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			FunStaffTools.LOGGER.error("Не удалось прочитать {}, беру настройки по умолчанию", file, e);
			keepBroken(file);
			return;
		}
		if (root.get("modules") instanceof JsonObject modules) {
			for (Module module : Modules.ALL) {
				if (modules.get(module.id) instanceof JsonObject saved) {
					apply(module.id + ".enabled", saved.get("enabled"), json -> module.setEnabled(json.getAsBoolean()));
					apply(module.id + ".favorite", saved.get("favorite"), json -> module.setFavorite(json.getAsBoolean()));
					for (Setting setting : module.settings) {
						apply(setting.id, saved.get(setting.id), setting::fromJson);
					}
				}
			}
		}
		if (root.get("hud") instanceof JsonObject hud) {
			for (HudElement element : HudManager.ELEMENTS) {
				if (hud.get(element.id) instanceof JsonObject saved) {
					apply(element.id + ".x", saved.get("x"), json -> element.setX(json.getAsFloat()));
					apply(element.id + ".y", saved.get("y"), json -> element.setY(json.getAsFloat()));
				}
			}
		}
		dirtyTicks = -1;
	}

	private interface Loader {
		void load(JsonElement json);
	}

	/** Одно неверное значение не должно сбрасывать остальные. */
	private static void apply(String name, JsonElement json, Loader loader) {
		if (json == null || json.isJsonNull()) {
			return;
		}
		try {
			loader.load(json);
		} catch (RuntimeException e) {
			FunStaffTools.LOGGER.warn("Неверное значение {} в config.json: {}", name, json);
		}
	}

	private static void keepBroken(Path file) {
		try {
			Files.move(file, file.resolveSibling("config.broken.json"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			FunStaffTools.LOGGER.error("Не удалось сохранить копию повреждённого файла", e);
		}
	}

	private static void save() {
		dirtyTicks = -1;
		JsonObject modules = new JsonObject();
		for (Module module : Modules.ALL) {
			JsonObject saved = new JsonObject();
			saved.addProperty("enabled", module.isEnabled());
			saved.addProperty("favorite", module.isFavorite());
			for (Setting setting : module.settings) {
				if (!(setting instanceof Setting.Action)) {
					saved.add(setting.id, setting.toJson());
				}
			}
			modules.add(module.id, saved);
		}
		JsonObject hud = new JsonObject();
		for (HudElement element : HudManager.ELEMENTS) {
			JsonObject saved = new JsonObject();
			saved.addProperty("x", element.x());
			saved.addProperty("y", element.y());
			hud.add(element.id, saved);
		}
		JsonObject root = new JsonObject();
		root.add("modules", modules);
		root.add("hud", hud);
		Path file = file();
		Path temp = file.resolveSibling("config.json.tmp");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(temp, GSON.toJson(root));
			Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			FunStaffTools.LOGGER.error("Не удалось сохранить {}", file, e);
		}
	}
}
