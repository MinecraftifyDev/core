package com.minecraftify.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * reads/writes config/minecraftify.json and patches target mod configs safely
 */
public final class ModSettingsManager {
    public static final String SPARK_PROFILER_CMD = "/spark profiler start";
    public static final String SPARK_TPS_CMD = "/spark tps";

    public static final int[] CHUNKY_RADII = {500, 1000, 2000};
    public static final String[] C2ME_THREAD_MODES = {"Auto", "2", "4"};
    public static final String[] OSA_PARTICLE_CAPS = {"Default", "Tight", "Off"};
    public static final String[] DYNAMIC_FPS_MODES = {"1 FPS", "10 FPS", "Off"};
    public static final String[] LAMBDYNLIGHTS_MODES = {"Off", "Fast", "Fancy"};
    public static final String[] ZOOMIFY_PRESETS = {"Smooth", "Instant"};
    public static final String[] BETTERGRASS_MODES = {"Off", "Fast", "Fancy"};
    public static final int[] CHAT_HISTORY_LIMITS = {100, 500, 1000};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Settings {
        public boolean setupComplete = false;
        public String activeProfile = "BALANCED";
        public boolean allowChunkyPreGen = false;
        public int chunkyRadius = 1000;
        public boolean c2meThreadedGen = true;
        public String c2meWorkerThreads = "Auto";
        public String osaParticleCap = "Default";
        public boolean serverCoreAggressive = false;
        public String dynamicFpsBackground = "10 FPS";
        public String lambDynLightsMode = "Fast";
        public boolean cwbBorderlessFullscreen = false;
        public String zoomifyPreset = "Smooth";
        public String betterGrassMode = "Fast";
        public int moreChatHistoryLines = 1000;
    }

    private static Settings current = new Settings();

    private ModSettingsManager() {
    }

    public static Path getConfigFile() {
        return MinecraftifyCoreClient.getConfigDir().resolve("minecraftify.json");
    }

    public static Settings get() {
        return current;
    }

    public static Settings copySettings(Settings src) {
        Settings copy = new Settings();
        copy.activeProfile = src.activeProfile;
        copy.setupComplete = src.setupComplete;
        copy.allowChunkyPreGen = src.allowChunkyPreGen;
        copy.chunkyRadius = src.chunkyRadius;
        copy.c2meThreadedGen = src.c2meThreadedGen;
        copy.c2meWorkerThreads = src.c2meWorkerThreads;
        copy.osaParticleCap = src.osaParticleCap;
        copy.serverCoreAggressive = src.serverCoreAggressive;
        copy.dynamicFpsBackground = src.dynamicFpsBackground;
        copy.lambDynLightsMode = src.lambDynLightsMode;
        copy.cwbBorderlessFullscreen = src.cwbBorderlessFullscreen;
        copy.zoomifyPreset = src.zoomifyPreset;
        copy.betterGrassMode = src.betterGrassMode;
        copy.moreChatHistoryLines = src.moreChatHistoryLines;
        return copy;
    }

    public static void replaceSettings(Settings replacement) {
        current = copySettings(replacement);
        sanitize();
        save();
    }

    public static void load() {
        Path file = getConfigFile();
        if (!Files.exists(file)) {
            current = new Settings();
            current.allowChunkyPreGen = ModToggler.isEnabled("chunky");
            save();
            return;
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            Settings loaded = GSON.fromJson(raw, Settings.class);
            if (loaded != null) {
                current = loaded;
                sanitize();
            } else {
                current = new Settings();
            }
        } catch (Exception e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to read minecraftify.json, using defaults: {}", e.getMessage());
            current = new Settings();
        }
        current.allowChunkyPreGen = ModToggler.isEnabled("chunky");
    }

