package com.minecraftify.core;

import com.mojang.blaze3d.Blaze3D;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 4-tab control panel
 */
public final class MinecraftifyScreen extends Screen {
    private enum Tab {
        PROFILES_MODS("Profiles & mods"),
        MOD_SETTINGS("Mod settings"),
        TECH("System"),
        BACKUPS_LOGS("Backups & logs");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    private record ModEntry(String key, String label, String description) {
    }

    private record ScrolledButton(Button button, int baseY) {
    }

    private record NoteRow(int baseY, FormattedCharSequence text, int color) {
    }

    private static final ModEntry[] TOGGLEABLE_MODS = {
            new ModEntry("sodium", "Sodium", "Core rendering engine replacement for much higher FPS."),
            new ModEntry("sodium-extra", "Sodium Extra", "Adds extra visual toggles and detail settings to Sodium."),
            new ModEntry("reeses-sodium-options", "Reese's Sodium", "Clean vertical layout for Sodium's video settings menu."),
            new ModEntry("immediatelyfast", "ImmediatelyFast", "Batches HUD, text, and mob rendering for smoother frames."),
            new ModEntry("entityculling", "EntityCulling", "Skips rendering mobs and tile entities hidden behind walls."),
            new ModEntry("moreculling", "MoreCulling", "Hides unseen block faces, great for leaves and glass."),
            new ModEntry("betterblockentities", "BetterBlockEntities", "Renders chests, beds, and signs faster using chunk meshes."),
            new ModEntry("ixeris", "Ixeris", "Keeps camera turning smooth during frame spikes."),
            new ModEntry("dynamicfps", "Dynamic FPS", "Lowers FPS and volume when the game window is unfocused."),
            new ModEntry("languagereload", "Language Reload", "Makes switching languages instant without reloading assets."),
            new ModEntry("rrls", "RRLS", "Reloads resource packs without freezing the screen."),
            new ModEntry("krypton", "Krypton", "Optimizes networking packets and compression."),
            new ModEntry("badoptimizations", "BadOptimizations", "Cuts extra sky and lightmap CPU checks."),
            new ModEntry("c2me", "C2ME", "Multi threads chunk generation, lighting, and disk I/O."),
            new ModEntry("zfastnoise", "Fast Noise", "Faster terrain noise and biome math on 26.3, replaces Noisium."),
            new ModEntry("servercore", "ServerCore", "Optimizes integrated server ticks using activation ranges."),
            new ModEntry("clumps", "Clumps", "Merges nearby XP orbs to cut entity lag."),
            new ModEntry("meshelium", "Meshelium", "Alternative Sodium mesh renderer for raw FPS without shaders."),
            new ModEntry("iris", "Iris", "Shader pack loader for Minecraft. Incompatible with Meshelium."),
            new ModEntry("continuity", "Continuity", "Connected textures for glass, sandstone, and bookshelves."),
            new ModEntry("entity_model_features", "EMF", "Adds custom entity model support for resource packs."),
            new ModEntry("entity_texture_features", "ETF", "Adds random and emissive entity textures."),
            new ModEntry("lambdynamiclights", "LambDynLights", "Dynamic lighting for held, dropped, and entity items."),
            new ModEntry("animatica", "Animatica", "Lets resource packs animate more GUI and block textures."),
            new ModEntry("bettergrass", "BetterGrass", "Connects grass and snow sides, keep Fast for better FPS."),
            new ModEntry("skyboxify", "Skyboxify", "Custom skybox rendering support for resource packs."),
            new ModEntry("polytone", "Polytone", "Custom biome colors, colormaps, and skies from packs."),
            new ModEntry("puzzle", "Puzzle", "Extra resource pack options and splash screen tweaks."),
            new ModEntry("optigui", "OptiGUI", "Custom container GUI textures from resource packs."),
            new ModEntry("sodium-shadowy-path-blocks", "Shadowy Paths", "Restores soft vanilla shading on dirt path edges."),
            new ModEntry("cape-provider", "Cape Provider", "Loads custom player capes from supported services."),
            new ModEntry("bettermounthud", "BetterMountHUD", "Shows hunger and XP bars while riding a mount."),
            new ModEntry("paginatedadvancements", "Paged Advancements", "Cleaner advancement screen with tabs and paging."),
            new ModEntry("reniceshot", "ReNiceShot", "Improves screenshot capture quality and handling."),
            new ModEntry("zoomify", "Zoomify", "Smooth or instant scrollable zoom keybind."),
            new ModEntry("cubes-without-borders", "Cubes W/O Borders", "Adds borderless fullscreen for smooth Alt+Tab."),
            new ModEntry("morechathistory", "MoreChatHistory", "How many chat messages stay saved before clearing."),
            new ModEntry("spark", "Spark", "Profiler for checking TPS and FPS lag spikes."),
            new ModEntry("chunky", "Chunky", "Manual chunk pre generator, stays idle until run.")
    };

    private static final String NOTE_PIPELINE = "Iris and Meshelium cannot run together. Use Iris for shaders, or Meshelium for higher FPS without shaders. Restart after switching.";
    private static final String NOTE_CHUNKY = "Stays idle until you run the command yourself, uses no CPU when off.";
    private static final String NOTE_C2ME = "Splits chunk gen, lighting, and disk I/O across CPU cores. Lower the thread cap if you get stutters.";
    private static final String NOTE_OSA = "Caps max particles to avoid frame drops and memory spikes.";
    private static final String NOTE_SERVERCORE = "Slows down distant mob ticking on singleplayer worlds to reduce lag.";
    private static final String NOTE_DYNAMIC_FPS = "Lowers your FPS when the game window is unfocused or minimized.";
    private static final String NOTE_LAMBDYNLIGHTS = "Lighting for held and dropped items. Use Fast or Off for best FPS.";
    private static final String NOTE_CWB = "Lets you Alt+Tab smoothly in fullscreen without resetting your monitor.";
    private static final String NOTE_ZOOMIFY = "Picks how the zoom transitions when you hold the key.";
    private static final String NOTE_SPARK = "Handy profiler for checking TPS or FPS lag spikes.";

