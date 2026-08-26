package com.kindred.wbw;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class WbwMod implements ModInitializer {

    public static final String MOD_ID = "wbw";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static WbwConfig config;
    private static Path configPath;
    private static WbwPlayerPrefs prefs;
    private static Path prefsPath;

    @Override
    public void onInitialize() {
        Path baseConfigDir = FabricLoader.getInstance().getConfigDir();
        configPath = baseConfigDir.resolve(MOD_ID).resolve("config.json");
        prefsPath = configPath.resolveSibling("players.json");
        migrateLegacyConfig(baseConfigDir.resolve("wbw.json"), configPath);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            config = WbwConfig.load(configPath);
            prefs = WbwPlayerPrefs.load(prefsPath);
            config.dimensions.forEach((dimension, bounds) -> LOGGER.info(
                    "World Border Warning loaded: {} boundary [{}, {}] to [{}, {}]",
                    dimension, bounds.minX, bounds.minZ, bounds.maxX, bounds.maxZ));
        });
        // save on shutdown
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            saveConfig();
            savePrefs();
        });

        // anti leak memory
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> PlayerBoundaryState.clear(handler.getPlayer().getUUID())
        );

        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);

        WbwCommands.register(this);
    }

    // move a pre-existing config/wbw.json into config/wbw/config.json
    private static void migrateLegacyConfig(Path legacy, Path target) {
        if (!Files.exists(legacy) || Files.exists(target)) return;
        try {
            Files.createDirectories(target.getParent());
            Files.move(legacy, target);
            LOGGER.info("Moved config from {} to {}", legacy, target);
        } catch (IOException e) {
            LOGGER.warn("Failed to move config from {} to {}, using default values", legacy, target, e);
        }
    }

    public WbwConfig getConfig() {
        return config;
    }

    public void saveConfig() {
        if (config != null && configPath != null) {
            config.save(configPath);
        }
    }

    public WbwPlayerPrefs getPrefs() {
        return prefs;
    }

    public void savePrefs() {
        if (prefs != null && prefsPath != null) {
            prefs.save(prefsPath);
        }
    }

    // read player pos
    private void onServerTick(MinecraftServer server) {
        if (config == null) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ResourceKey<Level> dimension = player.level().dimension();
            WbwConfig.Bounds bounds = config.boundsFor(dimension);
            // dimensions without a configured boundary are never warned about
            if (bounds == null) continue;
            if (prefs != null && !prefs.isEnabled(player.getUUID())) continue;

            boolean inside = bounds.isInside(player.getX(), player.getZ());
            boolean wasWarned = PlayerBoundaryState.isWarned(player.getUUID(), dimension);
            // crossing
            if (!inside && !wasWarned) {
                player.sendSystemMessage(
                        Component.literal("WARNING: You have crossed the non-reset boundary")
                                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
            // back inside
                );
                PlayerBoundaryState.setWarned(player.getUUID(), dimension, true);
            } else if (inside && wasWarned) {
                player.sendSystemMessage(
                        Component.literal("You are back within the non-reset boundary")
                                .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                );
                PlayerBoundaryState.setWarned(player.getUUID(), dimension, false);
            }
        }
    }
}
