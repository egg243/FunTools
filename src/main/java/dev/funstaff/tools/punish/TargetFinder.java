package dev.funstaff.tools.punish;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Игрок под прицелом. У обычного прицела игры дальность всего несколько блоков. */
public final class TargetFinder {
	private static final double MARGIN = 0.1;

	private TargetFinder() {
	}

	public static @Nullable Player find(Minecraft minecraft, double range, boolean throughBlocks) {
		Entity camera = minecraft.getCameraEntity();
		if (camera == null || minecraft.level == null) {
			return null;
		}
		Vec3 from = camera.getEyePosition();
		Vec3 to = from.add(camera.getViewVector(1).scale(range));
		if (!throughBlocks) {
			HitResult block = camera.pick(range, 1, false);
			if (block.getType() != HitResult.Type.MISS) {
				to = block.getLocation();
			}
		}
		Player nearest = null;
		double best = Double.MAX_VALUE;
		for (Player player : minecraft.level.players()) {
			if (player == minecraft.player || player == camera) {
				continue;
			}
			var box = player.getBoundingBox().inflate(MARGIN);
			Optional<Vec3> hit = box.clip(from, to);
			double distance = box.contains(from) ? 0 : hit.map(from::distanceToSqr).orElse(Double.MAX_VALUE);
			if (distance < best) {
				best = distance;
				nearest = player;
			}
		}
		return nearest;
	}
}
