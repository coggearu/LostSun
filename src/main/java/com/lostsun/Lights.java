package com.lostsun;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

/** Invisible vanilla light blocks used as moving light sources. */
public final class Lights {
    private Lights() {
    }

    /** Puts a light into an empty block. Returns false if the block is occupied. */
    public static boolean place(ServerWorld world, BlockPos pos, int level) {
        if (!world.getBlockState(pos).isAir()) return false;
        world.setBlockState(pos, Blocks.LIGHT.getDefaultState().with(Properties.LEVEL_15, level), Block.NOTIFY_ALL);
        return true;
    }

    public static void remove(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(Blocks.LIGHT)) {
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        }
    }
}
