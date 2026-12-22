package dev.funstaff.tools.detect;

import java.util.Arrays;

/**
 * Анализ поворотов одного игрока. Классы игры не используются, время идёт в тиках клиента.
 *
 * Ограничения данных: сервер присылает повороты примерно раз в 2 тика и с шагом 1.4°, поэтому
 * сравнивать точные углы бессмысленно. Все проверки смотрят на несколько тиков вокруг события
 * и повышают подозрение постепенно.
 */
public final class RotationAnalyzer {
	public static final int MAX_TARGETS = 8;

	/** Цель рядом с игроком: номер, центр по горизонтали и границы хитбокса. */
	public record Target(int id, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
	}

	public record Limits(float hitAngle, float aimDeviation, int triggerHits) {
	}

	private static final int HISTORY = 64;
	private static final int BEFORE_HIT = 6;
	private static final int AFTER_HIT = 4;
	private static final int COMBAT = 30;
	private static final int AIM_WINDOW = 30;
	private static final float AIM_TRAVEL = 90;
	private static final float SNAP = 50;
	private static final float SNAP_ERROR = 6;
	private static final float MULTI_SPREAD = 60;
	private static final int MULTI_WINDOW = 20;
	private static final float TOO_CLOSE = 1.2F;
	private static final float DECAY = 0.05F;
	private static final float MAX_ANGLE = 180;

	private final float[] yaw = new float[HISTORY];
	private final int[][] ids = new int[HISTORY][MAX_TARGETS];
	/** Угол между взглядом и ближайшей точкой хитбокса, 0 означает прицел на цели. */
	private final float[][] angle = new float[HISTORY][MAX_TARGETS];
	private final float[][] bearing = new float[HISTORY][MAX_TARGETS];
	private final float[][] distance = new float[HISTORY][MAX_TARGETS];
	private final boolean[] onTarget = new boolean[HISTORY];

	private final float[] level = new float[Cheat.values().length];
	private long tick = -1;
	private long firstTick = Long.MAX_VALUE;
	private long lastCombat = Long.MIN_VALUE / 2;
	private long lastAimCheck;

	private final long[] pendingTick = new long[8];
	private final int[] pendingTarget = new int[8];
	private int pendingCount;

	private final long[] recentTick = new long[8];
	private final int[] recentTarget = new int[8];
	private final float[] recentBearing = new float[8];
	private int recentCount;

	private long pendingSwing = -1;
	private final int[] delays = new int[16];
	private int delayCount;

	/** Нужны ли сейчас цели вокруг: вне боя их можно не искать. */
	public boolean inCombat(long now) {
		return now - this.lastCombat <= COMBAT;
	}

	public float level(Cheat cheat) {
		return this.level[cheat.ordinal()];
	}

	public void swing(long now) {
		if (!this.inCombat(now)) {
			// Вне боя истории целей нет, такой удар оценить нельзя
			this.lastCombat = now;
			return;
		}
		this.lastCombat = now;
		if (this.pendingSwing < 0) {
			this.pendingSwing = now;
		}
	}

	public void hit(long now, int target) {
		if (!this.inCombat(now)) {
			this.lastCombat = now;
			return;
		}
		this.lastCombat = now;
		if (this.pendingCount < this.pendingTick.length) {
			this.pendingTick[this.pendingCount] = now;
			this.pendingTarget[this.pendingCount++] = target;
		}
	}