    private static final String NOTE_ENTITY_CULLING = "Skips rendering mobs and tile entities hidden behind walls.";
    private static final String NOTE_MORE_CULLING = "Hides unseen block faces, great for leaves and glass.";
    private static final String NOTE_IMMEDIATELY_FAST = "Batches HUD, text, and mob rendering for smoother frames.";
    private static final String NOTE_IXERIS = "Keeps camera turning smooth during frame spikes.";
    private static final String NOTE_RRLS = "Reloads resource packs without freezing the screen.";
    private static final String NOTE_BAD_OPT = "Cuts extra sky and lightmap CPU checks.";
    private static final String NOTE_BETTERGRASS = "Connects grass and snow sides, keep Fast for better FPS.";
    private static final String NOTE_CONTINUITY = "Connected textures for glass, sandstone, and bookshelves.";
    private static final String NOTE_CHAT_HISTORY = "How many chat messages stay saved before clearing.";

    private static final int COLOR_BG = 0xD4121417;
    private static final int COLOR_PANEL = 0xBA1B1F26;
    private static final int COLOR_MODAL = 0xEE161B22;
    private static final int COLOR_BORDER = 0xFF2D333B;
    private static final int COLOR_ACCENT = 0xFF3FB950;
    private static final int COLOR_RED_BG = 0xCC4B1717;
    private static final int COLOR_RED_TEXT = 0xFFFF7B72;
    private static final int COLOR_YELLOW = 0xFFE3B341;
    private static final int COLOR_TEXT = 0xFFE6EDF3;
    private static final int COLOR_MUTED = 0xFF8B949E;
    private static final int COLOR_NOTE = 0xFF9DA7B3;
    private static final int COLOR_GREEN = 0xFF56D364;
    private static final int COLOR_CYAN = 0xFF58A6FF;
    private static final int COLOR_SCROLL_TRACK = 0x552D333B;
    private static final int COLOR_SCROLL_THUMB = 0xAA6E7681;
    private static final Identifier BANNER_TEXTURE = Identifier.fromNamespaceAndPath("minecraftify-core", "minecraftify.png");
    private static final int BANNER_W = 160; 
    private static final int BANNER_H = 32;  
    private static final int KEY_UP = 265;
    private static final int KEY_DOWN = 264;
    private static final int KEY_PAGE_UP = 266;
    private static final int KEY_PAGE_DOWN = 267;

    private final Screen parent;
    private Tab activeTab = Tab.PROFILES_MODS;
    private ModEntry selectedModInfo = null;
    private boolean showRestartPopup = false;

    private String statusMessage = "";
    private int statusColor = COLOR_GREEN;
    private long statusExpiresMs = 0L;

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int contentTop;
    private int cardBottom;

    // active scissor viewport for whichever scrollable tab is open
    private int viewLeft;
    private int viewRight;
    private int viewTop;
    private int viewBottom;

    // separate scroll amounts preserved across button clicks per tab
    private double modsScrollAmount = 0.0;
    private int modsContentHeight = 0;
    private final List<ScrolledButton> modsButtons = new ArrayList<>();

    private double settingsScrollAmount = 0.0;
    private int settingsContentHeight = 0;
    private final List<ScrolledButton> settingsButtons = new ArrayList<>();
    private final List<NoteRow> settingsNotes = new ArrayList<>();

    public MinecraftifyScreen(Screen parent) {
        super(Component.literal("Minecraftify Control Panel"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        this.modsButtons.clear();
        this.settingsButtons.clear();
        this.settingsNotes.clear();

        this.panelWidth = Math.min(this.width - 20, 480);
        this.panelHeight = Math.min(this.height - 16, 326);
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;

        this.contentTop = this.panelTop + 48;
        this.cardBottom = this.panelTop + this.panelHeight - 32;
        this.viewLeft = this.panelLeft + 6;
        this.viewRight = this.panelLeft + this.panelWidth - 20;

        if (this.showRestartPopup) {
            buildRestartPopup();
            return;
        }

        int tabY = this.panelTop + 22;
        int tabCount = Tab.values().length;
        int gap = 4;
        int tabWidth = (this.panelWidth - 16 - gap * (tabCount - 1)) / tabCount;

        for (int i = 0; i < tabCount; i++) {
            Tab tab = Tab.values()[i];
            boolean selected = tab == this.activeTab;
            String rawLabel = selected ? "> " + tab.label : tab.label;
            MutableComponent label = Component.literal(trimToWidth(rawLabel, tabWidth - 8))
                    .withStyle(selected ? ChatFormatting.GREEN : ChatFormatting.WHITE);
            int tx = this.panelLeft + 8 + i * (tabWidth + gap);
            this.addRenderableWidget(Button.builder(label, b -> {
                this.activeTab = tab;
                this.selectedModInfo = null;
                if (tab == Tab.TECH) {
                    SystemStats.ensureGpuCached();
                    SystemStats.refreshModCounts();
                }
                this.init();
            }).pos(tx, tabY).size(tabWidth, 20).build());
        }

        switch (this.activeTab) {
            case PROFILES_MODS -> {
                if (this.selectedModInfo != null) {
                    buildModInfoPopup();
                } else {
                    buildProfilesAndModsTab();
                }
            }
            case MOD_SETTINGS -> buildModSettingsTab();
            case TECH -> buildTechTab();
            case BACKUPS_LOGS -> buildBackupsAndLogsTab();
        }

        int doneWidth = 76;
        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> requestClose())
                .pos(this.panelLeft + this.panelWidth - doneWidth - 8, this.panelTop + this.panelHeight - 26)
                .size(doneWidth, 20)
                .build());
    }

    private void buildRestartPopup() {
        int modalW = Math.min(this.panelWidth - 40, 290);
        int modalH = 104;
        int mx = this.panelLeft + (this.panelWidth - modalW) / 2;
        int my = this.panelTop + (this.panelHeight - modalH) / 2;

        int btnW = (modalW - 28) / 2;
        int btnY = my + modalH - 28;

        this.addRenderableWidget(Button.builder(
                Component.literal("Close Game").withStyle(ChatFormatting.RED),
                b -> {
                    if (this.minecraft != null) {
                        this.minecraft.stop();
                    }
                }
        ).pos(mx + 10, btnY).size(btnW, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Later"),
                b -> {
                    ModToggler.dismissRestartPrompt();
                    this.showRestartPopup = false;
                    closeToParent();
                }
        ).pos(mx + 18 + btnW, btnY).size(btnW, 20).build());
    }

