package com.lostsun;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LostSunMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("lostsun");
    public static final Identifier OPEN_CONFIG = new Identifier("lostsun", "open_config");
    public static final Identifier SAVE_CONFIG = new Identifier("lostsun", "save_config");

    public static final Identifier STARS = new Identifier("lostsun", "stars");

    @Override
    public void onInitialize() {
        LostSunConfig.load();
        LostSunContent.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            EternalNight.tick(server);
            FlashlightManager.tick(server);
            StrobeManager.tick(server);
            CreatureManager.tick(server);
            if (server.getTicks() % 10 == 0) syncState(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(StrobeManager::clear);
        ServerLifecycleEvents.SERVER_STOPPING.register(StrobeManager::clear);
        ServerLifecycleEvents.SERVER_STARTED.register(CreatureManager::clear);
        ServerLifecycleEvents.SERVER_STOPPING.register(CreatureManager::clear);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            for (String name : new String[]{"lostSun_config", "lS_config"}) {
                dispatcher.register(CommandManager.literal(name)
                        .requires(LostSunMod::canConfigure)
                        .executes(LostSunMod::openMenu));
            }

            for (boolean aggressive : new boolean[]{false, true}) {
                dispatcher.register(CommandManager.literal("lS_strobe")
                        .requires(LostSunMod::canConfigure)
                        .then(CommandManager.literal(aggressive ? "aggressive" : "passive")
                                .executes(context -> {
                                    StrobeManager.spawn(context.getSource().getPlayerOrThrow(), aggressive);
                                    return 1;
                                })));
            }

            dispatcher.register(CommandManager.literal("lS_strobe")
                    .requires(LostSunMod::canConfigure)
                    .then(CommandManager.literal("red").executes(context -> {
                        if (StrobeManager.spawnRed(context.getSource().getPlayerOrThrow())) return 1;
                        context.getSource().sendError(Text.literal(
                                "Stand inside your house (with your spawn point, outside a village)."));
                        return 0;
                    })));
            dispatcher.register(CommandManager.literal("lS_spawn")
                    .requires(LostSunMod::canConfigure)
                    .then(CommandManager.literal("stalker_passive").executes(context -> {
                        CreatureManager.spawnStalker(context.getSource().getPlayerOrThrow(), false);
                        return 1;
                    }))
                    .then(CommandManager.literal("stalker_aggressive").executes(context -> {
                        CreatureManager.spawnStalker(context.getSource().getPlayerOrThrow(), true);
                        return 1;
                    }))
                    .then(CommandManager.literal("demon").executes(context -> {
                        CreatureManager.spawnDemon(context.getSource().getPlayerOrThrow());
                        return 1;
                    })));
        });

        ServerPlayNetworking.registerGlobalReceiver(SAVE_CONFIG, (server, player, handler, buf, sender) -> {
            int[] values = new int[8];
            for (int i = 0; i < values.length; i++) values[i] = buf.readInt();
            server.execute(() -> {
                if (!canConfigure(player.getCommandSource())) return;
                LostSunConfig.get().fromArray(values);
                LostSunConfig.save();
                EternalNight.onConfigChanged(server);
            });
        });

        EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) -> {
            MinecraftServer server = player.getServer();
            if (server == null || player.getWorld().getRegistryKey() != World.OVERWORLD
                    || !EternalNight.get(server).isActive()) {
                return null;
            }
            player.sendMessage(Text.translatable("lostsun.message.no_sleep"), true);
            return PlayerEntity.SleepFailureReason.OTHER_PROBLEM;
        });
    }

    public static boolean isChased(ServerPlayerEntity player) {
        return StrobeManager.isChasing(player) || CreatureManager.isChasing(player);
    }

    private static void syncState(MinecraftServer server) {
        EternalNight night = EternalNight.get(server);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (ServerPlayNetworking.canSend(player, STARS)) {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeBoolean(night.isPhaseTwo());
                buf.writeBoolean(night.isActive());
                buf.writeBoolean(isChased(player));
                buf.writeBoolean(night.isPhaseThree());
                buf.writeBoolean(CreatureManager.isWatched(player));
                ServerPlayNetworking.send(player, STARS, buf);
            }
        }
    }

    /** Operators, or the owner of a singleplayer world even without cheats. */
    private static boolean canConfigure(ServerCommandSource source) {
        if (source.hasPermissionLevel(2)) return true;
        ServerPlayerEntity player = source.getPlayer();
        return player != null && source.getServer().isSingleplayer()
                && source.getServer().isHost(player.getGameProfile());
    }

    private static int openMenu(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        if (!ServerPlayNetworking.canSend(player, OPEN_CONFIG)) {
            context.getSource().sendError(Text.translatable("lostsun.message.no_client"));
            return 0;
        }
        PacketByteBuf buf = PacketByteBufs.create();
        for (int value : LostSunConfig.get().toArray()) buf.writeInt(value);
        ServerPlayNetworking.send(player, OPEN_CONFIG, buf);
        return 1;
    }
}
