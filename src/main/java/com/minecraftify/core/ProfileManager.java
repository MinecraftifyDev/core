package com.minecraftify.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 1-click optimization presets, including saveable CUSTOM preset.
 * Always calls BackupManager.backup() BEFORE patching configs.
 */
public final class ProfileManager {
    public enum Profile {
        BALANCED("Balanced"),
        ULTRA("Ultra"),
        SHADERS("Shaders"),
        CUSTOM("Custom");

        private final String displayName;

        Profile(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    public static final class CustomPresetData {
        public Map<String, Boolean> mods = new LinkedHashMap<>();
        public ModSettingsManager.Settings settings = new ModSettingsManager.Settings();
        public Map<String, String> videoOptions = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile boolean applyingPreset = false;

    private ProfileManager() {
    }

    public static Path getCustomPresetFile() {
        return MinecraftifyCoreClient.getConfigDir().resolve("minecraftify").resolve("custom_preset.json");
    }

    public static boolean hasCustomPreset() {
        return Files.exists(getCustomPresetFile());
    }

    public static Profile getActiveProfile() {
        String name = ModSettingsManager.get().activeProfile;
        for (Profile p : Profile.values()) {
            if (p.name().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return Profile.BALANCED;
    }

    /**
     * Switches the active profile to CUSTOM when the user manually changes a mod or setting.
     * Ignored while a preset itself is being applied.
     */
    public static void markCustomIfManual() {
        if (applyingPreset) {
            return;
        }
        ModSettingsManager.Settings settings = ModSettingsManager.get();
        if (!Profile.CUSTOM.name().equalsIgnoreCase(settings.activeProfile)) {
            settings.activeProfile = Profile.CUSTOM.name();
            ModSettingsManager.save();
        }
    }

    public static String saveCustomPreset() {
        try {
            CustomPresetData data = new CustomPresetData();
            for (String key : ModToggler.getKnownModKeys()) {
                if ("noisium".equals(key)) {
                    continue;
                }
                ModToggler.ModState state = ModToggler.getState(key);
                if (state != ModToggler.ModState.MISSING) {
                    data.mods.put(key, state == ModToggler.ModState.ENABLED);
                }
            }

            ModSettingsManager.Settings s = ModSettingsManager.get();
            s.activeProfile = Profile.CUSTOM.name();
            data.settings = ModSettingsManager.copySettings(s);

            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null) {
                data.videoOptions.put("renderDistance", String.valueOf(mc.options.renderDistance().get()));
                data.videoOptions.put("simulationDistance", String.valueOf(mc.options.simulationDistance().get()));
                data.videoOptions.put("biomeBlendRadius", String.valueOf(mc.options.biomeBlendRadius().get()));
                data.videoOptions.put("entityShadows", String.valueOf(mc.options.entityShadows().get()));
            }

            Path file = getCustomPresetFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(data), StandardCharsets.UTF_8);
            ModSettingsManager.save();
            return "Saved custom preset (" + data.mods.size() + " mods).";
        } catch (IOException | SecurityException e) {
            MinecraftifyCoreClient.LOGGER.error("Failed to save custom preset: {}", e.getMessage());
            return "Could not save preset: " + e.getMessage();
        }
    }

    public static String apply(Profile profile) {
        if (profile == Profile.CUSTOM && !hasCustomPreset()) {
            return "No saved preset yet, click Save Preset first.";
        }

        // Always back up BEFORE patching anything.
        BackupManager.backup();

        applyingPreset = true;
        try {
            ModSettingsManager.Settings settings = ModSettingsManager.get();
            settings.activeProfile = profile.name();

            Map<String, String> optionsUpdates = new LinkedHashMap<>();
            String extraNote = "";

            switch (profile) {
                case BALANCED -> {
                    optionsUpdates.put("renderDistance", "12");
                    optionsUpdates.put("simulationDistance", "8");
                    optionsUpdates.put("biomeBlendRadius", "2"); // 5x5
                    optionsUpdates.put("particles", "1");        // Decreased
                    optionsUpdates.put("renderClouds", "\"fast\"");
                    optionsUpdates.put("entityShadows", "true");

                    settings.lambDynLightsMode = "Fast";
                    ModSettingsManager.patchLambDynLights();
                    ModSettingsManager.patchOptionsTxt(optionsUpdates);
                }
                case ULTRA -> {
                    optionsUpdates.put("renderDistance", "8");
                    optionsUpdates.put("simulationDistance", "6");
                    optionsUpdates.put("biomeBlendRadius", "0"); // 0x0
                    optionsUpdates.put("particles", "2");        // Minimal
                    optionsUpdates.put("renderClouds", "\"false\"");
                    optionsUpdates.put("entityShadows", "false");

                    ModSettingsManager.patchOptionsTxt(optionsUpdates);
                    ModSettingsManager.patchSodiumOit(false);

                    settings.osaParticleCap = "Tight";
                    ModSettingsManager.patchOsa();

                    settings.serverCoreAggressive = true;
                    ModSettingsManager.patchServerCore();

                    String[] toDisable = {
                            "iris",
                            "lambdynamiclights",
                            "entity_model_features",
                            "entity_texture_features",
                            "skyboxify"
                    };
                    for (String mod : toDisable) {
                        ModToggler.setEnabled(mod, false);
                    }
                    ModToggler.markRestartRequired();
                    extraNote = ", restart to finish applying.";
                }
                case SHADERS -> {
                    optionsUpdates.put("renderDistance", "12");
                    optionsUpdates.put("biomeBlendRadius", "2"); // 5x5
                    optionsUpdates.put("particles", "0");        // All
                    optionsUpdates.put("renderClouds", "\"true\"");

                    settings.lambDynLightsMode = "Fast";
                    ModSettingsManager.patchLambDynLights();
                    ModSettingsManager.patchOptionsTxt(optionsUpdates);

                    ModToggler.setEnabled("iris", true);
                    String fixNote = ConflictGuard.autoFixForShaders();
                    extraNote = ", " + fixNote;
                }
                case CUSTOM -> {
                    String raw = Files.readString(getCustomPresetFile(), StandardCharsets.UTF_8);
                    CustomPresetData data = GSON.fromJson(raw, CustomPresetData.class);
                    if (data == null) {
                        return "Custom preset file is empty.";
                    }
                    if (data.settings != null) {
                        data.settings.activeProfile = Profile.CUSTOM.name();
                        ModSettingsManager.replaceSettings(data.settings);
                        ModSettingsManager.patchAllModConfigs();
                    }
                    if (data.videoOptions != null && !data.videoOptions.isEmpty()) {
                        ModSettingsManager.patchOptionsTxt(data.videoOptions);
                    }
                    if (data.mods != null) {
                        for (Map.Entry<String, Boolean> entry : data.mods.entrySet()) {
                            ModToggler.setEnabled(entry.getKey(), Boolean.TRUE.equals(entry.getValue()));
                        }
                    }
                    extraNote = ", loaded your saved setup.";
                }
            }

            ModSettingsManager.save();
            reloadMinecraftOptions();
            ConflictGuard.checkConflicts();
            SystemStats.refreshModCounts();

            return "Applied " + profile.getDisplayName() + extraNote;
        } catch (Exception e) {
            MinecraftifyCoreClient.LOGGER.error("Failed to apply profile {}: {}", profile, e.getMessage());
            return "Could not apply " + profile.getDisplayName() + ": " + e.getMessage();
        } finally {
            applyingPreset = false;
        }
    }

    private static void reloadMinecraftOptions() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.options != null) {
                mc.options.load();
            }
        } catch (Throwable e) {
            MinecraftifyCoreClient.LOGGER.warn("Could not reload live options: {}", e.getMessage());
        }
    }
}
