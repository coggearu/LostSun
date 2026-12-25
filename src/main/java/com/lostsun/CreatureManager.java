package com.lostsun;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;

import java.util.*;

/** Spawns stalkers and the demon that watches from the sky. */
public class CreatureManager {
    private static final class Demon {
        StrobeEntity entity;
        Vec3d offset;
        int age;
    }

    private static final Map<UUID, StalkerEntity> STALKERS = new HashMap<>();
    private static final Map<UUID, Demon> DEMONS = new HashMap<>();

    public static boolean isChasing(ServerPlayerEntity player) {
        StalkerEntity stalker = STALKERS.get(player.getUuid());
        return stalker != null && !stalker.isRemoved() && stalker.isHunting(player);
    }

    public static boolean isWatched(ServerPlayerEntity player) {
        StalkerEntity stalker = STALKERS.get(player.getUuid());
        return stalker != null && !stalker.isRemoved() && stalker.isWatching(player);
    }

    public static void tick(MinecraftServer server) {
        STALKERS.values().removeIf(StalkerEntity::isRemoved);
        EternalNight night = EternalNight.get(server);

        if (server.getTicks() % 200 == 0) {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!StrobeManager.isTarget(player)) continue;
                Random random = player.getServerWorld().getRandom();
                if (night.isStalkerTime() && !STALKERS.containsKey(player.getUuid())
                        && random.nextInt(100) < LostSunConfig.get().stalkerChance
                        && Rooms.find(player.getServerWorld(), BlockPos.ofFloored(player.getEyePos())) == null) {
                    if (spawnStalker(player, random.nextBoolean())) night.announceStalker(server);
                }
                if (night.isPhaseTwo() && !DEMONS.containsKey(player.getUuid())
                        && random.nextInt(100) < LostSunConfig.get().demonChance) {
                    spawnDemon(player);
                }
            }
        }

        Iterator<Map.Entry<UUID, Demon>> iterator = DEMONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Demon> entry = iterator.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Demon demon = entry.getValue();
            if (player == null || !player.isAlive() || player.getWorld() != demon.entity.getWorld()
                    || ++demon.age > 20 * 30) {
                demon.entity.discard();
                iterator.remove();
            } else {
                place(demon, player);
            }
        }
    }

    public static boolean spawnStalker(ServerPlayerEntity player, boolean mad) {
        ServerWorld world = player.getServerWorld();
        StalkerEntity old = STALKERS.remove(player.getUuid());
        if (old != null) old.discard();

        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = world.getRandom().nextDouble() * Math.PI * 2;
            double distance = 20 + world.getRandom().nextDouble() * 10;
            BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, BlockPos.ofFloored(
                    player.getX() + Math.cos(angle) * distance, player.getY(),
                    player.getZ() + Math.sin(angle) * distance));
            if (!world.getFluidState(top.down()).isEmpty()) continue;

            StalkerEntity stalker = new StalkerEntity(LostSunContent.STALKER, world);
            stalker.refreshPositionAndAngles(top.getX() + 0.5, top.getY(), top.getZ() + 0.5, 0.0F, 0.0F);
            if (!world.isSpaceEmpty(stalker)) continue;

            stalker.setUp(player, mad);
            world.spawnEntity(stalker);
            STALKERS.put(player.getUuid(), stalker);
            return true;
        }
        return false;
    }

    public static void spawnDemon(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        Demon old = DEMONS.remove(player.getUuid());
        if (old != null) old.entity.discard();

        double angle = world.getRandom().nextDouble() * Math.PI * 2;
        Demon demon = new Demon();
        demon.offset = new Vec3d(Math.cos(angle) * 32, 22, Math.sin(angle) * 32);
        demon.entity = new StrobeEntity(LostSunContent.DEMON, world);
        place(demon, player);
        world.spawnEntity(demon.entity);
        DEMONS.put(player.getUuid(), demon);
    }

    private static void place(Demon demon, ServerPlayerEntity player) {
        Vec3d pos = player.getPos().add(demon.offset);
        demon.entity.setPosition(pos.x, pos.y, pos.z);
    }

    public static void clear(MinecraftServer server) {
        STALKERS.values().forEach(StalkerEntity::discard);
        DEMONS.values().forEach(demon -> demon.entity.discard());
        STALKERS.clear();
        DEMONS.clear();
    }
}
