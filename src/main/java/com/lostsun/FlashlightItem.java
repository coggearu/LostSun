package com.lostsun;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Wind-up flashlight: every right click adds charge. */
public class FlashlightItem extends Item {
    public static final int MAX_CHARGE = 100;
    private static final int CHARGE_PER_CLICK = 10;

    public FlashlightItem(Settings settings) {
        super(settings);
    }

    public static int getCharge(ItemStack stack) {
        return stack.getNbt() == null ? 0 : stack.getNbt().getInt("Charge");
    }

    public static void setCharge(ItemStack stack, int charge) {
        stack.getOrCreateNbt().putInt("Charge", Math.max(0, Math.min(MAX_CHARGE, charge)));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient) {
            setCharge(stack, getCharge(stack) + CHARGE_PER_CLICK);
            world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_LEVER_CLICK,
                    SoundCategory.PLAYERS, 0.4F, 1.4F);
        }
        return TypedActionResult.consume(stack);
    }

    /** Stops the hand from bobbing every time the charge changes. */
    @Override
    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }
}
