package dev.funstaff.tools.detect;

import dev.funstaff.tools.config.Modules;
import dev.funstaff.tools.detect.RotationAnalyzer.Limits;
import dev.funstaff.tools.detect.RotationAnalyzer.Target;
import dev.funstaff.tools.game.Game;
import dev.funstaff.tools.hud.Notifications;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Связывает анализ с игрой: собирает повороты из пакетов, ищет цели и сообщает о подозрениях. */
public final class DetectorService {
	public static final DetectorService INSTANCE = new DetectorService();
	private static final double TARGET_RANGE = 6.5;
	/** Угол удара мимо цели, допустимый разброс прицела и число мгновенных ударов подряд. */
	private static final Limits LIMITS = new Limits(40, 1.7F, 7);
	/** Подозрение в процентах, с которого приходит уведомление. */
	private static final float ALERT_LEVEL = 60;
	/** Пауза между уведомлениями об одном чите игрока, в тиках. */
	private static final long ALERT_COOLDOWN = 15 * 20;
	private static final Comparator<Suspect> BY_LEVEL = Comparator.comparingDouble((Suspect s) -> s.level).reversed();

	/** Строка списка подозреваемых. */
	public record Suspect(String name, Cheat cheat, int level) {
	}

	private static final class Track {
		final RemotePlayer player;
		final RotationAnalyzer analyzer = new RotationAnalyzer();
		final long[] lastAlert = new long[Cheat.values().length];
		float yaw;
		float pitch;

		Track(RemotePlayer player) {
			this.player = player;
			this.yaw = player.getYHeadRot();
			this.pitch = player.getXRot();
		}
	}

	private final Int2ObjectMap<Track> tracks = new Int2ObjectOpenHashMap<>();
	private final Target[] targets = new Target[RotationAnalyzer.MAX_TARGETS];
	private List<Suspect> suspects = List.of();
	private @Nullable ClientLevel level;
	private long tick;

	private DetectorService() {
	}

	private @Nullable Track track(@Nullable Entity entity) {
		if (!(entity instanceof RemotePlayer player)) {
			return null;
		}
		Track track = this.tracks.get(player.getId());
		if (track == null || track.player != player) {
			track = new Track(player);
			this.tracks.put(player.getId(), track);
		}
		return track;
	}

	public void onRotation(@Nullable Entity entity, float yaw, float pitch) {
		Track track = this.track(entity);
		if (track != null) {
			track.yaw = yaw;
			track.pitch = pitch;
		}
	}

	public void onHead(@Nullable Entity entity, float yaw) {
		Track track = this.track(entity);
		if (track != null) {
			track.yaw = yaw;
		}
	}

	public void onSwing(@Nullable Entity entity) {
		Track track = this.track(entity);
		if (track != null) {
			track.analyzer.swing(this.tick + 1);
		}
	}

	public void onHit(@Nullable Entity attacker, @Nullable Entity victim) {
		Track track = this.track(attacker);
		if (track != null && victim != null) {
			track.analyzer.hit(this.tick + 1, victim.getId());
		}
	}

	public List<Suspect> suspects() {
		return this.suspects;
	}

	public void clear() {
		this.tracks.clear();
		this.suspects = List.of();
		this.level = null;
	}

	public void tick(Minecraft minecraft) {
		if (minecraft.level == null || minecraft.isPaused()) {
			return;
		}
		if (this.level != minecraft.level) {
			this.clear();
			this.level = minecraft.level;
		}
		this.tick++;
		List<Suspect> found = new ArrayList<>();
		Iterator<Track> iterator = this.tracks.values().iterator();
		while (iterator.hasNext()) {
			Track track = iterator.next();
			if (track.player.isRemoved()) {
				iterator.remove();
				continue;
			}
			Vec3 feet = position(track.player);
			int count = track.analyzer.inCombat(this.tick) ? this.collectTargets(minecraft.level, track.player, feet) : 0;
			track.analyzer.sample(this.tick, track.yaw, track.pitch, feet.x, feet.y + track.player.getEyeHeight(), feet.z, this.targets, count, LIMITS);
			this.report(track, found);
		}
		found.sort(BY_LEVEL);
		this.suspects = found;
	}

	/** Последняя позиция от сервера, без сглаживания. Своя позиция известна точно. */
	private static Vec3 position(Entity entity) {
		return entity instanceof RemotePlayer ? entity.getPositionCodec().getBase() : entity.position();
	}

	private int collectTargets(ClientLevel level, RemotePlayer player, Vec3 feet) {
		AABB area = player.getBoundingBox().inflate(TARGET_RANGE);
		List<Entity> near = level.getEntities(player, area, e -> e instanceof LivingEntity living && living.isAlive() && !e.isSpectator() && e.getVehicle() != player);
		if (near.size() > RotationAnalyzer.MAX_TARGETS) {
			near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(feet)));
		}
		int count = Math.min(near.size(), RotationAnalyzer.MAX_TARGETS);
		for (int i = 0; i < count; i++) {
			Entity entity = near.get(i);
			AABB box = entity.getBoundingBox();
			this.targets[i] = new Target(entity.getId(), box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
		}
		return count;
	}

	private void report(Track track, List<Suspect> found) {
		Cheat worst = null;
		float worstLevel = 0;
		for (Cheat cheat : Cheat.values()) {
			float value = Math.min(100, track.analyzer.level(cheat));
			if (value > worstLevel) {
				worst = cheat;
				worstLevel = value;
			}
			if (value >= ALERT_LEVEL) {
				this.alert(track, cheat, Math.round(value));
			}
		}
		if (worst != null && worstLevel >= Modules.SUSPECT_LEVEL.getFloat()) {
			found.add(new Suspect(Game.name(track.player.getGameProfile()), worst, Math.round(worstLevel)));
		}
	}

	private void alert(Track track, Cheat cheat, int value) {
		long last = track.lastAlert[cheat.ordinal()];
		if (last != 0 && this.tick - last < ALERT_COOLDOWN) {
			return;
		}
		track.lastAlert[cheat.ordinal()] = this.tick;
		String name = Game.name(track.player.getGameProfile());
		Notifications.player(cheat.icon, name, name + ": " + cheat.title + " " + value + "%", "Клик: телепорт и проверка", true);
	}
}
