package dev.funstaff.tools.hud;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.detect.Cheat;
import dev.funstaff.tools.detect.DetectorService;
import dev.funstaff.tools.detect.DetectorService.Suspect;
import dev.funstaff.tools.render.Icon;
import dev.funstaff.tools.render.Theme;
import java.util.ArrayList;
import java.util.List;

final class SuspectsElement extends ListElement {
	private static final List<Suspect> SAMPLE = List.of(new Suspect("Player_1", Cheat.KILLAURA, 82), new Suspect("Player_2", Cheat.AIMASSIST, 40));
	private List<Suspect> source = List.of();
	private int limit;
	private List<Row> rows = List.of();

	SuspectsElement() {
		super("suspects", Modules.SUSPECTS, 0, 0.3F, Icon.TARGET, "Подозреваемые");
	}

	@Override
	List<Row> rows(boolean preview) {
		List<Suspect> current = DetectorService.INSTANCE.suspects();
		if (preview && current.isEmpty()) {
			current = SAMPLE;
		}
		if (current != this.source || this.limit != Modules.SUSPECT_ROWS.getInt()) {
			this.source = current;
			this.limit = Modules.SUSPECT_ROWS.getInt();
			List<Row> next = new ArrayList<>();
			for (Suspect suspect : current.subList(0, Math.min(current.size(), this.limit))) {
				int color = Theme.mix(Theme.MUTED, 0xFFFF5C5C, suspect.level() / 100F);
				next.add(new Row(suspect.cheat().icon, suspect.name(), suspect.level() + "%", color));
			}
			this.rows = next;
		}
		return this.rows;
	}
}
