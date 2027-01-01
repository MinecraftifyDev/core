package com.minecraftify.core.mixin;

import com.minecraftify.core.MinecraftifyScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void minecraftify$addPauseButton(CallbackInfo ci) {
        int btnWidth = 98;
        int btnHeight = 20;
        int x = this.width - btnWidth - 8;
        int y = this.height - btnHeight - 8;

        this.addRenderableWidget(
                Button.builder(
                        Component.literal("Minecraftify"),
                        btn -> {
                            if (this.minecraft != null) {
                                this.minecraft.gui.setScreen(new MinecraftifyScreen(this));
                            }
                        }
                )
                .bounds(x, y, btnWidth, btnHeight)
                .build()
        );
    }
}