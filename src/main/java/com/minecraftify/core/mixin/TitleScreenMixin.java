package com.minecraftify.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.minecraftify.core.ConflictGuard;
import com.minecraftify.core.MinecraftifyScreen;
import com.minecraftify.core.ModSettingsManager;
import com.minecraftify.core.SetupWizardScreen;
import com.minecraftify.core.SystemStats;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    private static boolean minecraftify$wizardShownThisLaunch = false;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void minecraftify$addMenuButton(CallbackInfo ci) {
        boolean hasConflicts = ConflictGuard.hasConflicts();
        MutableComponent label = Component.literal("Minecraftify");
        if (hasConflicts) {
            label = label.append(Component.literal(" [!]").withStyle(ChatFormatting.RED));
        }

        int buttonWidth = Math.max(76, this.font.width(label) + 12);
        int buttonHeight = 20;

        String optionsText = Component.translatable("menu.options").getString();
        String quitText = Component.translatable("menu.quit").getString();
        int optionsLeft = this.width / 2 - 100;
        int quitRight = this.width / 2 + 100;
        int rowY = this.height / 4 + 48 + 72 + 24;

        for (GuiEventListener child : this.children()) {
            if (child instanceof Button btn) {
                String msg = btn.getMessage().getString();
                if (msg.equals(optionsText)) {
                    optionsLeft = btn.getX();
                    rowY = btn.getY();
                } else if (msg.equals(quitText)) {
                    quitRight = btn.getX() + btn.getWidth();
                    rowY = btn.getY();
                }
            }
        }

        int x = quitRight + 4;
        int y = rowY;

        for (int attempt = 0; attempt < 4; attempt++) {
            AbstractWidget blocker = findOverlap(x, y, buttonWidth, buttonHeight);
            if (blocker == null) {
                break;
            }
            x = blocker.getX() + blocker.getWidth() + 4;
        }

        if (x + buttonWidth > this.width - 4) {
            int leftX = optionsLeft - buttonWidth - 4;
            for (int attempt = 0; attempt < 4; attempt++) {
                AbstractWidget blocker = findOverlap(leftX, y, buttonWidth, buttonHeight);
                if (blocker == null) {
                    break;
                }
                leftX = blocker.getX() - buttonWidth - 4;
            }
            x = Math.max(4, leftX);
        }

        Button button = Button.builder(label, b -> {
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new MinecraftifyScreen(this));
            }
        }).pos(x, y).size(buttonWidth, buttonHeight).build();

        this.addRenderableWidget(button);

        if (!minecraftify$wizardShownThisLaunch
                && !ModSettingsManager.get().setupComplete
                && this.minecraft != null) {
            minecraftify$wizardShownThisLaunch = true;
            this.minecraft.execute(() -> this.minecraft.gui.setScreen(new SetupWizardScreen(this)));
        }
    }

    private AbstractWidget findOverlap(int x, int y, int w, int h) {
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractWidget widget && widget.visible) {
                boolean overlapsX = x < widget.getX() + widget.getWidth() && x + w > widget.getX();
                boolean overlapsY = y < widget.getY() + widget.getHeight() && y + h > widget.getY();
                if (overlapsX && overlapsY) {
                    return widget;
                }
            }
        }
        return null;
    }

    @WrapOperation(
            method = "extractRenderState",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"
            )
    )
    private void minecraftify$replaceCreditsLine(
            GuiGraphicsExtractor graphics,
            Font font,
            String text,
            int x,
            int y,
            int color,
            Operation<Void> original
    ) {
        if (x <= 4 && y >= this.height - 20) {
            original.call(graphics, font, SystemStats.getTitleReadout(), x, y, color);
            return;
        }
        original.call(graphics, font, text, x, y, color);
    }
}