    private void buildProfilesAndModsTab() {
        int innerLeft = this.panelLeft + 8;
        int innerWidth = this.panelWidth - 16;
        int y = this.contentTop;

        ProfileManager.Profile active = ProfileManager.getActiveProfile();
        ProfileManager.Profile[] profiles = ProfileManager.Profile.values();
        int gap = 3;
        int saveW = 74;
        int profileAreaW = innerWidth - saveW - gap;
        int pWidth = (profileAreaW - gap * (profiles.length - 1)) / profiles.length;

        for (int i = 0; i < profiles.length; i++) {
            ProfileManager.Profile p = profiles[i];
            boolean isActive = p == active;
            String raw = isActive ? "[" + p.getDisplayName() + "]" : p.getDisplayName();
            MutableComponent text = Component.literal(trimToWidth(raw, pWidth - 6))
                    .withStyle(isActive ? ChatFormatting.GREEN : ChatFormatting.WHITE);
            this.addRenderableWidget(Button.builder(text, b -> {
                String msg = ProfileManager.apply(p);
                setStatus(msg, p == ProfileManager.Profile.CUSTOM && !ProfileManager.hasCustomPreset() ? COLOR_YELLOW : COLOR_GREEN);
                this.init();
            }).pos(innerLeft + i * (pWidth + gap), y).size(pWidth, 20).build());
        }

        int saveX = innerLeft + innerWidth - saveW;
        this.addRenderableWidget(Button.builder(
                Component.literal("Save Preset").withStyle(ChatFormatting.AQUA),
                b -> {
                    String msg = ProfileManager.saveCustomPreset();
                    setStatus(msg, COLOR_CYAN);
                    this.init();
                }
        ).pos(saveX, y).size(saveW, 20).build());

        y += 24;

        List<ConflictGuard.Conflict> conflicts = ConflictGuard.getConflicts();
        if (!conflicts.isEmpty()) {
            int bannerLines = computeBannerLineCount(conflicts, innerWidth - 10);
            y += 14 + bannerLines * 9 + 4;
        }

        this.viewTop = y;
        this.viewBottom = this.cardBottom - (ModToggler.isRestartRequired() ? 15 : 4);

        List<ModEntry> installed = new ArrayList<>();
        for (ModEntry entry : TOGGLEABLE_MODS) {
            if (ModToggler.getState(entry.key()) != ModToggler.ModState.MISSING) {
                installed.add(entry);
            }
        }

        int scrollbarSpace = 14;
        int gridWidth = innerWidth - scrollbarSpace;
        int colGap = 6;
        int colWidth = (gridWidth - colGap) / 2;
        int infoBtnW = 18;
        int toggleBtnW = colWidth - infoBtnW - 2;
        int rowHeight = 20;
        int rowGap = 2;

        int maxRow = 0;
        for (int i = 0; i < installed.size(); i++) {
            ModEntry entry = installed.get(i);
            int col = i % 2;
            int row = i / 2;
            maxRow = row + 1;
            int bx = innerLeft + col * (colWidth + colGap);
            int baseY = row * (rowHeight + rowGap);

            ModToggler.ModState state = ModToggler.getState(entry.key());
            boolean isOn = state == ModToggler.ModState.ENABLED;
            String suffix = isOn ? ": ON" : ": OFF";
            int maxNameW = Math.max(20, toggleBtnW - 10 - this.font.width(suffix));
            String displayName = trimToWidth(entry.label(), maxNameW);

            MutableComponent btnLabel = Component.literal(displayName + ": ")
                    .append(Component.literal(isOn ? "ON" : "OFF")
                            .withStyle(isOn ? ChatFormatting.GREEN : ChatFormatting.GRAY));

            Button toggleBtn = Button.builder(btnLabel, b -> {
                ModToggler.ToggleResult res = ModToggler.toggle(entry.key());
                setStatus(res.message(), res.success() ? COLOR_GREEN : COLOR_RED_TEXT);
                this.init();
            }).pos(bx, this.viewTop + baseY).size(toggleBtnW, rowHeight).build();
            this.modsButtons.add(new ScrolledButton(toggleBtn, baseY));

            Button infoBtn = Button.builder(
                    Component.literal("i").withStyle(ChatFormatting.AQUA),
                    b -> {
                        this.selectedModInfo = entry;
                        this.init();
                    }
            ).pos(bx + toggleBtnW + 2, this.viewTop + baseY).size(infoBtnW, rowHeight).build();
            this.modsButtons.add(new ScrolledButton(infoBtn, baseY));
        }

        this.modsContentHeight = maxRow * (rowHeight + rowGap);
        this.modsScrollAmount = clampScroll(this.modsScrollAmount, getMaxScroll(this.modsContentHeight));

        if (getMaxScroll(this.modsContentHeight) > 0) {
            int sbX = this.panelLeft + this.panelWidth - 18;
            this.addRenderableWidget(Button.builder(Component.literal("^"), b -> scrollActiveTabBy(-22.0))
                    .pos(sbX, this.viewTop).size(12, 14).build());
            this.addRenderableWidget(Button.builder(Component.literal("v"), b -> scrollActiveTabBy(22.0))
                    .pos(sbX, this.viewBottom - 14).size(12, 14).build());
        }
    }

    private void buildModInfoPopup() {
        ModEntry entry = this.selectedModInfo;
        ModToggler.ModInfo info = ModToggler.getModInfo(entry.key());

        int innerLeft = this.panelLeft + 14;
        int btnY = this.cardBottom - 28;
        int btnW = 120;

        MutableComponent toggleLabel = Component.literal(info.state() == ModToggler.ModState.ENABLED ? "Disable Mod" : "Enable Mod")
                .withStyle(info.state() == ModToggler.ModState.ENABLED ? ChatFormatting.RED : ChatFormatting.GREEN);

        Button toggleBtn = Button.builder(toggleLabel, b -> {
            ModToggler.ToggleResult res = ModToggler.toggle(entry.key());
            setStatus(res.message(), res.success() ? COLOR_GREEN : COLOR_RED_TEXT);
            this.init();
        }).pos(innerLeft, btnY).size(btnW, 20).build();
        toggleBtn.active = (info.state() != ModToggler.ModState.MISSING);
        this.addRenderableWidget(toggleBtn);

        this.addRenderableWidget(Button.builder(
                Component.literal("Back"),
                b -> {
                    this.selectedModInfo = null;
                    this.init();
                }
        ).pos(innerLeft + btnW + 8, btnY).size(80, 20).build());
    }

