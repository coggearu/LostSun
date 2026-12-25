package com.lostsun.client;

import com.lostsun.FlashlightItem;
import com.lostsun.LostSunContent;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/** Yellow charge bar in the bottom left corner. */
public class FlashlightHud {
    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        ItemStack stack = client.player.getMainHandStack();
        if (!stack.isOf(LostSunContent.FLASHLIGHT)) stack = client.player.getOffHandStack();
        if (!stack.isOf(LostSunContent.FLASHLIGHT)) return;
        int charge = FlashlightItem.getCharge(stack);
        if (charge <= 0) return;

        int x = 10;
        int y = context.getScaledWindowHeight() - 16;
        context.fill(x - 1, y - 1, x + 81, y + 7, 0xC0000000);
        context.fill(x, y, x + Math.max(1, charge * 80 / FlashlightItem.MAX_CHARGE), y + 6, 0xFFFFD83D);
    }
}
