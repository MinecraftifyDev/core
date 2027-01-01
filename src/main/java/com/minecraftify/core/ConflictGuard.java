package com.minecraftify.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * event-driven conflict detector
 * runs once on client init and after every profile/mod toggle
 */
public final class ConflictGuard {
    public record Conflict(String modA, String modB, String reason) {
        public String toDisplayString() {
            return modA + " + " + modB + ": " + reason;
        }
    }

    private static final List<Conflict> RULES = List.of(
            new Conflict("noisium", "zfastnoise", "Noisium is discontinued on 26.3, it conflicts with Fast Noise."),
            new Conflict("iris", "meshelium", "Both change Sodium's rendering pipeline, they crash or break visuals together.")
    );

    private static volatile List<Conflict> activeConflicts = Collections.emptyList();

    private ConflictGuard() {
    }

    public static List<Conflict> checkConflicts() {
        List<Conflict> found = new ArrayList<>();
        for (Conflict rule : RULES) {
            if (ModToggler.isEnabled(rule.modA()) && ModToggler.isEnabled(rule.modB())) {
                found.add(rule);
            }
        }
        activeConflicts = Collections.unmodifiableList(found);
        return activeConflicts;
    }

    public static boolean hasConflicts() {
        return !activeConflicts.isEmpty();
    }

    public static List<Conflict> getConflicts() {
        return activeConflicts;
    }

    public static boolean isNoisiumActive() {
        return ModToggler.isEnabled("noisium");
    }

    public static String getActiveConflictForMod(String modKey) {
        for (Conflict c : activeConflicts) {
            if (c.modA().equalsIgnoreCase(modKey) || c.modB().equalsIgnoreCase(modKey)) {
                return "Active conflict: " + c.toDisplayString();
            }
        }
        return null;
    }

    public static String getRuleNoteForMod(String modKey) {
        for (Conflict rule : RULES) {
            if (rule.modA().equalsIgnoreCase(modKey)) {
                return "Conflicts with " + rule.modB() + ". " + rule.reason();
            }
            if (rule.modB().equalsIgnoreCase(modKey)) {
                return "Conflicts with " + rule.modA() + ". " + rule.reason();
            }
        }
        return null;
    }

    /**
     * automatically disables Meshelium when switching to the Shaders profile
     */
    public static String autoFixForShaders() {
        if (ModToggler.isEnabled("meshelium")) {
            ModToggler.ToggleResult res = ModToggler.setEnabled("meshelium", false);
            checkConflicts();
            if (res.success()) {
                return "turned off Meshelium for shaders.";
            }
            return "could not turn off Meshelium: " + res.message();
        }
        checkConflicts();
        return "Meshelium is already off.";
    }
}
