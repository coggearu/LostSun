package com.lostsun;

import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.*;

public class FlashlightManager {
    private static final int RANGE = 5;
    private static final int DRAIN_TICKS = 12; // a full charge lasts 60 seconds

    private record Beam(ServerWorld world, Map<BlockPos, Integer> lights) {
    }

    private static final Map<UUID, Beam> BEAMS = new HashMap<>();

    public static void tick(MinecraftServer server) {
        Set<UUID> lit = new HashSet<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ItemStack stack = player.getMainHandStack();
            if (!stack.isOf(LostSunContent.FLASHLIGHT)) stack = player.getOffHandStack();
            if (!stack.isOf(LostSunContent.FLASHLIGHT) || !player.isAlive() || player.isSpectator()) continue;

            int charge = FlashlightItem.getCharge(stack);
            if (charge <= 0) continue;
            if (server.getTicks() % DRAIN_TICKS == 0) FlashlightItem.setCharge(stack, charge - 1);
            // Flicker while being chased by a strobe.
            if (LostSunMod.isChased(player) && server.getTicks() % 8 >= 4) continue;

            lit.add(player.getUuid());
            shine(player);
        }

        Iterator<Map.Entry<UUID, Beam>> iterator = BEAMS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Beam> entry = iterator.next();
            if (!lit.contains(entry.getKey())) {
                Beam beam = entry.getValue();
                beam.lights().keySet().forEach(pos -> Lights.remove(beam.world(), pos));
                iterator.remove();
            }
        }
    }

    private static void shine(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Vec3d eyes = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F);
        HitResult hit = world.raycast(new RaycastContext(eyes, eyes.add(look.multiply(RANGE)),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        double reach = Math.max(0, eyes.distanceTo(hit.getPos()) - 0.4);

        // A bright spot at the end of the beam and a weaker one half way.
        Map<BlockPos, Integer> wanted = new HashMap<>();
        wanted.put(BlockPos.ofFloored(eyes.add(look.multiply(reach * 0.45))), 7);
        wanted.put(BlockPos.ofFloored(eyes.add(look.multiply(reach))), 11);

        Beam beam = BEAMS.get(player.getUuid());
        if (beam != null && beam.world() == world && beam.lights().equals(wanted)) return;
        if (beam != null) beam.lights().keySet().forEach(pos -> Lights.remove(beam.world(), pos));

        Map<BlockPos, Integer> placed = new HashMap<>();
        wanted.forEach((pos, level) -> {
            if (Lights.place(world, pos, level)) placed.put(pos, level);
        });
        BEAMS.put(player.getUuid(), new Beam(world, placed));
    }

    /** Overworld positions, saved so they can be removed after a crash. */
    public static List<BlockPos> overworldLights() {
        List<BlockPos> result = new ArrayList<>();
        for (Beam beam : BEAMS.values()) {
            if (beam.world().getRegistryKey() == World.OVERWORLD) result.addAll(beam.lights().keySet());
        }
        return result;
    }

    public static void clear() {
        BEAMS.values().forEach(beam -> beam.lights().keySet().forEach(pos -> Lights.remove(beam.world(), pos)));
        BEAMS.clear();
    }
}
