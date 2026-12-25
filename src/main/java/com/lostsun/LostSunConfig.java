package com.lostsun;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class LostSunConfig {
    public static final int MIN_DAYS = 1;
    public static final int MAX_DAYS = 365;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lostsun.json");
    private static LostSunConfig instance = new LostSunConfig();

    public int daysUntilEternalNight = 3;
    public int daysUntilPhaseTwo = 3;
    /** Percent chance, rolled every 10 seconds for each player. */
    public int strobeSpawnChance = 15;
    /** Percent of strobes that are aggressive. */
    public int strobeAggressiveChance = 40;

    public int daysUntilPhaseThree = 4;
    public int redStrobeChance = 15;
    public int stalkerChance = 10;
    public int demonChance = 5;

    /** Order used by the menu and the network packets. */
    public int[] toArray() {
        return new int[]{daysUntilEternalNight, daysUntilPhaseTwo, strobeSpawnChance, strobeAggressiveChance,
                daysUntilPhaseThree, redStrobeChance, stalkerChance, demonChance};
    }

    public void fromArray(int[] v) {
        daysUntilEternalNight = v[0];
        daysUntilPhaseTwo = v[1];
        strobeSpawnChance = v[2];
        strobeAggressiveChance = v[3];
        daysUntilPhaseThree = v[4];
        redStrobeChance = v[5];
        stalkerChance = v[6];
        demonChance = v[7];
        sanitize();
    }

    public void sanitize() {
        daysUntilPhaseThree = Math.max(0, Math.min(MAX_DAYS, daysUntilPhaseThree));
        redStrobeChance = Math.max(0, Math.min(100, redStrobeChance));
        stalkerChance = Math.max(0, Math.min(100, stalkerChance));
        demonChance = Math.max(0, Math.min(100, demonChance));
        daysUntilEternalNight = clamp(daysUntilEternalNight);
        daysUntilPhaseTwo = Math.max(0, Math.min(MAX_DAYS, daysUntilPhaseTwo));
        strobeSpawnChance = Math.max(0, Math.min(100, strobeSpawnChance));
        strobeAggressiveChance = Math.max(0, Math.min(100, strobeAggressiveChance));
    }

    public static LostSunConfig get() {
        return instance;
    }

    public static int clamp(int days) {
        return Math.max(MIN_DAYS, Math.min(MAX_DAYS, days));
    }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        try {
            LostSunConfig loaded = GSON.fromJson(Files.readString(FILE), LostSunConfig.class);
            if (loaded != null) {
                loaded.sanitize();
                instance = loaded;
            }
        } catch (IOException | RuntimeException e) {
            LostSunMod.LOGGER.error("Could not read config, using defaults", e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(instance));
        } catch (IOException e) {
            LostSunMod.LOGGER.error("Could not save config", e);
        }
    }
}