	/** Вызывается раз в тик после событий этого тика. */
	public void sample(long now, float yawNow, float pitchNow, double x, double y, double z, Target[] targets, int count, Limits limits) {
		if (this.tick >= 0 && now != this.tick + 1) {
			this.resetHistory();
		}
		this.tick = now;
		this.firstTick = Math.min(this.firstTick, now);
		int slot = slot(now);
		this.yaw[slot] = yawNow;
		Arrays.fill(this.ids[slot], -1);
		this.onTarget[slot] = false;

		double yr = Math.toRadians(yawNow);
		double pr = Math.toRadians(pitchNow);
		double lx = -Math.sin(yr) * Math.cos(pr);
		double ly = -Math.sin(pr);
		double lz = Math.cos(yr) * Math.cos(pr);
		for (int i = 0; i < Math.min(count, MAX_TARGETS); i++) {
			Target t = targets[i];
			double cx = (t.minX + t.maxX) / 2 - x;
			double cz = (t.minZ + t.maxZ) / 2 - z;
			this.ids[slot][i] = t.id;
			this.angle[slot][i] = angleToBox(t, x, y, z, lx, ly, lz);
			this.bearing[slot][i] = (float) Math.toDegrees(Math.atan2(-cx, cz));
			this.distance[slot][i] = (float) Math.sqrt(cx * cx + cz * cz);
			this.onTarget[slot] |= this.angle[slot][i] == 0;
		}

		for (int i = 0; i < this.level.length; i++) {
			this.level[i] = Math.max(0, this.level[i] - DECAY);
		}
		this.checkHits(now, limits);
		this.checkSwing(now, limits);
		this.checkAim(now, limits);
	}

	private void resetHistory() {
		this.firstTick = Long.MAX_VALUE;
		this.pendingCount = 0;
		this.pendingSwing = -1;
		this.recentCount = 0;
		this.delayCount = 0;
	}

	private static int slot(long tick) {
		return (int) (tick & HISTORY - 1);
	}

	private boolean known(long t) {
		return t >= this.firstTick && t <= this.tick && t > this.tick - HISTORY;
	}

	private int find(long t, int target) {
		if (this.known(t)) {
			int[] row = this.ids[slot(t)];
			for (int i = 0; i < row.length; i++) {
				if (row[i] == target) {
					return i;
				}
			}
		}
		return -1;
	}

	private void raise(Cheat cheat, float amount) {
		int i = cheat.ordinal();
		this.level[i] = Math.clamp(this.level[i] + amount, 0, 100);
	}

	static float wrap(float degrees) {
		float d = degrees % 360;
		return d >= 180 ? d - 360 : d < -180 ? d + 360 : d;
	}

	/** Точка луча на расстоянии цели прижимается к хитбоксу, угол до неё и есть промах. */
	private static float angleToBox(Target t, double x, double y, double z, double lx, double ly, double lz) {
		double near = 0;
		double far = Double.MAX_VALUE;
		double[] from = {x, y, z};
		double[] look = {lx, ly, lz};
		double[] min = {t.minX, t.minY, t.minZ};
		double[] max = {t.maxX, t.maxY, t.maxZ};
		for (int i = 0; i < 3; i++) {
			if (Math.abs(look[i]) < 1e-9) {
				if (from[i] < min[i] || from[i] > max[i]) {
					far = -1;
				}
				continue;
			}
			double a = (min[i] - from[i]) / look[i];
			double b = (max[i] - from[i]) / look[i];
			near = Math.max(near, Math.min(a, b));
			far = Math.min(far, Math.max(a, b));
		}
		if (near <= far) {
			return 0;
		}
		double dx = (t.minX + t.maxX) / 2 - x;
		double dy = (t.minY + t.maxY) / 2 - y;
		double dz = (t.minZ + t.maxZ) / 2 - z;
		double reach = Math.sqrt(dx * dx + dy * dy + dz * dz);
		double px = Math.clamp(x + lx * reach, t.minX, t.maxX) - x;
		double py = Math.clamp(y + ly * reach, t.minY, t.maxY) - y;
		double pz = Math.clamp(z + lz * reach, t.minZ, t.maxZ) - z;
		double length = Math.sqrt(px * px + py * py + pz * pz);
		if (length < 1e-6) {
			return 0;
		}
		return (float) Math.toDegrees(Math.acos(Math.clamp((px * lx + py * ly + pz * lz) / length, -1, 1)));
	}

	// ---- KillAura ----

