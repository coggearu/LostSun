package com.lostsun;

import net.minecraft.block.DoorBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Set;
import java.util.UUID;

/** A black figure with eyes. It can be scared away but never killed. */
public class StalkerEntity extends PathAwareEntity {
    private static final TrackedData<Boolean> MAD =
            DataTracker.registerData(StalkerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final float SCARE_DAMAGE = 16.0F;

    private enum State { IDLE, CHASE, BREAK, LEAVE }

    private State state = State.IDLE;
    private UUID target;
    private BlockPos door;
    private int stateTicks;
    private int lookTicks;
    private int cooldown;
    private int hits;
    private int leaveTicks;
    private float leaveSpeed = 1.0F;
    private float damageTaken;

    public StalkerEntity(EntityType<? extends StalkerEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 1000.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0);
    }

    public void setUp(ServerPlayerEntity player, boolean mad) {
        target = player.getUuid();
        dataTracker.set(MAD, mad);
        if (mad) {
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        }
    }

    public boolean isMad() {
        return dataTracker.get(MAD);
    }

    public boolean isWatching(ServerPlayerEntity player) {
        return state == State.IDLE && player.getUuid().equals(target);
    }

    public boolean isHunting(ServerPlayerEntity player) {
        return (state == State.CHASE || state == State.BREAK) && player.getUuid().equals(target);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(MAD, false);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public void tickMovement() {
        tickHandSwing();
        super.tickMovement();
    }

    @Override
    protected void mobTick() {
        ServerWorld world = (ServerWorld) getWorld();
        ServerPlayerEntity player = target == null ? null : world.getServer().getPlayerManager().getPlayer(target);
        if (player == null || player.getServerWorld() != world || !StrobeManager.isTarget(player)) {
            discard();
            return;
        }
        stateTicks++;
        if (cooldown > 0) cooldown--;
        if (state != State.LEAVE) getLookControl().lookAt(player, 30.0F, 30.0F);

        switch (state) {
            case IDLE -> idle(player);
            case CHASE -> chase(world, player);
            case BREAK -> breakDoor(world, player);
            case LEAVE -> leave(player);
        }
    }

    private void change(State next) {
        state = next;
        stateTicks = 0;
        getNavigation().stop();
    }

    private void idle(ServerPlayerEntity player) {
        Vec3d toMe = getEyePos().subtract(player.getEyePos());
        boolean looked = toMe.length() < 48 && player.getRotationVec(1.0F).dotProduct(toMe.normalize()) > 0.97
                && player.canSee(this);
        lookTicks = looked ? lookTicks + 1 : 0;
        if (!isMad() && lookTicks >= 40) scare(60, 1.0F);
        else if (isMad() && lookTicks > 20) change(State.CHASE);
        else if (stateTicks > 20 * 90 || distanceTo(player) > 64) discard();
    }

    private void chase(ServerWorld world, ServerPlayerEntity player) {
        if (stateTicks > 20 * 90) {
            scare(60, 1.0F);
            return;
        }
        Set<BlockPos> room = Rooms.find(world, BlockPos.ofFloored(player.getEyePos()));
        if (room != null && !room.contains(BlockPos.ofFloored(getEyePos()))) {
            // The player locked himself in: half the time it gives up, half the time it breaks in.
            door = random.nextBoolean() ? findDoor(world, room) : null;
            if (door == null) {
                scare(80, 1.0F);
            } else {
                hits = 0;
                change(State.BREAK);
            }
            return;
        }
        if (stateTicks % 10 == 1) getNavigation().startMovingTo(player, 1.1);
        if (cooldown == 0 && distanceTo(player) < 2.2F && canSee(player)) {
            swingHand(Hand.MAIN_HAND);
            player.damage(world.getDamageSources().mobAttack(this), 6.0F);
            cooldown = 20;
        }
    }

    private void breakDoor(ServerWorld world, ServerPlayerEntity player) {
        if (!(world.getBlockState(door).getBlock() instanceof DoorBlock)
                || Rooms.find(world, BlockPos.ofFloored(player.getEyePos())) == null) {
            change(State.CHASE);
            return;
        }
        if (stateTicks > 20 * 30) {
            scare(80, 1.0F);
            return;
        }
        if (squaredDistanceTo(Vec3d.ofBottomCenter(door)) > 6.25) {
            if (stateTicks % 10 == 1) {
                getNavigation().startMovingTo(door.getX() + 0.5, door.getY(), door.getZ() + 0.5, 1.1);
            }
            return;
        }
        getNavigation().stop();
        getLookControl().lookAt(door.getX() + 0.5, door.getY() + 1.0, door.getZ() + 0.5);
        if (cooldown > 0) return;
        cooldown = 20;
        swingHand(Hand.MAIN_HAND);
        world.playSound(null, door, SoundEvents.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, SoundCategory.HOSTILE, 1.0F, 1.0F);
        if (++hits >= 5) {
            world.breakBlock(door, true, this);
            change(State.CHASE);
        }
    }

    private BlockPos findDoor(ServerWorld world, Set<BlockPos> room) {
        BlockPos best = null;
        for (BlockPos cell : room) {
            for (Direction direction : Direction.values()) {
                BlockPos next = cell.offset(direction);
                if (!(world.getBlockState(next).getBlock() instanceof DoorBlock)) continue;
                boolean upper = world.getBlockState(next).get(Properties.DOUBLE_BLOCK_HALF).asString().equals("upper");
                BlockPos lower = upper ? next.down() : next;
                if (best == null || squaredDistanceTo(Vec3d.ofCenter(lower)) < squaredDistanceTo(Vec3d.ofCenter(best))) {
                    best = lower;
                }
            }
        }
        return best;
    }

    private void scare(int ticks, float speed) {
        leaveTicks = ticks;
        leaveSpeed = speed;
        change(State.LEAVE);
    }

    private void leave(ServerPlayerEntity player) {
        if (stateTicks % 10 == 1) {
            Vec3d away = getPos().subtract(player.getPos()).multiply(1, 0, 1).normalize().multiply(16);
            getNavigation().startMovingTo(getX() + away.x, getY(), getZ() + away.z, leaveSpeed);
        }
        if (stateTicks >= leaveTicks) discard();
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.damage(source, amount); // /kill
        if (!(source.getAttacker() instanceof PlayerEntity) || timeUntilRegen > 10) return false;
        if (!super.damage(source, 0.01F)) return false;
        damageTaken += amount;
        if (damageTaken >= SCARE_DAMAGE && state != State.LEAVE) scare(100, 1.7F);
        else if (isMad() && state == State.IDLE) change(State.CHASE);
        return true;
    }
}