    private static void sanitize() {
        if (current.activeProfile == null || current.activeProfile.isBlank()) {
            current.activeProfile = "BALANCED";
        }
        if (current.chunkyRadius != 500 && current.chunkyRadius != 1000 && current.chunkyRadius != 2000) {
            current.chunkyRadius = 1000;
        }
        current.c2meWorkerThreads = ensureOneOf(current.c2meWorkerThreads, C2ME_THREAD_MODES, "Auto");
        current.osaParticleCap = ensureOneOf(current.osaParticleCap, OSA_PARTICLE_CAPS, "Default");
        current.dynamicFpsBackground = ensureOneOf(current.dynamicFpsBackground, DYNAMIC_FPS_MODES, "10 FPS");
        current.lambDynLightsMode = ensureOneOf(current.lambDynLightsMode, LAMBDYNLIGHTS_MODES, "Fast");
        current.zoomifyPreset = ensureOneOf(current.zoomifyPreset, ZOOMIFY_PRESETS, "Smooth");
        current.betterGrassMode = ensureOneOf(current.betterGrassMode, BETTERGRASS_MODES, "Fast");
        if (current.moreChatHistoryLines != 100 && current.moreChatHistoryLines != 500 && current.moreChatHistoryLines != 1000) {
            current.moreChatHistoryLines = 1000;
        }
    }

    private static String ensureOneOf(String value, String[] allowed, String fallback) {
        if (value == null) {
            return fallback;
        }
        for (String a : allowed) {
            if (a.equalsIgnoreCase(value)) {
                return a;
            }
        }
        return fallback;
    }

