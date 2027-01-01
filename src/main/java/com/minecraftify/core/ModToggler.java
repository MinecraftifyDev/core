package com.minecraftify.core;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Safely toggles mods in the mods/ directory by renaming .jar <-> .jar.disabled.
 */
public final class ModToggler {
    public enum ModState {
        ENABLED,
        DISABLED,
        MISSING
    }

    public record ModInfo(ModState state, String fileName, long fileSizeBytes) {
        public String formattedSize() {
            if (fileSizeBytes <= 0L) {
                return "0 B";
            }
            if (fileSizeBytes < 1024L) {
                return fileSizeBytes + " B";
            }
            if (fileSizeBytes < 1024L * 1024L) {
                return String.format(Locale.ROOT, "%.1f KB", fileSizeBytes / 1024.0);
            }
            return String.format(Locale.ROOT, "%.2f MB", fileSizeBytes / (1024.0 * 1024.0));
        }
    }

    public record ToggleResult(boolean success, ModState state, String message) {
    }

    private record MatchRule(String[] prefixes, String[] excludes) {
        boolean matches(String lowerFileName) {
            for (String ex : excludes) {
                if (lowerFileName.startsWith(ex)) {
                    return false;
                }
            }
            for (String p : prefixes) {
                if (lowerFileName.startsWith(p)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final Map<String, MatchRule> RULES = new LinkedHashMap<>();
    private static volatile boolean restartRequired = false;
    private static volatile boolean restartPromptDismissed = false;

    static {
        addRule("sodium", new String[]{"sodium-fabric", "sodium-mc", "sodium-"}, new String[]{"sodium-extra", "sodium-shadowy-path-blocks"});
        addRule("sodium-extra", new String[]{"sodium-extra"});
        addRule("reeses-sodium-options", new String[]{"reeses-sodium-options"});
        addRule("immediatelyfast", new String[]{"immediatelyfast"});
        addRule("entityculling", new String[]{"entityculling"});
        addRule("moreculling", new String[]{"moreculling"});
        addRule("betterblockentities", new String[]{"betterblockentities", "bbe-"});
        addRule("ixeris", new String[]{"ixeris"});
        addRule("dynamicfps", new String[]{"dynamic-fps", "dynamicfps"});
        addRule("languagereload", new String[]{"languagereload"});
        addRule("rrls", new String[]{"rrls"});
        addRule("krypton", new String[]{"krypton"});
        addRule("badoptimizations", new String[]{"badoptimizations"});
        addRule("c2me", new String[]{"c2me"});
        addRule("zfastnoise", new String[]{"zfastnoise"});
        addRule("servercore", new String[]{"servercore"});
        addRule("clumps", new String[]{"clumps"});
        addRule("meshelium", new String[]{"meshelium"});
        addRule("iris", new String[]{"iris"});
        addRule("continuity", new String[]{"continuity"});
        addRule("entity_model_features", new String[]{"entity_model_features"});
        addRule("entity_texture_features", new String[]{"entity_texture_features"});
        addRule("lambdynamiclights", new String[]{"lambdynamiclights", "lambdynlights"});
        addRule("animatica", new String[]{"animatica"});
        addRule("bettergrass", new String[]{"bettergrass", "bettergrassify"});
        addRule("skyboxify", new String[]{"skyboxify"});
        addRule("polytone", new String[]{"polytone"});
        addRule("puzzle", new String[]{"puzzle"});
        addRule("optigui", new String[]{"optigui"});
        addRule("sodium-shadowy-path-blocks", new String[]{"sodium-shadowy-path-blocks"});
        addRule("cape-provider", new String[]{"cape-provider"});
        addRule("bettermounthud", new String[]{"bettermounthud"});
        addRule("paginatedadvancements", new String[]{"paginatedadvancements"});
        addRule("reniceshot", new String[]{"reniceshot"});
        addRule("zoomify", new String[]{"zoomify"});
        addRule("cubes-without-borders", new String[]{"cubes-without-borders", "cwb-"});
        addRule("morechathistory", new String[]{"morechathistory"});
        addRule("spark", new String[]{"spark"});
        addRule("chunky", new String[]{"chunky"});
        // Kept for ConflictGuard detection only
        addRule("noisium", new String[]{"noisium"});
    }

    private static void addRule(String key, String[] prefixes) {
        RULES.put(key, new MatchRule(prefixes, new String[0]));
    }

    private static void addRule(String key, String[] prefixes, String[] excludes) {
        RULES.put(key, new MatchRule(prefixes, excludes));
    }

    private ModToggler() {
    }

    public static Set<String> getKnownModKeys() {
        return Collections.unmodifiableSet(RULES.keySet());
    }

    public static boolean isRestartRequired() {
        return restartRequired;
    }

    public static boolean shouldPromptRestart() {
        return restartRequired && !restartPromptDismissed;
    }

    public static void markRestartRequired() {
        restartRequired = true;
        restartPromptDismissed = false;
    }

    public static void dismissRestartPrompt() {
        restartPromptDismissed = true;
    }

    public static ModInfo getModInfo(String modKey) {
        List<Path> matches = findMatchingFiles(modKey);
        if (matches.isEmpty()) {
            return new ModInfo(ModState.MISSING, "Not installed", 0L);
        }

        Path chosen = matches.get(0);
        ModState state = ModState.DISABLED;
        for (Path p : matches) {
            if (isEnabledJar(p)) {
                chosen = p;
                state = ModState.ENABLED;
                break;
            }
        }

        String fileName = chosen.getFileName().toString();
        long size = 0L;
        try {
            size = Files.size(chosen);
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to read size for '{}': {}", fileName, e.getMessage());
        }
        return new ModInfo(state, fileName, size);
    }

    public static ModState getState(String modKey) {
        return getModInfo(modKey).state();
    }

    public static boolean isEnabled(String modKey) {
        return getState(modKey) == ModState.ENABLED;
    }

    public static ToggleResult toggle(String modKey) {
        ModState current = getState(modKey);
        if (current == ModState.MISSING) {
            return new ToggleResult(false, ModState.MISSING, "Not found in mods/: " + modKey);
        }
        return setEnabled(modKey, current == ModState.DISABLED);
    }

    public static ToggleResult setEnabled(String modKey, boolean enable) {
        List<Path> matches = findMatchingFiles(modKey);
        if (matches.isEmpty()) {
            return new ToggleResult(false, ModState.MISSING, "Not found in mods/: " + modKey);
        }

        boolean changed = false;
        try {
            for (Path source : matches) {
                String fileName = source.getFileName().toString();
                if (enable && fileName.toLowerCase(Locale.ROOT).endsWith(".jar.disabled")) {
                    String targetName = fileName.substring(0, fileName.length() - ".disabled".length());
                    Path target = source.resolveSibling(targetName);
                    if (!Files.exists(target)) {
                        Files.move(source, target);
                        changed = true;
                        MinecraftifyCoreClient.LOGGER.info("Enabled mod jar: {} -> {}", fileName, targetName);
                    }
                } else if (!enable && isEnabledJar(source)) {
                    String targetName = fileName + ".disabled";
                    Path target = source.resolveSibling(targetName);
                    if (!Files.exists(target)) {
                        Files.move(source, target);
                        changed = true;
                        MinecraftifyCoreClient.LOGGER.info("Disabled mod jar: {} -> {}", fileName, targetName);
                    }
                }
            }
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.error("Failed to toggle mod '{}': {}", modKey, e.getMessage());
            ModState actual = getState(modKey);
            return new ToggleResult(false, actual, "Could not toggle " + modKey + ": " + e.getMessage());
        }

        if (changed) {
            markRestartRequired();
            SystemStats.refreshModCounts();
            ConflictGuard.checkConflicts();
            ProfileManager.markCustomIfManual();
        }
        ModState finalState = getState(modKey);
        return new ToggleResult(true, finalState, modKey + " is now " + (finalState == ModState.ENABLED ? "ON" : "OFF"));
    }

    public static int[] countModJars() {
        Path modsDir = MinecraftifyCoreClient.getModsDir();
        if (!Files.isDirectory(modsDir)) {
            return new int[]{0, 0};
        }
        int enabled = 0;
        int disabled = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir)) {
            for (Path entry : stream) {
                if (!Files.isRegularFile(entry)) {
                    continue;
                }
                String lower = entry.getFileName().toString().toLowerCase(Locale.ROOT);
                if (lower.endsWith(".jar")) {
                    enabled++;
                } else if (lower.endsWith(".jar.disabled")) {
                    disabled++;
                }
            }
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to count mods in {}: {}", modsDir, e.getMessage());
        }
        return new int[]{enabled, disabled};
    }

    private static List<Path> findMatchingFiles(String modKey) {
        Path modsDir = MinecraftifyCoreClient.getModsDir();
        if (!Files.isDirectory(modsDir)) {
            return Collections.emptyList();
        }
        String keyLower = modKey.toLowerCase(Locale.ROOT);
        MatchRule rule = RULES.getOrDefault(keyLower, new MatchRule(new String[]{keyLower}, new String[0]));
        List<Path> results = new ArrayList<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(modsDir)) {
            for (Path entry : stream) {
                if (!Files.isRegularFile(entry)) {
                    continue;
                }
                String lower = entry.getFileName().toString().toLowerCase(Locale.ROOT);
                if (!lower.endsWith(".jar") && !lower.endsWith(".jar.disabled")) {
                    continue;
                }
                if (rule.matches(lower)) {
                    results.add(entry);
                }
            }
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to scan mods directory for '{}': {}", modKey, e.getMessage());
        }
        return results;
    }

    private static boolean isEnabledJar(Path path) {
        return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar");
    }
}
