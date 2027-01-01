package com.minecraftify.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Backs up and restores options.txt and config/sodium-options.json
 * to config/minecraftify/backups/.
 */
public final class BackupManager {
    public record Result(boolean success, String message) {
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private static final String OPTIONS_FILE = "options.txt";
    private static final String SODIUM_FILE = "sodium-options.json";
    private static final String META_FILE = "backup-meta.json";

    private BackupManager() {
    }

    public static Path getBackupDir() {
        return MinecraftifyCoreClient.getConfigDir().resolve("minecraftify").resolve("backups");
    }

    private static Path getOptionsPath() {
        return MinecraftifyCoreClient.getGameDir().resolve(OPTIONS_FILE);
    }

    private static Path getSodiumPath() {
        return MinecraftifyCoreClient.getConfigDir().resolve(SODIUM_FILE);
    }

    public static boolean hasBackup() {
        Path dir = getBackupDir();
        return Files.exists(dir.resolve(OPTIONS_FILE)) || Files.exists(dir.resolve(SODIUM_FILE));
    }

    public static Result backup() {
        try {
            Path dir = getBackupDir();
            Files.createDirectories(dir);

            int copied = 0;
            Path options = getOptionsPath();
            if (Files.exists(options)) {
                Files.copy(options, dir.resolve(OPTIONS_FILE), StandardCopyOption.REPLACE_EXISTING);
                copied++;
            }

            Path sodium = getSodiumPath();
            if (Files.exists(sodium)) {
                Files.copy(sodium, dir.resolve(SODIUM_FILE), StandardCopyOption.REPLACE_EXISTING);
                copied++;
            }

            JsonObject meta = new JsonObject();
            meta.addProperty("timestampMillis", System.currentTimeMillis());
            meta.addProperty("filesBackedUp", copied);
            Files.writeString(dir.resolve(META_FILE), GSON.toJson(meta), StandardCharsets.UTF_8);

            return new Result(true, "Backed up " + copied + " file(s) at " + getLastBackupTimestamp());
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.error("Backup failed: {}", e.getMessage());
            return new Result(false, "Backup failed: " + e.getMessage());
        }
    }

    public static Result restore() {
        Path dir = getBackupDir();
        if (!hasBackup()) {
            return new Result(false, "No backup found yet.");
        }
        try {
            int restored = 0;
            Path optionsBackup = dir.resolve(OPTIONS_FILE);
            if (Files.exists(optionsBackup)) {
                Files.copy(optionsBackup, getOptionsPath(), StandardCopyOption.REPLACE_EXISTING);
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.options != null) {
                    mc.options.load();
                }
                restored++;
            }

            Path sodiumBackup = dir.resolve(SODIUM_FILE);
            if (Files.exists(sodiumBackup)) {
                Files.createDirectories(getSodiumPath().getParent());
                Files.copy(sodiumBackup, getSodiumPath(), StandardCopyOption.REPLACE_EXISTING);
                restored++;
            }

            return new Result(true, "Restored " + restored + " file(s) from backup.");
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.error("Restore failed: {}", e.getMessage());
            return new Result(false, "Restore failed: " + e.getMessage());
        }
    }

    public static Result resetPackDefaults() {
        Result backupRes = backup();
        if (!backupRes.success()) {
            MinecraftifyCoreClient.LOGGER.warn("Proceeding with reset despite backup warning: {}", backupRes.message());
        }

        try {
            Map<String, String> defaults = new LinkedHashMap<>();
            defaults.put("renderDistance", "12");
            defaults.put("simulationDistance", "8");
            defaults.put("biomeBlendRadius", "2");
            defaults.put("particles", "1");
            defaults.put("renderClouds", "\"fast\"");
            defaults.put("entityShadows", "true");
            defaults.put("enableVsync", "true");
            defaults.put("maxFps", "120");
            ModSettingsManager.patchOptionsTxt(defaults);

            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null) {
                mc.options.load();
            }

            ModSettingsManager.resetToDefaults();
            return new Result(true, "Pack defaults restored (previous config backed up).");
        } catch (Exception e) {
            MinecraftifyCoreClient.LOGGER.error("Reset pack defaults failed: {}", e.getMessage());
            return new Result(false, "Reset failed: " + e.getMessage());
        }
    }

    public static String getLastBackupTimestamp() {
        Path dir = getBackupDir();
        Path metaFile = dir.resolve(META_FILE);
        if (Files.exists(metaFile)) {
            try {
                JsonObject obj = GSON.fromJson(Files.readString(metaFile, StandardCharsets.UTF_8), JsonObject.class);
                if (obj != null && obj.has("timestampMillis")) {
                    long ms = obj.get("timestampMillis").getAsLong();
                    return TIME_FMT.format(Instant.ofEpochMilli(ms));
                }
            } catch (Exception ignored) {
            }
        }
        Path opt = dir.resolve(OPTIONS_FILE);
        if (Files.exists(opt)) {
            try {
                return TIME_FMT.format(Files.getLastModifiedTime(opt).toInstant());
            } catch (IOException ignored) {
            }
        }
        return "Never";
    }

    public static long getTotalBackupBytes() {
        Path dir = getBackupDir();
        long total = 0L;
        for (String name : new String[]{OPTIONS_FILE, SODIUM_FILE}) {
            Path p = dir.resolve(name);
            if (Files.exists(p)) {
                try {
                    total += Files.size(p);
                } catch (IOException ignored) {
                }
            }
        }
        return total;
    }

    public static String getFormattedBackupSize() {
        long bytes = getTotalBackupBytes();
        if (bytes <= 0L) {
            return "0 B";
        }
        if (bytes < 1024L) {
            return bytes + " B";
        }
        return String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0);
    }

    public static String getOptionsBackupSize() {
        return formatFileSize(getBackupDir().resolve(OPTIONS_FILE));
    }

    public static String getSodiumBackupSize() {
        return formatFileSize(getBackupDir().resolve(SODIUM_FILE));
    }

    private static String formatFileSize(Path path) {
        if (!Files.exists(path)) {
            return "not backed up";
        }
        try {
            long bytes = Files.size(path);
            if (bytes < 1024L) {
                return bytes + " B";
            }
            return String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0);
        } catch (IOException e) {
            return "error";
        }
    }
}
