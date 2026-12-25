package com.lostsun;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.*;

/** White strobes (passive or aggressive) and the red strobe that haunts the player's house. */
public class StrobeManager {
    private static final double CHASE_SPEED = 0.24; // blocks per tick: faster than walking, slower than sprinting
    private static final double RED_SPEED = 0.1; // slow enough to run out of a house
    private static final Map<UUID, Strobe> STROBES = new HashMap<>(); // one per player

    private static class Strobe {
        Vec3d pos;
        BlockPos light;
        StrobeEntity entity;
        Set<BlockPos> house; // only the red strobe
        boolean aggressive;
        boolean chasing;
        int age;
    }

    public static boolean isChasing(ServerPlayerEntity player) {
        Strobe strobe = STROBES.get(player.getUuid());
        return strobe != null && strobe.chasing;
    }

    public static void tick(MinecraftServer server) {
        EternalNight night = EternalNight.get(server);
        ServerWorld world = server.getOverworld();
        LostSunConfig config = LostSunConfig.get();

        if (night.isPhaseTwo() && server.getTicks() % 200 == 0) {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!isTarget(player) || STROBES.containsKey(player.getUuid())) continue;
                if (night.isPhaseThree() && world.getRandom().nextInt(100) < config.redStrobeChance
                        && spawnRed(player)) {
                    continue;
                }
                if (world.getRandom().nextInt(100) < config.strobeSpawnChance && !isHidden(world, player)) {
                    spawn(player, world.getRandom().nextInt(100) < config.strobeAggressiveChance);
                }
            }
        }

        Iterator<Map.Entry<UUID, Strobe>> iterator = STROBES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Strobe> entry = iterator.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Strobe strobe = entry.getValue();
            if (player == null || !update(world, player, strobe)) {
                discard(world, strobe);
                iterator.remove();
            }
        }
        saveLights(night);
    }

    public static void spawn(ServerPlayerEntity player, boolean aggressive) {
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD) return;

        Random random = world.getRandom();
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = 12 + random.nextDouble() * 12;
        BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, BlockPos.ofFloored(
                player.getX() + Math.cos(angle) * distance, player.getY(),
                player.getZ() + Math.sin(angle) * distance));

        Strobe strobe = new Strobe();
        strobe.pos = Vec3d.ofCenter(top.up());
        strobe.aggressive = aggressive;
        add(player, strobe, 15, aggressive ? new StrobeEntity(LostSunContent.STROBE, world) : null);
    }

    /** Appears only inside the house with the player's spawn point, never in a village. */
    public static boolean spawnRed(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BlockPos home = player.getSpawnPointPosition();
        if (world.getRegistryKey() != World.OVERWORLD || home == null
                || player.getSpawnPointDimension() != World.OVERWORLD) return false;
        if (world.getStructureAccessor().getStructureContaining(home, StructureTags.VILLAGE).hasChildren()
                || world.isNearOccupiedPointOfInterest(home)) return false;

        Set<BlockPos> house = Rooms.find(world, home.up());
        BlockPos playerPos = BlockPos.ofFloored(player.getEyePos());
        if (house == null || !house.contains(playerPos)) return false;

        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : house) {
            double distance = Math.sqrt(pos.getSquaredDistance(playerPos));
            if (distance >= 3 && world.getBlockState(pos).isAir() && world.getBlockState(pos.up()).isAir()) {
                spots.add(pos);
            }
        }
        if (spots.isEmpty()) return false;

        Strobe strobe = new Strobe();
        strobe.pos = Vec3d.ofCenter(spots.get(world.getRandom().nextInt(spots.size())));
        strobe.aggressive = true;
        strobe.house = house;
        add(player, strobe, 0, new StrobeEntity(LostSunContent.RED_STROBE, world));
        return true;
    }

    private static void add(ServerPlayerEntity player, Strobe strobe, int level, StrobeEntity entity) {
        ServerWorld world = player.getServerWorld();
        Strobe old = STROBES.remove(player.getUuid());
        if (old != null) discard(world, old);

        setLight(world, strobe, BlockPos.ofFloored(strobe.pos), level);
        if (entity != null) {
            strobe.entity = entity;
            entity.setPosition(strobe.pos.x, strobe.pos.y - 0.5, strobe.pos.z);
            world.spawnEntity(entity);
        }
        STROBES.put(player.getUuid(), strobe);
        saveLights(EternalNight.get(player.getServer()));
    }

    public static void clear(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        EternalNight night = EternalNight.get(server);
        STROBES.values().forEach(strobe -> discard(world, strobe));
        FlashlightManager.clear();
        for (long saved : night.getLights()) {
            Lights.remove(world, BlockPos.fromLong(saved));
        }
        night.setLights(new long[0]);
        STROBES.clear();
    }

    /** Returns false when the strobe should disappear. */
    private static boolean update(ServerWorld world, ServerPlayerEntity player, Strobe strobe) {
        if (!isTarget(player) || player.getServerWorld() != world) return false;
        strobe.age++;
        boolean red = strobe.house != null;
        Vec3d eyes = player.getEyePos();
        double distance = eyes.distanceTo(strobe.pos);
        if (!strobe.chasing && (strobe.age > 20 * 90 || distance > 64)) return false;
        // The only way to escape the red strobe is to leave the house.
        if (red && !strobe.house.contains(BlockPos.ofFloored(eyes))) return false;
        if (red && strobe.age % 4 == 0) {
            world.spawnParticles(new DustParticleEffect(new Vector3f(0.6F, 0.0F, 0.0F), 1.0F),
                    strobe.pos.x, strobe.pos.y, strobe.pos.z, 1, 0.35, 0.35, 0.35, 0.0);
        }

        if (!strobe.aggressive) {
            if (distance <= 10 && canSee(world, player, strobe.pos)) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 40, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 100, 0));
            }
            return true;
        }

        if (!strobe.chasing) {
            strobe.entity.setPosition(strobe.pos.x, strobe.pos.y - 0.5 + Math.sin(strobe.age * 0.1) * 0.1,
                    strobe.pos.z);
            Vec3d toStrobe = strobe.pos.subtract(eyes).normalize();
            strobe.chasing = distance < 48 && player.getRotationVec(1.0F).dotProduct(toStrobe) > 0.95
                    && canSee(world, player, strobe.pos);
            return true;
        }

        if (!red && strobe.age % 10 == 0 && isHidden(world, player)) return false;

        Vec3d goal = player.getPos().add(0, red ? 1.2 : 1.5, 0);
        double left = goal.distanceTo(strobe.pos);
        double speed = red ? RED_SPEED : CHASE_SPEED;
        strobe.pos = strobe.pos.add(goal.subtract(strobe.pos).normalize().multiply(Math.min(speed, left)));
        boolean lit = strobe.age % 6 < 3; // flashing
        setLight(world, strobe, lit ? BlockPos.ofFloored(strobe.pos) : null, red ? 0 : 15);
        strobe.entity.setPosition(strobe.pos.x, strobe.pos.y - 0.5, strobe.pos.z);
        strobe.entity.setInvisible(!lit);

        if (goal.distanceTo(strobe.pos) < 1.0) {
            if (!player.isCreative() && (red || !isHidden(world, player))) player.kill();
            return false;
        }
        return true;
    }

    public static boolean isTarget(ServerPlayerEntity player) {
        return player.isAlive() && !player.isSpectator()
                && player.getWorld().getRegistryKey() == World.OVERWORLD;
    }

    private static boolean canSee(ServerWorld world, ServerPlayerEntity player, Vec3d target) {
        return world.raycast(new RaycastContext(player.getEyePos(), target, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static boolean isHidden(ServerWorld world, ServerPlayerEntity player) {
        return Rooms.find(world, BlockPos.ofFloored(player.getEyePos())) != null;
    }

    private static void setLight(ServerWorld world, Strobe strobe, BlockPos target, int level) {
        if (target != null && target.equals(strobe.light)) return;
        if (strobe.light != null) {
            Lights.remove(world, strobe.light);
            strobe.light = null;
        }
        if (target != null && level > 0 && Lights.place(world, target, level)) strobe.light = target;
    }

    private static void discard(ServerWorld world, Strobe strobe) {
        setLight(world, strobe, null, 0);
        if (strobe.entity != null) strobe.entity.discard();
    }

    private static void saveLights(EternalNight night) {
        List<BlockPos> positions = FlashlightManager.overworldLights();
        for (Strobe strobe : STROBES.values()) {
            if (strobe.light != null) positions.add(strobe.light);
        }
        long[] packed = positions.stream().mapToLong(BlockPos::asLong).sorted().toArray();
        if (!Arrays.equals(packed, night.getLights())) night.setLights(packed);
    }
}
