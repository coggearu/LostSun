package com.lostsun;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameRules;
import net.minecraft.world.PersistentState;

/** Phase 1: the last night begins and morning never comes. Saved per world. */
public class EternalNight extends PersistentState {
    private static final long DAY = 24000L;
    private static final long DUSK = 13000L;
    private static final long MIDNIGHT = 18000L;

    private boolean active;
    private long darkTicks;
    private long phaseTwoTicks;
    private long phaseThreeTicks;
    private boolean stalkerJoined;
    /** Light blocks placed by strobes, saved so they can be removed after a crash. */
    private long[] lights = new long[0];

    public static EternalNight get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager()
                .getOrCreate(EternalNight::fromNbt, EternalNight::new, "lostsun_eternal_night");
    }

    private static EternalNight fromNbt(NbtCompound nbt) {
        EternalNight state = new EternalNight();
        state.active = nbt.getBoolean("Active");
        state.darkTicks = nbt.getLong("DarkTicks");
        state.phaseTwoTicks = nbt.getLong("PhaseTwoTicks");
        state.phaseThreeTicks = nbt.getLong("PhaseThreeTicks");
        state.stalkerJoined = nbt.getBoolean("StalkerJoined");
        state.lights = nbt.getLongArray("Lights");
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        nbt.putBoolean("Active", active);
        nbt.putLong("DarkTicks", darkTicks);
        nbt.putLong("PhaseTwoTicks", phaseTwoTicks);
        nbt.putLong("PhaseThreeTicks", phaseThreeTicks);
        nbt.putBoolean("StalkerJoined", stalkerJoined);
        nbt.putLongArray("Lights", lights);
        return nbt;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isPhaseTwo() {
        return active && darkTicks >= LostSunConfig.get().daysUntilPhaseTwo * DAY;
    }

    public boolean isPhaseThree() {
        return isPhaseTwo() && phaseTwoTicks > 100
                && phaseTwoTicks >= LostSunConfig.get().daysUntilPhaseThree * DAY;
    }

    /** Stalkers come on the second day of phase three. */
    public boolean isStalkerTime() {
        return isPhaseThree() && phaseThreeTicks >= DAY;
    }

    public void announceStalker(MinecraftServer server) {
        if (stalkerJoined) return;
        stalkerJoined = true;
        markDirty();
        server.getPlayerManager().broadcast(
                Text.literal("Stalker joined the game").formatted(Formatting.YELLOW), false);
    }

    public long[] getLights() {
        return lights;
    }

    public void setLights(long[] value) {
        lights = value;
        markDirty();
    }

    private static long startTime() {
        return (LostSunConfig.get().daysUntilEternalNight - 1) * DAY + DUSK;
    }

    /** Story messages. The counters are saved, so each message appears once. */
    private void announce(MinecraftServer server) {
        if (darkTicks == 1) say(server, "04.30.18", false);
        if (darkTicks == 61) say(server, "God was killed", false);
        if (darkTicks == 81) say(server, "The sun is gone", true);

        // Wait until the phase one messages are over.
        if (!isPhaseTwo() || darkTicks <= 100) {
            phaseTwoTicks = 0;
            phaseThreeTicks = 0;
            return;
        }
        phaseTwoTicks++;
        if (phaseTwoTicks == 1) say(server, "05.03.18", false);
        if (phaseTwoTicks == 61) say(server, "The stars is gone", true);

        if (!isPhaseThree()) {
            phaseThreeTicks = 0;
            return;
        }
        phaseThreeTicks++;
        if (phaseThreeTicks == 1) say(server, "04.07.18", false);
        if (phaseThreeTicks == 61) say(server, "The moon are gone", true);
    }

    private static void say(MinecraftServer server, String message, boolean darkRed) {
        Text text = darkRed ? Text.literal(message).formatted(Formatting.DARK_RED) : Text.literal(message);
        server.getPlayerManager().broadcast(text, false);
    }

    public static void tick(MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        EternalNight state = get(server);
        long time = world.getTimeOfDay();

        if (!state.active) {
            if (time < startTime()) return;
            state.active = true;
            state.markDirty();
        }

        state.darkTicks++;
        state.announce(server);
        state.markDirty();

        long timeOfDay = time % DAY;
        GameRules.BooleanRule cycle = world.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE);
        // Let the sun set naturally, then stop time at midnight.
        boolean sunSetting = timeOfDay >= DUSK && timeOfDay < MIDNIGHT;
        if (cycle.get() != sunSetting) {
            cycle.set(sunSetting, server);
        }
        if (!sunSetting && timeOfDay != MIDNIGHT) {
            world.setTimeOfDay(time - timeOfDay + MIDNIGHT);
        }
    }

    /** Called after the config changes: brings the sun back if the new day has not been reached yet. */
    public static void onConfigChanged(MinecraftServer server) {
        EternalNight state = get(server);
        if (state.active && server.getOverworld().getTimeOfDay() < startTime()) {
            state.active = false;
            state.darkTicks = 0;
            state.phaseTwoTicks = 0;
            state.phaseThreeTicks = 0;
            state.stalkerJoined = false;
            state.markDirty();
            server.getOverworld().getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(true, server);
        }
    }
}
