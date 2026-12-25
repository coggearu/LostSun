package com.lostsun.client.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.RotatingCubeMapRenderer;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replaces the rotating panorama with a still picture. */
@Mixin(TitleScreen.class)
public class TitleScreenMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/RotatingCubeMapRenderer;render(FF)V"))
    private void lostsun$background(RotatingCubeMapRenderer renderer, float panoramaDelta, float alpha,
                                    DrawContext context, int mouseX, int mouseY, float delta) {
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        // Cover the whole window and keep the 16:9 proportions.
        float scale = Math.max(width / 1920.0F, height / 1080.0F);
        int w = (int) Math.ceil(1920 * scale);
        int h = (int) Math.ceil(1080 * scale);
        context.drawTexture(new Identifier("lostsun", "textures/gui/menu_background.png"),
                (width - w) / 2, (height - h) / 2, 0.0F, 0.0F, w, h, w, h);
    }
}
