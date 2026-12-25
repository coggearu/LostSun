package com.lostsun.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Menu theme, quiet night theme and the chase drone, with smooth fades. */
public class LostSunMusic {
    private static final float MENU_VOLUME = 1.0F;
    private static final float NIGHT_VOLUME = 0.25F;
    private static final float DRONE_VOLUME = 1.0F;

    private static final Track THEME = new Track("theme", SoundCategory.MUSIC);
    private static final Track DRONE = new Track("drone", SoundCategory.HOSTILE);

    /** True while the mod controls the music, so vanilla music stays silent. */
    public static boolean active;

    public static void tick(MinecraftClient client) {
        if (client.getOverlay() != null && client.world == null) return; // still loading

        boolean menu = client.world == null;
        boolean night = !menu && LostSunClient.eternalNight && client.world.getRegistryKey() == World.OVERWORLD;
        boolean chased = !menu && LostSunClient.chased && client.player != null && client.player.isAlive();

        boolean watched = !menu && LostSunClient.watched;
        boolean wasActive = active;
        active = menu || night || chased || watched;
        if (active && !wasActive) client.getMusicTracker().stop();

        THEME.update(client, chased || watched ? 0.0F : menu ? MENU_VOLUME : night ? NIGHT_VOLUME : 0.0F);
        DRONE.update(client, chased ? DRONE_VOLUME : 0.0F);
    }

    private static class Track {
        private final SoundEvent event;
        private final SoundCategory category;
        private Loop loop;
        private int cooldown;

        Track(String name, SoundCategory category) {
            this.event = SoundEvent.of(new Identifier("lostsun", name));
            this.category = category;
        }

        void update(MinecraftClient client, float target) {
            if (cooldown > 0) cooldown--;
            if (loop != null && loop.isDone()) loop = null;
            if (loop != null) {
                loop.target = target;
                // Restart if the game stopped all sounds (world change, resource reload).
                if (cooldown == 0 && !client.getSoundManager().isPlaying(loop)) loop = null;
            }
            if (loop == null && target > 0 && cooldown == 0) {
                loop = new Loop(event, category, target);
                client.getSoundManager().play(loop);
                cooldown = 40;
            }
        }
    }

    private static class Loop extends MovingSoundInstance {
        float target;

        Loop(SoundEvent event, SoundCategory category, float target) {
            super(event, category, Random.create());
            this.target = target;
            this.volume = 0.01F;
            this.repeat = true;
            this.repeatDelay = 0;
            this.relative = true;
            this.attenuationType = SoundInstance.AttenuationType.NONE;
        }

        @Override
        public boolean shouldAlwaysPlay() {
            return true;
        }

        @Override
        public void tick() {
            // A full fade takes about two seconds.
            float step = 0.025F;
            volume = volume < target ? Math.min(target, volume + step) : Math.max(target, volume - step);
            if (volume <= 0 && target <= 0) setDone();
        }
    }
}
