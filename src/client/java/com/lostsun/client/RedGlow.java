package com.lostsun.client;

import com.lostsun.StrobeEntity;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.*;

/**
 * Vanilla light cannot be coloured, so red light is painted over the block faces around the strobe.
 * It spreads through air only, so it does not leak through walls.
 */
public final class RedGlow {
    private static final float RADIUS = 6.0F;
    private static final float STRENGTH = 0.45F;

    private RedGlow() {
    }

    public static void render(StrobeEntity entity, float tickDelta, MatrixStack matrices,
                              VertexConsumerProvider vertexConsumers) {
        World world = entity.getWorld();
        Vec3d origin = new Vec3d(
                MathHelper.lerp(tickDelta, entity.lastRenderX, entity.getX()),
                MathHelper.lerp(tickDelta, entity.lastRenderY, entity.getY()),
                MathHelper.lerp(tickDelta, entity.lastRenderZ, entity.getZ()));
        Vec3d source = origin.add(0, 0.5, 0);
        VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getLightning());
        Matrix4f matrix = matrices.peek().getPositionMatrix();

        BlockPos start = BlockPos.ofFloored(source);
        Deque<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            BlockPos air = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = air.offset(direction);
                BlockState state = world.getBlockState(next);
                if (state.isSideSolidFullSquare(world, next, direction.getOpposite())) {
                    face(buffer, matrix, origin, source, air, direction);
                } else if (state.getCollisionShape(world, next).isEmpty() && !visited.contains(next)
                        && Vec3d.ofCenter(next).distanceTo(source) < RADIUS) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
    }

    /** One face of an air cell that touches a solid block; brightness fades per corner. */
    private static void face(VertexConsumer buffer, Matrix4f matrix, Vec3d origin, Vec3d source,
                             BlockPos air, Direction direction) {
        Vec3d normal = Vec3d.of(direction.getVector());
        // Slightly inside the air cell, so the glow does not flicker against the block surface.
        Vec3d center = Vec3d.ofCenter(air).add(normal.multiply(0.497));
        boolean alongY = direction.getAxis() == Direction.Axis.Y;
        Vec3d side = direction.getAxis() == Direction.Axis.X ? new Vec3d(0, 0, 0.5) : new Vec3d(0.5, 0, 0);
        Vec3d up = alongY ? new Vec3d(0, 0, 0.5) : new Vec3d(0, 0.5, 0);
        Vec3d[] corners = {
                center.subtract(side).subtract(up), center.add(side).subtract(up),
                center.add(side).add(up), center.subtract(side).add(up)
        };
        // Both windings: face culling keeps only the one turned towards the camera.
        for (int i = 0; i < 4; i++) vertex(buffer, matrix, origin, source, corners[i]);
        for (int i = 3; i >= 0; i--) vertex(buffer, matrix, origin, source, corners[i]);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3d origin, Vec3d source, Vec3d corner) {
        float fade = Math.max(0.0F, 1.0F - (float) corner.distanceTo(source) / RADIUS);
        buffer.vertex(matrix, (float) (corner.x - origin.x), (float) (corner.y - origin.y),
                        (float) (corner.z - origin.z))
                .color(1.0F, 0.02F, 0.0F, STRENGTH * fade)
                .next();
    }
}