    public static void save() {
        try {
            Path file = getConfigFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(current), StandardCharsets.UTF_8);
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.error("Failed to save minecraftify.json: {}", e.getMessage());
        }
    }

    public static void resetToDefaults() {
        current = new Settings();
        current.allowChunkyPreGen = ModToggler.isEnabled("chunky");
        save();
        patchAllModConfigs();
    }

    public static void patchAllModConfigs() {
        patchC2me();
        patchOsa();
        patchServerCore();
        patchDynamicFps();
        patchLambDynLights();
        patchCwb();
        patchZoomify();
        patchBetterGrass();
    }

    public static String getRenderPipelineStatus() {
        boolean irisOn = ModToggler.isEnabled("iris");
        boolean mesheliumOn = ModToggler.isEnabled("meshelium");
        if (irisOn && mesheliumOn) {
            return "Conflict detected, toggle to fix";
        }
        if (irisOn) {
            return "Advanced rendering (Iris)";
        }
        if (mesheliumOn) {
            return "Basic rendering (Meshelium)";
        }
        return "No render pipeline available (Sodium)";
    }

    public static String switchRenderPipeline() {
        boolean irisOn = ModToggler.isEnabled("iris");
        return setRenderPipeline(!irisOn);
    }

    public static String setRenderPipeline(boolean useIris) {
        if (useIris) {
            ModToggler.setEnabled("meshelium", false);
            ModToggler.setEnabled("iris", true);
        } else {
            ModToggler.setEnabled("iris", false);
            ModToggler.setEnabled("meshelium", true);
        }
        ModToggler.markRestartRequired();
        ConflictGuard.checkConflicts();
        SystemStats.refreshModCounts();
        ProfileManager.markCustomIfManual();
        return "Switched to " + getRenderPipelineStatus();
    }

    public static String setAllowChunkyPreGen(boolean allow) {
        ModToggler.ToggleResult res = ModToggler.setEnabled("chunky", allow);
        current.allowChunkyPreGen = (res.state() == ModToggler.ModState.ENABLED);
        save();
        ProfileManager.markCustomIfManual();
        return res.message();
    }

    public static void cycleChunkyRadius() {
        int next = CHUNKY_RADII[0];
        for (int i = 0; i < CHUNKY_RADII.length; i++) {
            if (CHUNKY_RADII[i] == current.chunkyRadius) {
                next = CHUNKY_RADII[(i + 1) % CHUNKY_RADII.length];
                break;
            }
        }
        current.chunkyRadius = next;
        save();
        ProfileManager.markCustomIfManual();
    }

    public static String getChunkyCommand() {
        return "/chunky radius " + current.chunkyRadius + " && /chunky start";
    }

    public static void toggleC2meThreadedGen() {
        current.c2meThreadedGen = !current.c2meThreadedGen;
        save();
        patchC2me();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void cycleC2meWorkerThreads() {
        current.c2meWorkerThreads = nextInCycle(current.c2meWorkerThreads, C2ME_THREAD_MODES);
        save();
        patchC2me();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchC2me() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("c2me.toml");
        String threadsValue = switch (current.c2meWorkerThreads) {
            case "2" -> "2";
            case "4" -> "4";
            default -> "\"default\"";
        };
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("enabled", String.valueOf(current.c2meThreadedGen));
        keys.put("globalExecutorParallelism", threadsValue);
        patchKeyValueFile(file, " = ", keys, "fixes", "# Minecraftify C2ME settings");
    }

    public static void cycleOsaParticleCap() {
        current.osaParticleCap = nextInCycle(current.osaParticleCap, OSA_PARTICLE_CAPS);
        save();
        patchOsa();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchOsa() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("optimizersodiumaddon.json");
        JsonObject root = readJsonObject(file);
        JsonObject client = getOrCreateObject(root, "client");
        JsonObject particles = getOrCreateObject(client, "particles");
        switch (current.osaParticleCap) {
            case "Tight" -> {
                particles.addProperty("maxTotal", 250);
                particles.addProperty("maxPerTick", 40);
            }
            case "Off" -> {
                particles.addProperty("maxTotal", 0);
                particles.addProperty("maxPerTick", 0);
            }
            default -> {
                particles.addProperty("maxTotal", 1500);
                particles.addProperty("maxPerTick", 250);
            }
        }
        writeJsonObject(file, root);
    }

    public static void toggleServerCoreAggressive() {
        current.serverCoreAggressive = !current.serverCoreAggressive;
        save();
        patchServerCore();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchServerCore() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("servercore").resolve("config.yml");
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = Files.exists(file)
                    ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8))
                    : new ArrayList<>();
            if (lines.isEmpty()) {
                lines.add("# Minecraftify ServerCore activation range config");
                lines.add("activation_range:");
                lines.add("  enabled: " + current.serverCoreAggressive);
                lines.add("  tick-new-entities: " + (!current.serverCoreAggressive));
                lines.add("  use-vertical-range: " + current.serverCoreAggressive);
                Files.write(file, lines, StandardCharsets.UTF_8);
                return;
            }
            boolean inSection = false;
            boolean updatedEnabled = false;
            boolean updatedTickNew = false;
            boolean updatedVertical = false;
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                String trimmed = line.trim();
                if (!line.startsWith(" ") && !line.startsWith("\t") && trimmed.endsWith(":")) {
                    inSection = trimmed.equals("activation_range:");
                    continue;
                }
                if (inSection) {
                    if (trimmed.startsWith("enabled:")) {
                        lines.set(i, leadingIndent(line) + "enabled: " + current.serverCoreAggressive);
                        updatedEnabled = true;
                    } else if (trimmed.startsWith("tick-new-entities:")) {
                        lines.set(i, leadingIndent(line) + "tick-new-entities: " + (!current.serverCoreAggressive));
                        updatedTickNew = true;
                    } else if (trimmed.startsWith("use-vertical-range:")) {
                        lines.set(i, leadingIndent(line) + "use-vertical-range: " + current.serverCoreAggressive);
                        updatedVertical = true;
                    }
                }
            }
            if (!updatedEnabled && !updatedTickNew && !updatedVertical) {
                lines.add("activation_range:");
                lines.add("  enabled: " + current.serverCoreAggressive);
                lines.add("  tick-new-entities: " + (!current.serverCoreAggressive));
                lines.add("  use-vertical-range: " + current.serverCoreAggressive);
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to patch ServerCore config: {}", e.getMessage());
        }
    }

    public static void cycleDynamicFps() {
        current.dynamicFpsBackground = nextInCycle(current.dynamicFpsBackground, DYNAMIC_FPS_MODES);
        save();
        patchDynamicFps();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchDynamicFps() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("dynamic_fps.json");
        JsonObject root = readJsonObject(file);
        JsonObject states = getOrCreateObject(root, "states");
        JsonObject unfocused = getOrCreateObject(states, "unfocused");
        int fps = switch (current.dynamicFpsBackground) {
            case "1 FPS" -> 1;
            case "10 FPS" -> 10;
            default -> -1;
        };
        unfocused.addProperty("frame_rate_target", fps);
        writeJsonObject(file, root);
    }

    public static void cycleLambDynLights() {
        current.lambDynLightsMode = nextInCycle(current.lambDynLightsMode, LAMBDYNLIGHTS_MODES);
        save();
        patchLambDynLights();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchLambDynLights() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("lambdynlights.toml");
        String modeValue = switch (current.lambDynLightsMode.toLowerCase(Locale.ROOT)) {
            case "off" -> "\"off\"";
            case "fancy" -> "\"fancy\"";
            default -> "\"fast\"";
        };
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("mode", modeValue);
        patchKeyValueFile(file, " = ", keys, null, "# Minecraftify LambDynamicLights settings");
    }

    public static void toggleCwbBorderless() {
        current.cwbBorderlessFullscreen = !current.cwbBorderlessFullscreen;
        save();
        patchCwb();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchCwb() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("cwb.json");
        JsonObject root = readJsonObject(file);
        String mode = current.cwbBorderlessFullscreen ? "BORDERLESS" : "EXCLUSIVE";
        root.addProperty("preferredFullscreenMode", mode);
        root.addProperty("fullscreenMode", mode);
        writeJsonObject(file, root);
    }

    public static void cycleZoomifyPreset() {
        current.zoomifyPreset = nextInCycle(current.zoomifyPreset, ZOOMIFY_PRESETS);
        save();
        patchZoomify();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchZoomify() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("zoomify.json");
        JsonObject root = readJsonObject(file);
        if ("Instant".equalsIgnoreCase(current.zoomifyPreset)) {
            root.addProperty("zoomInTime", 0.0);
            root.addProperty("zoomOutTime", 0.0);
            root.addProperty("zoomInTransition", "instant");
            root.addProperty("zoomOutTransition", "instant");
        } else {
            root.addProperty("zoomInTime", 1.0);
            root.addProperty("zoomOutTime", 0.5);
            root.addProperty("zoomInTransition", "ease_out_exp");
            root.addProperty("zoomOutTransition", "ease_out_sine");
        }
        writeJsonObject(file, root);
    }

    public static void cycleBetterGrassMode() {
        current.betterGrassMode = nextInCycle(current.betterGrassMode, BETTERGRASS_MODES);
        save();
        patchBetterGrass();
        ModToggler.markRestartRequired();
        ProfileManager.markCustomIfManual();
    }

    public static void patchBetterGrass() {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("bettergrass.json");
        JsonObject root = readJsonObject(file);
        String mode = switch (current.betterGrassMode.toLowerCase(Locale.ROOT)) {
            case "off" -> "OFF";
            case "fancy" -> "FANCY";
            default -> "FAST";
        };
        root.addProperty("betterGrassMode", mode);
        writeJsonObject(file, root);
    }

    public static void cycleMoreChatHistory() {
        int next = CHAT_HISTORY_LIMITS[0];
        for (int i = 0; i < CHAT_HISTORY_LIMITS.length; i++) {
            if (CHAT_HISTORY_LIMITS[i] == current.moreChatHistoryLines) {
                next = CHAT_HISTORY_LIMITS[(i + 1) % CHAT_HISTORY_LIMITS.length];
                break;
            }
        }
        current.moreChatHistoryLines = next;
        save();
        ProfileManager.markCustomIfManual();
    }

    public static String toggleModSetting(String modKey) {
        ModToggler.ToggleResult res = ModToggler.toggle(modKey);
        ProfileManager.markCustomIfManual();
        return res.message();
    }

    public static void patchSodiumOit(boolean enabled) {
        Path file = MinecraftifyCoreClient.getConfigDir().resolve("sodium-options.json");
        JsonObject root = readJsonObject(file);
        JsonObject quality = getOrCreateObject(root, "quality");
        quality.addProperty("enable_oit", enabled);
        writeJsonObject(file, root);
    }

    public static void patchOptionsTxt(Map<String, String> updates) {
        Path file = MinecraftifyCoreClient.getGameDir().resolve("options.txt");
        try {
            List<String> lines = Files.exists(file)
                    ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8))
                    : new ArrayList<>();
            Map<String, String> remaining = new LinkedHashMap<>(updates);
            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                int colon = line.indexOf(':');
                if (colon > 0) {
                    String key = line.substring(0, colon);
                    if (remaining.containsKey(key)) {
                        lines.set(i, key + ":" + remaining.remove(key));
                    }
                }
            }
            for (Map.Entry<String, String> entry : remaining.entrySet()) {
                lines.add(entry.getKey() + ":" + entry.getValue());
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to patch options.txt: {}", e.getMessage());
        }
    }

    private static String nextInCycle(String value, String[] options) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(value)) {
                return options[(i + 1) % options.length];
            }
        }
        return options[0];
    }

    private static JsonObject readJsonObject(Path file) {
        if (!Files.exists(file)) {
            return new JsonObject();
        }
        try {
            JsonElement el = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), JsonElement.class);
            if (el != null && el.isJsonObject()) {
                return el.getAsJsonObject();
            }
        } catch (Exception e) {
            MinecraftifyCoreClient.LOGGER.warn("Could not parse {}: {}", file.getFileName(), e.getMessage());
        }
        return new JsonObject();
    }

    private static void writeJsonObject(Path file, JsonObject obj) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.writeString(file, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to write {}: {}", file.getFileName(), e.getMessage());
        }
    }

    private static JsonObject getOrCreateObject(JsonObject parent, String key) {
        JsonElement el = parent.get(key);
        if (el != null && el.isJsonObject()) {
            return el.getAsJsonObject();
        }
        JsonObject created = new JsonObject();
        parent.add(key, created);
        return created;
    }

    private static void patchKeyValueFile(Path file, String sep, Map<String, String> keys, String sectionHeader, String defaultHeader) {
        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            List<String> lines = Files.exists(file)
                    ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8))
                    : new ArrayList<>();
            Map<String, String> remaining = new LinkedHashMap<>(keys);
            for (int i = 0; i < lines.size(); i++) {
                String trimmed = lines.get(i).trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("[")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq > 0) {
                    String k = trimmed.substring(0, eq).trim();
                    if (remaining.containsKey(k)) {
                        lines.set(i, leadingIndent(lines.get(i)) + k + sep + remaining.remove(k));
                    }
                }
            }
            if (!remaining.isEmpty()) {
                if (lines.isEmpty() && defaultHeader != null) {
                    lines.add(defaultHeader);
                }
                if (sectionHeader != null) {
                    boolean hasSection = lines.stream().anyMatch(l -> l.trim().equals("[" + sectionHeader + "]"));
                    if (!hasSection) {
                        lines.add("[" + sectionHeader + "]");
                    }
                }
                for (Map.Entry<String, String> entry : remaining.entrySet()) {
                    lines.add(entry.getKey() + sep + entry.getValue());
                }
            }
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.warn("Failed to patch {}: {}", file.getFileName(), e.getMessage());
        }
    }

    private static String leadingIndent(String line) {
        int idx = 0;
        while (idx < line.length() && (line.charAt(idx) == ' ' || line.charAt(idx) == '\t')) {
            idx++;
        }
        return line.substring(0, idx);
    }
}
