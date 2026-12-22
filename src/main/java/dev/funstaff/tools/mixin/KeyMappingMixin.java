package dev.funstaff.tools.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.funstaff.tools.Binds;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
	/** Игра вызывает click только без открытого экрана, и для клавиш, и для кнопок мыши. */
	@Inject(method = "click", at = @At("HEAD"), cancellable = true)
	private static void funstaff$onClick(InputConstants.Key key, CallbackInfo ci) {
		if (Binds.onGameKey(key)) {
			ci.cancel();
		}
	}
}
