package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.Module;
import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.config.Setting;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Theme;
import java.util.ArrayList;
import java.util.List;

final class KeybindsElement extends ListElement {
	private static final long REFRESH = 250;
	private List<Row> rows = List.of();
	private long updated = Long.MIN_VALUE / 2;

	KeybindsElement() {
		super("keybinds", Modules.KEYBINDS, 0, 0.1F, Icon.KEYBOARD, "Бинды");
	}

	@Override
	List<Row> rows(boolean preview) {
		long now = Game.millis();
		if (now - this.updated >= REFRESH) {
			this.updated = now;
			List<Row> next = new ArrayList<>();
			add(next, Modules.INTERFACE, "Меню", Modules.MENU_KEY);
			add(next, Modules.BAN, "Бан", Modules.BAN_KEY);
			add(next, Modules.MUTE, "Мут по нику", Modules.MUTE_BUTTON);
			add(next, Modules.SPEC, "Принять спек", Modules.SPEC_KEY);
			this.rows = next;
		}
		return this.rows;
	}

	private static void add(List<Row> rows, Module module, String label, Setting.Key key) {
		if (module.isEnabled() && key.isBound()) {
			rows.add(new Row(module.icon, label, key.display(), Theme.MUTED));
		}
	}
}
