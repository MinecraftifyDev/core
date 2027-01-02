package com.minecraftify.core;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class SetupWizardScreen extends Screen {
    private static final int STEP_WELCOME = 0;
    private static final int STEP_PROFILE = 1;
    private static final int STEP_PIPELINE = 2;
    private static final int STEP_FINISH = 3;

    private final Screen parent;
    private int step = STEP_WELCOME;
    private int targetStep = STEP_WELCOME;
    private boolean transitioningOut = false;

    private ProfileManager.Profile selectedProfile;
    private boolean useIris;
    private final boolean initialIris;

    // Animation state
    private float globalTime = 0f;
    private float cardAnim = 0f;
    private float progressAnim = 0.25f;

    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random();

    public SetupWizardScreen(Screen parent) {
        super(Component.literal("Minecraftify Setup Wizard"));
        this.parent = parent;
        ProfileManager.Profile active = ProfileManager.getActiveProfile();
        this.selectedProfile = active == ProfileManager.Profile.CUSTOM
                ? ProfileManager.Profile.BALANCED
                : active;
        this.initialIris = ModToggler.isEnabled("iris") || !ModToggler.isEnabled("meshelium");
        this.useIris = this.initialIris;
    }

    private boolean willRequireRestart() {
        return ModToggler.isRestartRequired()
                || (useIris != initialIris)
                || (selectedProfile == ProfileManager.Profile.ULTRA);
    }

    @Override
    protected void init() {
        this.clearWidgets();

        if (particles.isEmpty()) {
            for (int i = 0; i < 40; i++) {
                particles.add(new Particle(
                        random.nextFloat() * Math.max(this.width, 640),
                        random.nextFloat() * Math.max(this.height, 480),
                        random.nextFloat() * 14f + 6f,
                        random.nextFloat() * 2.2f + 1.0f,
                        random.nextFloat() * 0.4f + 0.15f
                ));
            }
        }

        int cx = this.width / 2;
        int cardW = Math.min(this.width - 28, 310);
        int cardH = 216;
        int cardY = (this.height - cardH) / 2;
        int btnW = cardW - 44;
        int bx = cx - btnW / 2;

        if (step == STEP_WELCOME) {
            this.addRenderableWidget(Button.builder(
                    Component.literal("Get Started ->").withStyle(ChatFormatting.GREEN),
                    b -> goToStep(STEP_PROFILE)
            ).pos(cx - 82, cardY + 138).size(164, 22).build());

            this.addRenderableWidget(Button.builder(
                    Component.literal("Skip Setup").withStyle(ChatFormatting.GRAY),
                    b -> skipSetup()
            ).pos(cx - 82, cardY + 166).size(164, 20).build());

        } else if (step == STEP_PROFILE) {
            addProfileButton(ProfileManager.Profile.BALANCED, "Balanced (recommended)", bx, cardY + 62, btnW);
            addProfileButton(ProfileManager.Profile.ULTRA, "Potato (lowest quality)", bx, cardY + 88, btnW);
            addProfileButton(ProfileManager.Profile.SHADERS, "Best (highest quality)", bx, cardY + 114, btnW);

            this.addRenderableWidget(Button.builder(Component.literal("<- Back"), b -> goToStep(STEP_WELCOME))
                    .pos(bx, cardY + 164).size((btnW - 8) / 2, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("Next ->").withStyle(ChatFormatting.AQUA), b -> goToStep(STEP_PIPELINE))
                    .pos(cx + 4, cardY + 164).size((btnW - 8) / 2, 20).build());

        } else if (step == STEP_PIPELINE) {
            this.addRenderableWidget(Button.builder(
                    Component.literal((useIris ? "[✓] " : "    ") + "Advanced rendering (Iris)")
                            .withStyle(useIris ? ChatFormatting.AQUA : ChatFormatting.WHITE),
                    b -> {
                        useIris = true;
                        this.init();
                    }
            ).pos(bx, cardY + 68).size(btnW, 24).build());

            this.addRenderableWidget(Button.builder(
                    Component.literal((!useIris ? "[✓] " : "    ") + "Basic rendering (Meshelium)")
                            .withStyle(!useIris ? ChatFormatting.GREEN : ChatFormatting.WHITE),
                    b -> {
                        useIris = false;
                        this.init();
                    }
            ).pos(bx, cardY + 98).size(btnW, 24).build());

            this.addRenderableWidget(Button.builder(Component.literal("<- Back"), b -> goToStep(STEP_PROFILE))
                    .pos(bx, cardY + 164).size((btnW - 8) / 2, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("Review ->").withStyle(ChatFormatting.AQUA), b -> goToStep(STEP_FINISH))
                    .pos(cx + 4, cardY + 164).size((btnW - 8) / 2, 20).build());

        } else if (step == STEP_FINISH) {
            if (willRequireRestart()) {
                this.addRenderableWidget(Button.builder(
                        Component.literal("Apply & restart now").withStyle(ChatFormatting.RED),
                        b -> applyAndFinish(true)
                ).pos(cx - 95, cardY + 136).size(190, 22).build());

                this.addRenderableWidget(Button.builder(
                        Component.literal("Apply & restart later"),
                        b -> applyAndFinish(false)
                ).pos(cx - 95, cardY + 164).size(190, 20).build());
            } else {
                this.addRenderableWidget(Button.builder(
                        Component.literal("Apply & start playing").withStyle(ChatFormatting.GREEN),
                        b -> applyAndFinish(false)
                ).pos(cx - 95, cardY + 148).size(190, 22).build());
            }
        }
    }

    private void addProfileButton(ProfileManager.Profile profile, String label, int x, int y, int w) {
        boolean selected = this.selectedProfile == profile;
        this.addRenderableWidget(Button.builder(
                Component.literal((selected ? "[✓] " : "    ") + label)
                        .withStyle(selected ? ChatFormatting.GREEN : ChatFormatting.WHITE),
                b -> {
                    this.selectedProfile = profile;
                    this.init();
                }
        ).pos(x, y).size(w, 22).build());
    }

    private void goToStep(int next) {
        if (transitioningOut || next == step) {
            return;
        }
        this.targetStep = next;
        this.transitioningOut = true;
    }

    private void skipSetup() {
        ModSettingsManager.Settings s = ModSettingsManager.get();
        s.setupComplete = true;
        ModSettingsManager.save();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }

    private void applyAndFinish(boolean closeGame) {
        // 1. Apply the chosen optimization profile (auto-backs up via BackupManager)
        ProfileManager.apply(selectedProfile);

        // 2. Enforce the chosen rendering pipeline (disables conflicting mod + marks restart)
        ModSettingsManager.setRenderPipeline(useIris);

        // 3. Persist setup complete flag
        ModSettingsManager.Settings s = ModSettingsManager.get();
        s.setupComplete = true;
        s.activeProfile = selectedProfile.name();
        ModSettingsManager.save();

        if (this.minecraft != null) {
            if (closeGame) {
                this.minecraft.stop();
            } else {
                this.minecraft.gui.setScreen(this.parent);
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        float dt = Math.min(delta * 0.05f, 0.1f);
        globalTime += dt;

        if (transitioningOut) {
            cardAnim = Math.max(0f, cardAnim - dt * 5.5f);
            if (cardAnim <= 0.01f) {
                step = targetStep;
                transitioningOut = false;
                this.init();
            }
        } else {
            cardAnim = Math.min(1f, cardAnim + dt * 3.8f);
        }

        float targetProgress = (step + 1) / 4.0f;
        progressAnim = Mth.lerp(Math.min(1f, dt * 6.0f), progressAnim, targetProgress);

        float eased = easeOutCubic(cardAnim);
        int alphaInt = Mth.clamp((int) (eased * 255), 0, 255);
        int slideOffset = (int) ((1f - eased) * 18);

        // Animated dark backdrop
        g.fill(0, 0, this.width, this.height, 0xE60B0F17);

        // Floating glowing particles
        for (Particle p : particles) {
            p.y -= p.speed * dt;
            p.x += (float) Math.sin(globalTime * 1.2f + p.phase) * 7f * dt;
            if (p.y < -8) {
                p.y = this.height + 8;
                p.x = random.nextFloat() * this.width;
            }
            int pa = Mth.clamp((int) (p.alpha * (0.6f + 0.4f * Math.sin(globalTime * 2.4f + p.phase)) * 255), 0, 255);
            int size = Math.max(1, (int) p.size);
            g.fill((int) p.x, (int) p.y, (int) p.x + size, (int) p.y + size, (pa << 24) | 0x3FB950);
        }

        int cardW = Math.min(this.width - 28, 310);
        int cardH = 216;
        int cardX = (this.width - cardW) / 2;
        int cardY = (this.height - cardH) / 2 + slideOffset;

        // Soft outer glow + frosted card body
        int glowA = (int) (eased * 75);
        g.fill(cardX - 2, cardY - 2, cardX + cardW + 2, cardY + cardH + 2, (glowA << 24) | 0x3FB950);
        int bgA = (int) (eased * 230);
        g.fill(cardX, cardY, cardX + cardW, cardY + cardH, (bgA << 24) | 0x161B22);
        drawBorder(g, cardX, cardY, cardW, cardH, ((int) (eased * 160) << 24) | 0x30363D);

        // Smooth animated top progress bar
        int barW = (int) (cardW * progressAnim);
        g.fill(cardX, cardY, cardX + cardW, cardY + 3, 0x33FFFFFF);
        g.fill(cardX, cardY, cardX + barW, cardY + 3, 0xFF3FB950);

        int cx = this.width / 2;
        int textColor = (alphaInt << 24) | 0xE6EDF3;
        int mutedColor = (alphaInt << 24) | 0x8B949E;
        int greenColor = (alphaInt << 24) | 0x56D364;
        int warnColor = (alphaInt << 24) | 0xE3B341;

        if (alphaInt > 24) {
            drawCentered(g, MinecraftifyCoreClient.PACK_LABEL + " First-Time Setup Wizard", cx, cardY + 14, greenColor);

            if (step == STEP_WELCOME) {
                String player = (this.minecraft != null && this.minecraft.getUser() != null)
                        ? this.minecraft.getUser().getName()
                        : "Player";
                drawCentered(g, "Welcome, " + player + "!", cx, cardY + 48, textColor);
                drawWrappedCentered(g, "Let's pick your optimization preset and rendering pipeline in a few seconds.", cx, cardY + 72, cardW - 36, mutedColor);

            } else if (step == STEP_PROFILE) {
                drawCentered(g, "Choose optimization profile", cx, cardY + 36, textColor);
                drawWrappedCentered(g, "Pick \"Balanced\" if not sure.", cx, cardY + 44, cardW - 32, mutedColor);

            } else if (step == STEP_PIPELINE) {
                drawCentered(g, "Choose rendering pipeline", cx, cardY + 36, textColor);
                drawWrappedCentered(g, "Iris and Meshelium cannot run together.", cx, cardY + 48, cardW - 36, mutedColor);
                drawCentered(g, "Restart required after switching.", cx, cardY + 136, warnColor);

            } else if (step == STEP_FINISH) {
                String pipeName = useIris ? "Iris" : "Meshelium";
                if (willRequireRestart()) {
                    drawCentered(g, "Restart required", cx, cardY + 44, warnColor);
                    drawCentered(g, "Profile: " + selectedProfile.getDisplayName() + " | Pipeline: " + pipeName, cx, cardY + 68, textColor);
                    drawWrappedCentered(g, "Changes will apply after restarting Minecraft.", cx, cardY + 90, cardW - 36, mutedColor);
                } else {
                    drawCentered(g, "Ready to play!", cx, cardY + 48, greenColor);
                    drawCentered(g, "Profile: " + selectedProfile.getDisplayName() + " | Pipeline: " + pipeName, cx, cardY + 74, textColor);
                    drawCentered(g, "All settings saved cleanly.", cx, cardY + 96, mutedColor);
                }
            }
        }

        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void drawCentered(GuiGraphicsExtractor g, String text, int cx, int y, int color) {
        g.text(this.font, text, cx - this.font.width(text) / 2, y, color);
    }

    private void drawWrappedCentered(GuiGraphicsExtractor g, String text, int cx, int startY, int maxW, int color) {
        int y = startY;
        for (FormattedCharSequence line : this.font.split(Component.literal(text), maxW)) {
            g.text(this.font, line, cx - this.font.width(line) / 2, y, color);
            y += 10;
        }
    }

    private static void drawBorder(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static float easeOutCubic(float t) {
        return 1f - (float) Math.pow(1f - t, 3);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class Particle {
        float x, y, speed, size, alpha, phase;

        Particle(float x, float y, float speed, float size, float alpha) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.size = size;
            this.alpha = alpha;
            this.phase = x * 0.05f;
        }
    }
}