	private void checkHits(long now, Limits limits) {
		int done = 0;
		while (done < this.pendingCount && now - this.pendingTick[done] >= AFTER_HIT) {
			long at = this.pendingTick[done];
			// Удары одного тика это размашистая атака: оценивается только цель ближе всего к прицелу
			int target = -1;
			float best = Float.MAX_VALUE;
			while (done < this.pendingCount && this.pendingTick[done] == at) {
				float miss = this.missAround(at, this.pendingTarget[done]);
				if (miss < best) {
					best = miss;
					target = this.pendingTarget[done];
				}
				done++;
			}
			if (target != -1) {
				this.judgeHit(at, target, best, limits);
			}
		}
		if (done > 0) {
			this.pendingCount -= done;
			System.arraycopy(this.pendingTick, done, this.pendingTick, 0, this.pendingCount);
			System.arraycopy(this.pendingTarget, done, this.pendingTarget, 0, this.pendingCount);
		}
	}

	/** Наименьший промах вокруг удара. MAX_VALUE, если цель вплотную или данных мало: удар мог начать бой. */
	private float missAround(long at, int target) {
		float best = Float.MAX_VALUE;
		int seen = 0;
		for (long t = at - BEFORE_HIT; t <= at + AFTER_HIT; t++) {
			int i = this.find(t, target);
			if (i >= 0) {
				if (this.distance[slot(t)][i] < TOO_CLOSE) {
					return Float.MAX_VALUE;
				}
				best = Math.min(best, this.angle[slot(t)][i]);
				seen++;
			}
		}
		return seen >= 8 ? best : Float.MAX_VALUE;
	}

	private void judgeHit(long at, int target, float miss, Limits limits) {
		if (miss >= limits.hitAngle) {
			this.raise(Cheat.KILLAURA, 30);
		} else if (miss >= limits.hitAngle / 2) {
			this.raise(Cheat.KILLAURA, 10);
		} else if (this.isSnap(at, target)) {
			this.raise(Cheat.KILLAURA, 25);
		} else {
			this.raise(Cheat.KILLAURA, -2);
		}
		this.checkMultiTarget(at, target);
	}

	/** Рывок на цель за 1-2 тика и такой же рывок обратно сразу после удара. */
	private boolean isSnap(long at, int target) {
		for (long t = at - 3; t <= at + 1; t++) {
			int i = this.find(t, target);
			if (i < 0 || !this.known(t - 2) || Math.abs(this.angle[slot(t)][i]) > SNAP_ERROR) {
				continue;
			}
			float in = wrap(this.yaw[slot(t)] - this.yaw[slot(t - 2)]);
			if (Math.abs(in) < SNAP) {
				continue;
			}
			for (long back = t + 1; back <= at + AFTER_HIT; back++) {
				float out = this.known(back) ? wrap(this.yaw[slot(back)] - this.yaw[slot(t)]) : 0;
				if (in * out < 0 && Math.abs(out) > Math.abs(in) * 0.6F) {
					return true;
				}
			}
		}
		return false;
	}

	/** Три разные цели в стороне друг от друга за секунду. */
	private void checkMultiTarget(long at, int target) {
		int i = this.find(at, target);
		if (i < 0) {
			return;
		}
		int kept = 0;
		for (int r = 0; r < this.recentCount; r++) {
			if (at - this.recentTick[r] <= MULTI_WINDOW && this.recentTarget[r] != target) {
				this.recentTick[kept] = this.recentTick[r];
				this.recentTarget[kept] = this.recentTarget[r];
				this.recentBearing[kept++] = this.recentBearing[r];
			}
		}
		this.recentCount = Math.min(kept, this.recentTick.length - 1);
		this.recentTick[this.recentCount] = at;
		this.recentTarget[this.recentCount] = target;
		this.recentBearing[this.recentCount++] = this.bearing[slot(at)][i];
		if (this.recentCount < 3) {
			return;
		}
		for (int a = this.recentCount - 3; a < this.recentCount; a++) {
			for (int b = a + 1; b < this.recentCount; b++) {
				if (Math.abs(wrap(this.recentBearing[a] - this.recentBearing[b])) < MULTI_SPREAD) {
					return;
				}
			}
		}
		this.raise(Cheat.KILLAURA, 25);
		this.recentCount = 0;
	}

