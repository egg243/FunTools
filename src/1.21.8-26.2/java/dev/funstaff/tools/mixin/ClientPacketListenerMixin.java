package dev.funstaff.tools.mixin;

import dev.funstaff.tools.detect.DetectorService;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.world.damagesource.DamageTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Берёт повороты прямо из пакетов: у модели игрока они уже сглажены интерполяцией. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Shadow
	private ClientLevel level;

	@Inject(method = "handleMoveEntity", at = @At("TAIL"))
	private void funstaff$move(ClientboundMoveEntityPacket packet, CallbackInfo ci) {
		if (packet.hasRotation()) {
			DetectorService.INSTANCE.onRotation(packet.getEntity(this.level), packet.getYRot(), packet.getXRot());
		}
	}

	@Inject(method = "handleEntityPositionSync", at = @At("TAIL"))
	private void funstaff$sync(ClientboundEntityPositionSyncPacket packet, CallbackInfo ci) {
		DetectorService.INSTANCE.onRotation(this.level.getEntity(packet.id()), packet.values().yRot(), packet.values().xRot());
	}

	@Inject(method = "handleRotateMob", at = @At("TAIL"))
	private void funstaff$head(ClientboundRotateHeadPacket packet, CallbackInfo ci) {
		DetectorService.INSTANCE.onHead(packet.getEntity(this.level), packet.getYHeadRot());
	}

	@Inject(method = "handleAnimate", at = @At("TAIL"))
	private void funstaff$swing(ClientboundAnimatePacket packet, CallbackInfo ci) {
		if (packet.getAction() == ClientboundAnimatePacket.SWING_MAIN_HAND || packet.getAction() == ClientboundAnimatePacket.SWING_OFF_HAND) {
			DetectorService.INSTANCE.onSwing(this.level.getEntity(packet.getId()));
		}
	}

	@Inject(method = "handleDamageEvent", at = @At("TAIL"))
	private void funstaff$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
		if (packet.sourceCauseId() == packet.sourceDirectId() && packet.sourceType().is(DamageTypes.PLAYER_ATTACK)) {
			DetectorService.INSTANCE.onHit(this.level.getEntity(packet.sourceCauseId()), this.level.getEntity(packet.entityId()));
		}
	}
}
