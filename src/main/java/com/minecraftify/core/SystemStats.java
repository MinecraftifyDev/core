package com.minecraftify.core;

import com.sun.management.OperatingSystemMXBean;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.opengl.GL11;

import java.lang.management.ManagementFactory;
import java.util.Locale;

/**
 * Lightweight cached system telemetry.
 * Dynamic metrics (RAM, CPU) refresh at most once per second.
 * Static metrics (GPU, OpenGL, Java, Fabric) are cached once.
 */
public final class SystemStats {
    private static final long CACHE_INTERVAL_MS = 1000L;
    private static final long BYTES_PER_MB = 1024L * 1024L;

    private static final OperatingSystemMXBean OS_BEAN;
    private static final int CPU_THREADS = Runtime.getRuntime().availableProcessors();
    private static final String JAVA_VERSION = System.getProperty("java.version", "unknown");
    private static final String JAVA_VENDOR = System.getProperty("java.vendor", "unknown");
    private static final String JVM_NAME = System.getProperty("java.vm.name", "unknown");
    private static final String FABRIC_VERSION;
    private static volatile long lastUpdateMs = 0L;
    private static long ramUsedMb = 0L;
    private static long ramAllocatedMb = 0L;
    private static long ramMaxMb = 0L;
    private static int cpuLoadPercent = -1;
    private static String cachedTitleReadout = "";

    private static boolean gpuQueried = false;
    private static String gpuRenderer = "Unknown";
    private static String openGlVersion = "Unknown";

    private static int enabledModsCount = 0;
    private static int disabledModsCount = 0;

    static {
        OperatingSystemMXBean bean = null;
        try {
            java.lang.management.OperatingSystemMXBean raw = ManagementFactory.getOperatingSystemMXBean();
            if (raw instanceof OperatingSystemMXBean sunBean) {
                bean = sunBean;
            }
        } catch (Throwable ignored) {
        }
        OS_BEAN = bean;

        FABRIC_VERSION = FabricLoader.getInstance()
                .getModContainer("fabricloader")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private SystemStats() {
    }

    public static void ensureUpdated() {
        long now = System.currentTimeMillis();
        if (now - lastUpdateMs < CACHE_INTERVAL_MS && !cachedTitleReadout.isEmpty()) {
            return;
        }
        lastUpdateMs = now;

        Runtime rt = Runtime.getRuntime();
        long max = rt.maxMemory();
        long total = rt.totalMemory();
        long free = rt.freeMemory();
        ramMaxMb = max / BYTES_PER_MB;
        ramAllocatedMb = total / BYTES_PER_MB;
        ramUsedMb = Math.max(0L, (total - free) / BYTES_PER_MB);

        cpuLoadPercent = readCpuLoadPercent();

        String cpuText = cpuLoadPercent >= 0 ? cpuLoadPercent + "%" : "N/A";
        cachedTitleReadout = MinecraftifyCoreClient.PACK_LABEL
                + " (stable-" + "1.0.0" + ")"
                + " | RAM: " + ramUsedMb + "/" + ramMaxMb + " MB"
                + " | CPU: " + cpuText + " (" + CPU_THREADS + "T)"
                + " | Java " + JAVA_VERSION;
    }

    private static int readCpuLoadPercent() {
        if (OS_BEAN == null) {
            return -1;
        }
        try {
            double load = OS_BEAN.getCpuLoad();
            if (load < 0.0) {
                load = OS_BEAN.getProcessCpuLoad();
            }
            if (load < 0.0 || Double.isNaN(load)) {
                return -1;
            }
            return (int) Math.round(Math.min(100.0, Math.max(0.0, load * 100.0)));
        } catch (Throwable ignored) {
            return -1;
        }
    }

    public static void ensureGpuCached() {
        if (gpuQueried) {
            return;
        }
        try {
            String renderer = GL11.glGetString(GL11.GL_RENDERER);
            String glVer = GL11.glGetString(GL11.GL_VERSION);
            if (renderer != null && !renderer.isBlank()) {
                gpuRenderer = renderer;
                gpuQueried = true;
            }
            if (glVer != null && !glVer.isBlank()) {
                openGlVersion = glVer;
            }
        } catch (Throwable ignored) {
            // Leave unqueried until GL context is ready on a later screen open.
        }
    }

    public static void refreshModCounts() {
        int[] counts = ModToggler.countModJars();
        enabledModsCount = counts[0];
        disabledModsCount = counts[1];
    }

    public static String getTitleReadout() {
        ensureUpdated();
        return cachedTitleReadout;
    }

    public static long getRamUsedMb() {
        ensureUpdated();
        return ramUsedMb;
    }

    public static long getRamAllocatedMb() {
        ensureUpdated();
        return ramAllocatedMb;
    }

    public static long getRamMaxMb() {
        ensureUpdated();
        return ramMaxMb;
    }

    public static int getCpuLoadPercent() {
        ensureUpdated();
        return cpuLoadPercent;
    }

    public static String getCpuLoadFormatted() {
        int load = getCpuLoadPercent();
        return load >= 0 ? String.format(Locale.ROOT, "%d%%", load) : "N/A";
    }

    public static int getCpuThreads() {
        return CPU_THREADS;
    }

    public static String getGpuRenderer() {
        ensureGpuCached();
        return gpuRenderer;
    }

    public static String getOpenGlVersion() {
        ensureGpuCached();
        return openGlVersion;
    }

    public static String getJavaVersion() {
        return JAVA_VERSION;
    }

    public static String getJavaVendor() {
        return JAVA_VENDOR;
    }

    public static String getJvmName() {
        return JVM_NAME;
    }

    public static String getFabricLoaderVersion() {
        return FABRIC_VERSION;
    }

    public static int getEnabledModsCount() {
        return enabledModsCount;
    }

    public static int getDisabledModsCount() {
        return disabledModsCount;
    }

    public static String buildClipboardSummary() {
        ensureUpdated();
        ensureGpuCached();
        return String.join("\n",
                MinecraftifyCoreClient.PACK_LABEL + " (minecraftify-core v" + MinecraftifyCoreClient.VERSION + ")",
                "RAM: " + ramUsedMb + " MB used / " + ramAllocatedMb + " MB allocated / " + ramMaxMb + " MB max",
                "CPU: " + getCpuLoadFormatted() + " (" + CPU_THREADS + " threads)",
                "GPU: " + gpuRenderer,
                "OpenGL: " + openGlVersion,
                "Java: " + JAVA_VERSION + " (" + JAVA_VENDOR + " - " + JVM_NAME + ")",
                "Fabric Loader: " + FABRIC_VERSION,
                "Mods: " + enabledModsCount + " enabled / " + disabledModsCount + " disabled",
                "Active Conflicts: " + ConflictGuard.getConflicts().size()
        );
    }
}
