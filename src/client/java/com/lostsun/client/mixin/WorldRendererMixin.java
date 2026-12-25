package com.lostsun.client.mixin;

import com.lostsun.client.LostSunClient;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Swaps the moon texture for an empty one in phase three. */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @Redirect(method = "renderSky(Lnet/minecraft/client/util/math/MatrixStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/render/Camera;ZLjava/lang/Runnable;)V",
            at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;setShaderTexture(ILnet/minecraft/util/Identifier;)V"))
    private void lostsun$hideMoon(int slot, Identifier texture) {
        if (LostSunClient.phaseThree && texture.getPath().endsWith("moon_phases.png")) {
            texture = new Identifier("lostsun", "textures/environment/no_moon.png");
        }
        RenderSystem.setShaderTexture(slot, texture);
    }
}