	// ---- TriggerBot ----

	private void checkSwing(long now, Limits limits) {
		// Поворот может прийти на пару тиков позже взмаха
		if (this.pendingSwing < 0 || now - this.pendingSwing < 2) {
			return;
		}
		long at = this.pendingSwing;
		this.pendingSwing = -1;
		long on = -1;
		for (long t = at + 1; t >= at - 1; t--) {
			if (this.known(t) && this.onTarget[slot(t)]) {
				on = t;
				break;
			}
		}
		if (on < 0) {
			// Удар по воздуху: триггербот так не делает
			this.delayCount = Math.max(0, this.delayCount - 3);
			this.raise(Cheat.TRIGGERBOT, -4);
			return;
		}
		long entered = on;
		while (this.known(entered - 1) && this.onTarget[slot(entered - 1)]) {
			entered--;
		}
		for (long t = entered - 4; t < entered; t++) {
			if (!this.known(t) || this.onTarget[slot(t)]) {
				return;
			}
		}
		if (this.delayCount == this.delays.length) {
			System.arraycopy(this.delays, 1, this.delays, 0, --this.delayCount);
		}
		this.delays[this.delayCount++] = (int) Math.max(0, at - entered);
		if (this.delayCount < limits.triggerHits) {
			return;
		}
		float mean = 0;
		for (int i = 0; i < this.delayCount; i++) {
			mean += this.delays[i];
		}
		mean /= this.delayCount;
		float variance = 0;
		for (int i = 0; i < this.delayCount; i++) {
			variance += (this.delays[i] - mean) * (this.delays[i] - mean);
		}
		if (mean <= 1.5F && variance / this.delayCount <= 0.8F) {
			this.raise(Cheat.TRIGGERBOT, 30);
			this.delayCount /= 2;
		}
	}

	// ---- AimAssist ----

	/** Цель заметно сместилась по углу, а прицел всё это время держится на одном месте относительно неё. */
	private void checkAim(long now, Limits limits) {
		if (!this.inCombat(now) || now - this.lastAimCheck < AIM_WINDOW / 2 || !this.known(now - AIM_WINDOW + 1)) {
			return;
		}
		this.lastAimCheck = now;
		for (int target : this.ids[slot(now)]) {
			if (target != -1) {
				float deviation = this.aimDeviation(now, target);
				if (deviation <= limits.aimDeviation) {
					this.raise(Cheat.AIMASSIST, 20);
					return;
				}
				if (deviation <= limits.aimDeviation * 1.5F) {
					this.raise(Cheat.AIMASSIST, 6);
					return;
				}
			}
		}
	}

	private float aimDeviation(long now, int target) {
		float travel = 0;
		float sum = 0;
		float squares = 0;
		float previous = 0;
		for (int n = 0; n < AIM_WINDOW; n++) {
			long t = now - AIM_WINDOW + 1 + n;
			int i = this.find(t, target);
			if (i < 0 || this.distance[slot(t)][i] < TOO_CLOSE) {
				return MAX_ANGLE;
			}
			float direction = this.bearing[slot(t)][i];
			float error = wrap(this.yaw[slot(t)] - direction);
			if (Math.abs(error) > 45) {
				return MAX_ANGLE;
			}
			if (n > 0) {
				travel += Math.abs(wrap(direction - previous));
			}
			previous = direction;
			sum += error;
			squares += error * error;
		}
		if (travel < AIM_TRAVEL) {
			return MAX_ANGLE;
		}
		float mean = sum / AIM_WINDOW;
		return (float) Math.sqrt(Math.max(0, squares / AIM_WINDOW - mean * mean));
	}
}
