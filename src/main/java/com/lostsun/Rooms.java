package com.lostsun;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

public final class Rooms {
    private static final int LIMIT = 2000;

    private Rooms() {
    }

    /** The air cells of the enclosed room around a position, or null if it reaches open sky. */
    public static Set<BlockPos> find(ServerWorld world, BlockPos start) {
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            if (world.isSkyVisible(current)) return null;
            for (Direction direction : Direction.values()) {
                BlockPos next = current.offset(direction);
                if (visited.contains(next)) continue;
                BlockState state = world.getBlockState(next);
                boolean open = state.contains(Properties.OPEN) && state.get(Properties.OPEN);
                if (!open && !state.getCollisionShape(world, next).isEmpty()) continue; // wall or closed door
                visited.add(next);
                if (visited.size() > LIMIT) return null; // too big to count as a room
                queue.add(next);
            }
        }
        return visited;
    }
}
