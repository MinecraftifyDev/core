package com.minecraftify.core;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.io.IOException;
import java.nio.file.Files;

import java.nio.file.Path;

public final class MinecraftifyCoreClient implements ClientModInitializer {
    public static final String MOD_ID = "minecraftify-core";
    public static final String VERSION = "1.0.0";
    public static final String PACK_LABEL = "Minecraftify 26.3";
    public static final Logger LOGGER = LoggerFactory.getLogger("Minecraftify");

    private static Path gameDir;
    private static Path modsDir;
    private static Path configDir;
    private static Path logsDir;

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        gameDir = loader.getGameDir();
        modsDir = gameDir.resolve("mods");
        configDir = loader.getConfigDir();
        logsDir = gameDir.resolve("logs");

        ModSettingsManager.load();
        SystemStats.refreshModCounts();
        ConflictGuard.checkConflicts();

        if (ConflictGuard.hasConflicts()) {
            LOGGER.warn("{} initialized with {} mod conflict(s) detected.", PACK_LABEL, ConflictGuard.getConflicts().size());
        } else {
            LOGGER.info("{} Core v{} initialized cleanly.", PACK_LABEL, VERSION);
        }
        // First-join welcome message
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            Path marker = getConfigDir().resolve("minecraftify_welcomed.flag");
            if (Files.exists(marker)) {
                return;
            }

            try {
                Files.createDirectories(marker.getParent());
                Files.writeString(marker, "welcomed");
            } catch (IOException ignored) {
            }

            String mcVersion = SharedConstants.getCurrentVersion().name();

            client.execute(() -> {
                if (client.player == null) return;

                client.player.sendSystemMessage(
                        Component.literal("Thank you for using ")
                                .withStyle(ChatFormatting.GRAY)
                                .append(Component.literal("Minecraftify").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                                .append(Component.literal(" (MC " + mcVersion + ")!").withStyle(ChatFormatting.GRAY))
                );

                client.player.sendSystemMessage(
                        Component.literal("Note: ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)
                                .append(Component.literal(
                                        "On first join, performance may dip briefly and chunks may load a bit slower while mods benchmark and tune settings for your PC."
                                ).withStyle(ChatFormatting.GRAY))
                );
            });
        });
    }

    public static Path getGameDir() {
        if (gameDir == null) {
            gameDir = FabricLoader.getInstance().getGameDir();
        }
        return gameDir;
    }

    public static Path getModsDir() {
        if (modsDir == null) {
            modsDir = getGameDir().resolve("mods");
        }
        return modsDir;
    }

    public static Path getConfigDir() {
        if (configDir == null) {
            configDir = FabricLoader.getInstance().getConfigDir();
        }
        return configDir;
    }

    public static Path getLogsDir() {
        if (logsDir == null) {
            logsDir = getGameDir().resolve("logs");
        }
        return logsDir;
    }
}
