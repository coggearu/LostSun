package com.lostsun.client.mixin;

import com.lostsun.client.LostSunClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** method_23787 is the star brightness (it has no readable name in 1.20.1 mappings). */
@Mixin(ClientWorld.class)
public class ClientWorldMixin {
    @Inject(method = "method_23787", at = @At("HEAD"), cancellable = true)
    private void lostsun$hideStars(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (LostSunClient.starsHidden) cir.setReturnValue(0.0F);
    }

    /** Darker night once the moon is gone. */
    @Inject(method = "getSkyBrightness", at = @At("RETURN"), cancellable = true)
    private void lostsun$darkerNight(float tickDelta, CallbackInfoReturnable<Float> cir) {
        if (LostSunClient.phaseThree && ((ClientWorld) (Object) this).getRegistryKey() == World.OVERWORLD) {
            cir.setReturnValue(cir.getReturnValueF() * 0.2F);
        }
    }
}