    private void buildModSettingsTab() {
        ModSettingsManager.Settings s = ModSettingsManager.get();
        int innerLeft = this.panelLeft + 10;
        int scrollbarSpace = 16;
        int innerWidth = this.panelWidth - 20 - scrollbarSpace;
        int gap = 4;
        int halfW = (innerWidth - gap) / 2;
        int h = 19;

        this.viewTop = this.contentTop;
        this.viewBottom = this.cardBottom - 4;

        int y = 2;

        // render pipeline switch
        addSettingsButton(
                Component.literal(trimToWidth("Pipeline: " + ModSettingsManager.getRenderPipelineStatus(), innerWidth - 10))
                        .withStyle(ModToggler.isEnabled("iris") && ModToggler.isEnabled("meshelium")
                                ? ChatFormatting.RED : ChatFormatting.AQUA),
                innerLeft, y, innerWidth, h,
                () -> {
                    String msg = ModSettingsManager.switchRenderPipeline();
                    setStatus(msg, COLOR_CYAN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_PIPELINE, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for chunky
        int cW1 = (innerWidth - gap * 2) * 42 / 100;
        int cW2 = (innerWidth - gap * 2) * 28 / 100;
        int cW3 = innerWidth - gap * 2 - cW1 - cW2;
        addSettingsButton(
                Component.literal("Chunky: ").append(onOff(s.allowChunkyPreGen)),
                innerLeft, y, cW1, h,
                () -> {
                    String msg = ModSettingsManager.setAllowChunkyPreGen(!s.allowChunkyPreGen);
                    setStatus(msg, COLOR_GREEN);
                    this.init();
                }
        );
        addSettingsButton(
                Component.literal("Radius: " + s.chunkyRadius),
                innerLeft + cW1 + gap, y, cW2, h,
                () -> {
                    ModSettingsManager.cycleChunkyRadius();
                    setStatus("Chunky radius set to " + ModSettingsManager.get().chunkyRadius, COLOR_CYAN);
                    this.init();
                }
        );
        addSettingsButton(
                Component.literal("Copy Cmd"),
                innerLeft + cW1 + cW2 + gap * 2, y, cW3, h,
                () -> copyToClipboard(ModSettingsManager.getChunkyCommand())
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_CHUNKY, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for C2ME
        addSettingsButton(
                Component.literal("C2ME Threaded: ").append(onOff(s.c2meThreadedGen)),
                innerLeft, y, halfW, h,
                () -> {
                    ModSettingsManager.toggleC2meThreadedGen();
                    setStatus("Saved C2ME settings", COLOR_GREEN);
                    this.init();
                }
        );
        addSettingsButton(
                Component.literal("C2ME Threads: " + s.c2meWorkerThreads),
                innerLeft + halfW + gap, y, halfW, h,
                () -> {
                    ModSettingsManager.cycleC2meWorkerThreads();
                    setStatus("C2ME thread cap: " + ModSettingsManager.get().c2meWorkerThreads, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_C2ME, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for OSA
        addSettingsButton(
                Component.literal("OSA Particle Cap: " + s.osaParticleCap),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.cycleOsaParticleCap();
                    setStatus("OSA particle cap: " + ModSettingsManager.get().osaParticleCap, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_OSA, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for ServerCore
        addSettingsButton(
                Component.literal("ServerCore Aggressive: ").append(onOff(s.serverCoreAggressive)),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.toggleServerCoreAggressive();
                    setStatus("Saved ServerCore settings", COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_SERVERCORE, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for dymanic FPS
        addSettingsButton(
                Component.literal("Dynamic FPS Background: " + s.dynamicFpsBackground),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.cycleDynamicFps();
                    setStatus("Background FPS limit: " + ModSettingsManager.get().dynamicFpsBackground, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_DYNAMIC_FPS, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for LDL
        addSettingsButton(
                Component.literal("LambDynamicLights: " + s.lambDynLightsMode),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.cycleLambDynLights();
                    setStatus("LambDynamicLights: " + ModSettingsManager.get().lambDynLightsMode, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_LAMBDYNLIGHTS, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for CWB
        addSettingsButton(
                Component.literal("Borderless Fullscreen: ").append(onOff(s.cwbBorderlessFullscreen)),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.toggleCwbBorderless();
                    setStatus("Saved borderless fullscreen setting", COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_CWB, innerWidth, COLOR_NOTE);
        y += 6;

        // settings for Zoomify
        addSettingsButton(
                Component.literal("Zoomify Preset: " + s.zoomifyPreset),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.cycleZoomifyPreset();
                    setStatus("Zoomify preset: " + ModSettingsManager.get().zoomifyPreset, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_ZOOMIFY, innerWidth, COLOR_NOTE);
        y += 6;

        // preset command for Spark
        addSettingsButton(
                Component.literal("Copy: /spark profiler start"),
                innerLeft, y, halfW, h,
                () -> copyToClipboard(ModSettingsManager.SPARK_PROFILER_CMD)
        );
        addSettingsButton(
                Component.literal("Copy: /spark tps"),
                innerLeft + halfW + gap, y, halfW, h,
                () -> copyToClipboard(ModSettingsManager.SPARK_TPS_CMD)
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_SPARK, innerWidth, COLOR_NOTE);
        y += 8;

        // additional mod quick toggles, presets
        y = addModToggleRow(y, innerLeft, innerWidth, h, "entityculling", "Entity Culling", NOTE_ENTITY_CULLING);
        y = addModToggleRow(y, innerLeft, innerWidth, h, "moreculling", "MoreCulling", NOTE_MORE_CULLING);
        y = addModToggleRow(y, innerLeft, innerWidth, h, "immediatelyfast", "ImmediatelyFast", NOTE_IMMEDIATELY_FAST);
        y = addModToggleRow(y, innerLeft, innerWidth, h, "ixeris", "Ixeris", NOTE_IXERIS);
        y = addModToggleRow(y, innerLeft, innerWidth, h, "rrls", "Remove Reloading Screen", NOTE_RRLS);
        y = addModToggleRow(y, innerLeft, innerWidth, h, "badoptimizations", "BadOptimizations", NOTE_BAD_OPT);

        // settings for BetterGrassify
        addSettingsButton(
                Component.literal("BetterGrassify: " + s.betterGrassMode),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.cycleBetterGrassMode();
                    setStatus("BetterGrassify set to " + ModSettingsManager.get().betterGrassMode, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_BETTERGRASS, innerWidth, COLOR_NOTE);
        y += 6;

        y = addModToggleRow(y, innerLeft, innerWidth, h, "continuity", "Continuity", NOTE_CONTINUITY);

        // settings for MCH
        addSettingsButton(
                Component.literal("More Chat History: " + s.moreChatHistoryLines),
                innerLeft, y, innerWidth, h,
                () -> {
                    ModSettingsManager.cycleMoreChatHistory();
                    setStatus("Chat history preset: " + ModSettingsManager.get().moreChatHistoryLines, COLOR_CYAN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, NOTE_CHAT_HISTORY, innerWidth, COLOR_NOTE);
        y += 6;


        this.settingsContentHeight = y;
        this.settingsScrollAmount = clampScroll(this.settingsScrollAmount, getMaxScroll(this.settingsContentHeight));

        if (getMaxScroll(this.settingsContentHeight) > 0) {
            int sbX = this.panelLeft + this.panelWidth - 18;
            this.addRenderableWidget(Button.builder(Component.literal("^"), b -> scrollActiveTabBy(-28.0))
                    .pos(sbX, this.viewTop).size(12, 14).build());
            this.addRenderableWidget(Button.builder(Component.literal("v"), b -> scrollActiveTabBy(28.0))
                    .pos(sbX, this.viewBottom - 14).size(12, 14).build());
        }
    }

    private int addModToggleRow(int y, int innerLeft, int innerWidth, int h, String modKey, String label, String note) {
        ModToggler.ModState state = ModToggler.getState(modKey);
        if (state == ModToggler.ModState.MISSING) {
            return y;
        }
        boolean isOn = state == ModToggler.ModState.ENABLED;
        addSettingsButton(
                Component.literal(label + ": ").append(onOff(isOn)),
                innerLeft, y, innerWidth, h,
                () -> {
                    String msg = ModSettingsManager.toggleModSetting(modKey);
                    setStatus(msg, COLOR_GREEN);
                    this.init();
                }
        );
        y += h + 2;
        y = addNoteBlock(y, note, innerWidth, COLOR_NOTE);
        return y + 6;
    }

    private void addSettingsButton(Component label, int x, int baseY, int w, int h, Runnable action) {
        Button btn = Button.builder(label, b -> action.run()).pos(x, this.viewTop + baseY).size(w, h).build();
        this.settingsButtons.add(new ScrolledButton(btn, baseY));
    }

    private int addNoteBlock(int startY, String text, int maxWidth, int color) {
        int y = startY;
        for (FormattedCharSequence line : this.font.split(Component.literal(text), maxWidth)) {
            this.settingsNotes.add(new NoteRow(y, line, color));
            y += 9;
        }
        return y;
    }

    private int getMaxScroll(int contentHeight) {
        int visibleHeight = Math.max(1, this.viewBottom - this.viewTop);
        return Math.max(0, contentHeight - visibleHeight);
    }

    private static double clampScroll(double amount, int maxScroll) {
        if (amount < 0.0) {
            return 0.0;
        }
        if (amount > maxScroll) {
            return maxScroll;
        }
        return amount;
    }

    private int scrolledY(int baseY, double scrollAmount) {
        return this.viewTop + baseY - (int) scrollAmount;
    }

    private boolean isInScrollViewport(double x, double y) {
        return x >= this.viewLeft && x <= this.viewRight && y >= this.viewTop && y <= this.viewBottom;
    }

    private boolean isScrollableViewActive() {
        if (this.showRestartPopup) {
            return false;
        }
        return (this.activeTab == Tab.PROFILES_MODS && this.selectedModInfo == null)
                || this.activeTab == Tab.MOD_SETTINGS;
    }

    private void scrollActiveTabBy(double delta) {
        if (this.activeTab == Tab.PROFILES_MODS && this.selectedModInfo == null) {
            this.modsScrollAmount = clampScroll(this.modsScrollAmount + delta, getMaxScroll(this.modsContentHeight));
        } else if (this.activeTab == Tab.MOD_SETTINGS) {
            this.settingsScrollAmount = clampScroll(this.settingsScrollAmount + delta, getMaxScroll(this.settingsContentHeight));
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isScrollableViewActive() && mouseX >= this.panelLeft && mouseX <= this.panelLeft + this.panelWidth
                && mouseY >= this.viewTop && mouseY <= this.viewBottom) {
            int max = this.activeTab == Tab.MOD_SETTINGS
                    ? getMaxScroll(this.settingsContentHeight)
                    : getMaxScroll(this.modsContentHeight);
            if (max > 0) {
                scrollActiveTabBy(-scrollY * 22.0);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (isScrollableViewActive() && isInScrollViewport(event.x(), event.y())) {
            List<ScrolledButton> list = this.activeTab == Tab.MOD_SETTINGS ? this.settingsButtons : this.modsButtons;
            double scroll = this.activeTab == Tab.MOD_SETTINGS ? this.settingsScrollAmount : this.modsScrollAmount;
            for (ScrolledButton sb : list) {
                int y = scrolledY(sb.baseY(), scroll);
                Button btn = sb.button();
                if (y + btn.getHeight() < this.viewTop || y > this.viewBottom) {
                    continue;
                }
                btn.setY(y);
                if (btn.mouseClicked(event, isDoubleClick)) {
                    return true;
                }
            }
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (isScrollableViewActive()) {
            int key = event.key();
            if (key == KEY_UP) {
                scrollActiveTabBy(-22.0);
                return true;
            }
            if (key == KEY_DOWN) {
                scrollActiveTabBy(22.0);
                return true;
            }
            if (key == KEY_PAGE_UP) {
                scrollActiveTabBy(-(this.viewBottom - this.viewTop - 24));
                return true;
            }
            if (key == KEY_PAGE_DOWN) {
                scrollActiveTabBy(this.viewBottom - this.viewTop - 24);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private void buildTechTab() {
        int innerLeft = this.panelLeft + 8;
        int by = this.panelTop + this.panelHeight - 26;
        this.addRenderableWidget(Button.builder(
                Component.literal("Copy System Info"),
                b -> copyToClipboard(SystemStats.buildClipboardSummary())
        ).pos(innerLeft, by).size(130, 20).build());
    }

    private void buildBackupsAndLogsTab() {
        int innerLeft = this.panelLeft + 8;
        int innerWidth = this.panelWidth - 16;
        int gap = 6;
        int thirdW = (innerWidth - gap * 2) / 3;
        int halfW = (innerWidth - gap) / 2;

        int y = this.contentTop + 56;
        this.addRenderableWidget(Button.builder(
                Component.literal("Backup Now"),
                b -> {
                    BackupManager.Result res = BackupManager.backup();
                    setStatus(res.message(), res.success() ? COLOR_GREEN : COLOR_RED_TEXT);
                }
        ).pos(innerLeft, y).size(thirdW, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Restore Backup"),
                b -> {
                    BackupManager.Result res = BackupManager.restore();
                    setStatus(res.message(), res.success() ? COLOR_GREEN : COLOR_RED_TEXT);
                }
        ).pos(innerLeft + thirdW + gap, y).size(thirdW, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Reset Defaults"),
                b -> {
                    BackupManager.Result res = BackupManager.resetPackDefaults();
                    setStatus(res.message(), res.success() ? COLOR_YELLOW : COLOR_RED_TEXT);
                }
        ).pos(innerLeft + (thirdW + gap) * 2, y).size(thirdW, 20).build());

        y += 38;
        this.addRenderableWidget(Button.builder(
                Component.literal("Open logs/"),
                b -> openPath(MinecraftifyCoreClient.getLogsDir(), "logs/")
        ).pos(innerLeft, y).size(halfW, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Open latest.log"),
                b -> openPath(MinecraftifyCoreClient.getLogsDir().resolve("latest.log"), "latest.log")
        ).pos(innerLeft + halfW + gap, y).size(halfW, 20).build());

        y += 24;
        this.addRenderableWidget(Button.builder(
                Component.literal("Open mods/"),
                b -> openPath(MinecraftifyCoreClient.getModsDir(), "mods/")
        ).pos(innerLeft, y).size(halfW, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("Open config/"),
                b -> openPath(MinecraftifyCoreClient.getConfigDir(), "config/")
        ).pos(innerLeft + halfW + gap, y).size(halfW, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        graphics.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth, this.panelTop + this.panelHeight, COLOR_BG);
        drawBorder(graphics, this.panelLeft, this.panelTop, this.panelWidth, this.panelHeight, COLOR_BORDER);

        graphics.text(this.font, MinecraftifyCoreClient.PACK_LABEL + " Control Panel", this.panelLeft + 10, this.panelTop + 8, COLOR_TEXT);
        graphics.text(this.font, "v" + MinecraftifyCoreClient.VERSION, this.panelLeft + this.panelWidth - 40, this.panelTop + 8, COLOR_MUTED);

        graphics.fill(this.panelLeft + 6, this.contentTop - 3, this.panelLeft + this.panelWidth - 6, this.cardBottom, COLOR_PANEL);

        if (this.showRestartPopup) {
            renderRestartPopupOverlay(graphics);
            super.extractRenderState(graphics, mouseX, mouseY, delta);
            return;
        }

        switch (this.activeTab) {
            case PROFILES_MODS -> {
                if (this.selectedModInfo != null) {
                    renderModInfoOverlay(graphics);
                } else {
                    renderProfilesAndModsOverlay(graphics, mouseX, mouseY, delta);
                }
            }
            case MOD_SETTINGS -> renderModSettingsOverlay(graphics, mouseX, mouseY, delta);
            case TECH -> renderTechOverlay(graphics);
            case BACKUPS_LOGS -> renderBackupsOverlay(graphics);
        }

        super.extractRenderState(graphics, mouseX, mouseY, delta);

        if (!this.statusMessage.isEmpty() && System.currentTimeMillis() < this.statusExpiresMs) {
            int msgX = this.activeTab == Tab.TECH ? this.panelLeft + 144 : this.panelLeft + 10;
            int msgY = this.panelTop + this.panelHeight - 20;
            int maxW = this.panelLeft + this.panelWidth - 92 - msgX;
            if (maxW > 30) {
                graphics.text(this.font, trimToWidth(this.statusMessage, maxW), msgX, msgY, this.statusColor);
            }
        }
    }

    private void renderRestartPopupOverlay(GuiGraphicsExtractor graphics) {
        int modalW = Math.min(this.panelWidth - 40, 290);
        int modalH = 104;
        int mx = this.panelLeft + (this.panelWidth - modalW) / 2;
        int my = this.panelTop + (this.panelHeight - modalH) / 2;

        graphics.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth, this.panelTop + this.panelHeight, 0x88000000);
        graphics.fill(mx, my, mx + modalW, my + modalH, COLOR_MODAL);
        drawBorder(graphics, mx, my, modalW, modalH, COLOR_YELLOW);

        graphics.text(this.font, "Restart required to apply changes.", mx + 12, my + 16, COLOR_YELLOW);
        int ty = my + 34;
        for (FormattedCharSequence line : this.font.split(
                Component.literal("Your changes are saved. Close the game now, or keep playing and restart later."),
                modalW - 24)) {
            graphics.text(this.font, line, mx + 12, ty, COLOR_TEXT);
            ty += 10;
        }
    }

    private void renderProfilesAndModsOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int innerLeft = this.panelLeft + 8;
        int innerWidth = this.panelWidth - 16;

        List<ConflictGuard.Conflict> conflicts = ConflictGuard.getConflicts();
        if (!conflicts.isEmpty()) {
            int by = this.contentTop + 24;
            List<FormattedCharSequence> wrapped = new ArrayList<>();
            for (ConflictGuard.Conflict c : conflicts) {
                wrapped.addAll(this.font.split(Component.literal(c.toDisplayString()), innerWidth - 10));
                if (wrapped.size() >= 3) {
                    break;
                }
            }
            int bh = 14 + wrapped.size() * 9;
            graphics.fill(innerLeft, by, innerLeft + innerWidth, by + bh, COLOR_RED_BG);
            drawBorder(graphics, innerLeft, by, innerWidth, bh, 0xFFFF5555);
            graphics.text(this.font, "Conflict Guard (" + conflicts.size() + ")", innerLeft + 5, by + 3, COLOR_RED_TEXT);
            int ly = by + 13;
            for (FormattedCharSequence line : wrapped) {
                graphics.text(this.font, line, innerLeft + 5, ly, 0xFFFFD1CC);
                ly += 9;
            }
        }

        renderScrolledButtons(graphics, this.modsButtons, this.modsScrollAmount, mouseX, mouseY, delta);
        drawScrollbar(graphics, this.modsContentHeight, (int) this.modsScrollAmount, getMaxScroll(this.modsContentHeight));

        if (ModToggler.isRestartRequired()) {
            graphics.text(this.font, "Restart Minecraft to apply toggled mods.", innerLeft + 2, this.cardBottom - 12, COLOR_YELLOW);
        }
    }

    private void renderModInfoOverlay(GuiGraphicsExtractor graphics) {
        ModEntry entry = this.selectedModInfo;
        ModToggler.ModInfo info = ModToggler.getModInfo(entry.key());

        int x = this.panelLeft + 14;
        int y = this.contentTop + 8;
        int maxW = this.panelWidth - 28;

        graphics.text(this.font, entry.label() + " (" + entry.key() + ")", x, y, COLOR_CYAN);
        y += 14;

        for (FormattedCharSequence line : this.font.split(Component.literal(entry.description()), maxW)) {
            graphics.text(this.font, line, x, y, COLOR_TEXT);
            y += 10;
        }
        y += 6;

        int statusColor = switch (info.state()) {
            case ENABLED -> COLOR_GREEN;
            case DISABLED -> COLOR_MUTED;
            case MISSING -> COLOR_RED_TEXT;
        };
        String statusText = switch (info.state()) {
            case ENABLED -> "Enabled";
            case DISABLED -> "Disabled";
            case MISSING -> "Missing";
        };
        drawInfoRow(graphics, x, y, "Status:", statusText, statusColor, maxW);
        y += 13;
        drawInfoRow(graphics, x, y, "JAR File:", info.fileName(), COLOR_TEXT, maxW);
        y += 13;
        drawInfoRow(graphics, x, y, "File Size:", info.state() == ModToggler.ModState.MISSING ? "N/A" : info.formattedSize(), COLOR_MUTED, maxW);
        y += 18;

        String activeConflict = ConflictGuard.getActiveConflictForMod(entry.key());
        String ruleNote = ConflictGuard.getRuleNoteForMod(entry.key());
        if (activeConflict != null) {
            List<FormattedCharSequence> lines = this.font.split(Component.literal(activeConflict), maxW - 10);
            int bh = 8 + lines.size() * 10;
            graphics.fill(x, y, x + maxW, y + bh, COLOR_RED_BG);
            drawBorder(graphics, x, y, maxW, bh, 0xFFFF5555);
            int ly = y + 4;
            for (FormattedCharSequence line : lines) {
                graphics.text(this.font, line, x + 5, ly, COLOR_RED_TEXT);
                ly += 10;
            }
        } else if (ruleNote != null) {
            graphics.text(this.font, "Conflict Guard:", x, y, COLOR_YELLOW);
            y += 11;
            for (FormattedCharSequence line : this.font.split(Component.literal(ruleNote), maxW)) {
                graphics.text(this.font, line, x, y, COLOR_NOTE);
                y += 10;
            }
        }

        if (ModToggler.isRestartRequired()) {
            graphics.text(this.font, "Restart Minecraft to apply toggled mods.", x, this.cardBottom - 40, COLOR_YELLOW);
        }
    }

    private void renderModSettingsOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int innerLeft = this.panelLeft + 10;
        boolean inside = isInScrollViewport(mouseX, mouseY);
        int effMouseX = inside ? mouseX : -10000;
        int effMouseY = inside ? mouseY : -10000;

        graphics.enableScissor(this.viewLeft, this.viewTop, this.viewRight, this.viewBottom);
        for (ScrolledButton sb : this.settingsButtons) {
            int y = scrolledY(sb.baseY(), this.settingsScrollAmount);
            Button btn = sb.button();
            if (y + btn.getHeight() < this.viewTop || y > this.viewBottom) {
                continue;
            }
            btn.setY(y);
            btn.extractRenderState(graphics, effMouseX, effMouseY, delta);
        }
        for (NoteRow row : this.settingsNotes) {
            int y = scrolledY(row.baseY(), this.settingsScrollAmount);
            if (y + 10 < this.viewTop || y > this.viewBottom) {
                continue;
            }
            graphics.text(this.font, row.text(), innerLeft, y, row.color());
        }
        graphics.disableScissor();

        drawScrollbar(graphics, this.settingsContentHeight, (int) this.settingsScrollAmount, getMaxScroll(this.settingsContentHeight));
    }

    private void renderScrolledButtons(GuiGraphicsExtractor graphics, List<ScrolledButton> list, double scrollAmount, int mouseX, int mouseY, float delta) {
        boolean inside = isInScrollViewport(mouseX, mouseY);
        int effMouseX = inside ? mouseX : -10000;
        int effMouseY = inside ? mouseY : -10000;

        graphics.enableScissor(this.viewLeft, this.viewTop, this.viewRight, this.viewBottom);
        for (ScrolledButton sb : list) {
            int y = scrolledY(sb.baseY(), scrollAmount);
            Button btn = sb.button();
            if (y + btn.getHeight() < this.viewTop || y > this.viewBottom) {
                continue;
            }
            btn.setY(y);
            btn.extractRenderState(graphics, effMouseX, effMouseY, delta);
        }
        graphics.disableScissor();
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics, int contentH, int scrollY, int maxScroll) {
        if (maxScroll <= 0) {
            return;
        }
        int trackX = this.panelLeft + this.panelWidth - 14;
        int trackTop = this.viewTop + 16;
        int trackBottom = this.viewBottom - 16;
        int trackH = Math.max(12, trackBottom - trackTop);
        graphics.fill(trackX, trackTop, trackX + 4, trackTop + trackH, COLOR_SCROLL_TRACK);

        int viewH = Math.max(1, this.viewBottom - this.viewTop);
        int thumbH = Math.max(12, trackH * viewH / Math.max(1, contentH));
        int thumbRange = Math.max(0, trackH - thumbH);
        int thumbY = trackTop + thumbRange * scrollY / maxScroll;
        graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, COLOR_SCROLL_THUMB);
    }

    private void renderTechOverlay(GuiGraphicsExtractor graphics) {
        int x = this.panelLeft + 12;
        int y = this.contentTop + 6;
        int lineStep = 14;
        int maxW = this.panelWidth - 24;

        // Render wide banner centered at the top of the System tab
        int bannerX = this.panelLeft + (this.panelWidth - BANNER_W) / 2;
        graphics.blit(
                net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                BANNER_TEXTURE,
                bannerX, y,
                0.0f, 0.0f,
                BANNER_W, BANNER_H,
                BANNER_W, BANNER_H
        );
        y += BANNER_H + 8;

        SystemStats.ensureUpdated();
        SystemStats.ensureGpuCached();

        drawInfoRow(graphics, x, y, "Pack:", MinecraftifyCoreClient.PACK_LABEL + " (core v" + MinecraftifyCoreClient.VERSION + ")", COLOR_ACCENT, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "CPU:", SystemStats.getCpuLoadFormatted() + " (" + SystemStats.getCpuThreads() + " threads)", COLOR_TEXT, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "RAM:", SystemStats.getRamUsedMb() + " MB used, " + SystemStats.getRamAllocatedMb() + " MB alloc, " + SystemStats.getRamMaxMb() + " MB max", COLOR_TEXT, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "GPU:", SystemStats.getGpuRenderer(), COLOR_CYAN, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "OpenGL:", SystemStats.getOpenGlVersion(), COLOR_TEXT, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "Java:", SystemStats.getJavaVersion() + " (" + SystemStats.getJavaVendor() + ")", COLOR_TEXT, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "JVM:", SystemStats.getJvmName(), COLOR_MUTED, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "Fabric:", "Loader " + SystemStats.getFabricLoaderVersion(), COLOR_TEXT, maxW);
        y += lineStep;
        drawInfoRow(graphics, x, y, "Mods:", SystemStats.getEnabledModsCount() + " enabled, " + SystemStats.getDisabledModsCount() + " disabled (.jar)", COLOR_TEXT, maxW);
        y += lineStep;
        int conflictCount = ConflictGuard.getConflicts().size();
        drawInfoRow(graphics, x, y, "Conflicts:", conflictCount == 0 ? "None" : conflictCount + " active", conflictCount == 0 ? COLOR_GREEN : COLOR_RED_TEXT, maxW);
    }

    private void renderBackupsOverlay(GuiGraphicsExtractor graphics) {
        int x = this.panelLeft + 12;
        int y = this.contentTop + 6;
        int maxW = this.panelWidth - 24;

        drawInfoRow(graphics, x, y, "Backup Dir:", "config/minecraftify/backups/", COLOR_MUTED, maxW);
        y += 13;
        drawInfoRow(graphics, x, y, "Last Backup:", BackupManager.getLastBackupTimestamp(), COLOR_CYAN, maxW);
        y += 13;
        drawInfoRow(graphics, x, y, "Total Size:", BackupManager.getFormattedBackupSize()
                + " (options: " + BackupManager.getOptionsBackupSize()
                + ", sodium: " + BackupManager.getSodiumBackupSize() + ")", COLOR_TEXT, maxW);

        graphics.text(this.font, "Quick Open:", x, this.contentTop + 82, COLOR_MUTED);
    }

    private int computeBannerLineCount(List<ConflictGuard.Conflict> conflicts, int maxWidth) {
        int count = 0;
        for (ConflictGuard.Conflict c : conflicts) {
            count += this.font.split(Component.literal(c.toDisplayString()), maxWidth).size();
            if (count >= 3) {
                return 3;
            }
        }
        return count;
    }

    private void drawInfoRow(GuiGraphicsExtractor graphics, int x, int y, String label, String value, int valueColor, int maxWidth) {
        int labelW = 72;
        graphics.text(this.font, label, x, y, COLOR_MUTED);
        graphics.text(this.font, trimToWidth(value, maxWidth - labelW), x + labelW, y, valueColor);
    }

    private static void drawBorder(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int target = Math.max(0, maxWidth - this.font.width(ellipsis));
        String trimmed = this.font.plainSubstrByWidth(text, target);
        return trimmed + ellipsis;
    }

    private static MutableComponent onOff(boolean enabled) {
        return Component.literal(enabled ? "ON" : "OFF")
                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GRAY);
    }

    private void copyToClipboard(String text) {
        if (this.minecraft != null && this.minecraft.keyboardHandler != null) {
            this.minecraft.keyboardHandler.setClipboard(text);
            setStatus("Copied: " + text, COLOR_CYAN);
        }
    }

    private void openPath(Path path, String displayName) {
        try {
            Blaze3D.openPath(path);
            setStatus("Opened " + displayName, COLOR_GREEN);
        } catch (Throwable e) {
            setStatus("Could not open " + displayName + ": " + e.getMessage(), COLOR_RED_TEXT);
        }
    }

    private void setStatus(String message, int color) {
        this.statusMessage = message;
        this.statusColor = color;
        this.statusExpiresMs = System.currentTimeMillis() + 5000L;
    }

    private void requestClose() {
        if (this.showRestartPopup) {
            ModToggler.dismissRestartPrompt();
            this.showRestartPopup = false;
            closeToParent();
            return;
        }
        if (this.selectedModInfo != null) {
            this.selectedModInfo = null;
            this.init();
            return;
        }
        if (ModToggler.shouldPromptRestart()) {
            this.showRestartPopup = true;
            this.init();
            return;
        }
        closeToParent();
    }

    private void closeToParent() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    @Override
    public void onClose() {
        requestClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
