package com.lostsun.client;

import com.lostsun.LostSunMod;
import com.lostsun.LostSunContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class LostSunClient implements ClientModInitializer {
    public static boolean starsHidden;
    public static boolean eternalNight;
    public static boolean chased;
    public static boolean phaseThree;
    public static boolean watched;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(LostSunMod.OPEN_CONFIG, (client, handler, buf, sender) -> {
            int[] values = new int[8];
            for (int i = 0; i < values.length; i++) values[i] = buf.readInt();
            client.execute(() -> client.setScreen(new ConfigScreen(values)));
        });
        ClientPlayNetworking.registerGlobalReceiver(LostSunMod.STARS, (client, handler, buf, sender) -> {
            boolean hidden = buf.readBoolean();
            boolean night = buf.readBoolean();
            boolean chase = buf.readBoolean();
            boolean moonGone = buf.readBoolean();
            boolean stalked = buf.readBoolean();
            client.execute(() -> {
                starsHidden = hidden;
                eternalNight = night;
                chased = chase;
                phaseThree = moonGone;
                watched = stalked;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            starsHidden = false;
            eternalNight = false;
            chased = false;
            phaseThree = false;
            watched = false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(LostSunMusic::tick);
        EntityRendererRegistry.register(LostSunContent.STROBE,
                context -> new StrobeEntityRenderer(context, "strobe_star"));
        EntityRendererRegistry.register(LostSunContent.RED_STROBE,
                context -> new StrobeEntityRenderer(context, "red_star"));
        EntityRendererRegistry.register(LostSunContent.DEMON,
                context -> new StrobeEntityRenderer(context, "demon"));
        EntityRendererRegistry.register(LostSunContent.STALKER, StalkerEntityRenderer::new);
        HudRenderCallback.EVENT.register(FlashlightHud::render);
    }
}
