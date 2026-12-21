package com.haloclient.client.mixin;

import com.haloclient.client.gui.click.ClickGUI;
import com.haloclient.client.gui.click.DetachedNextElement;
import com.haloclient.client.gui.click.MusicDisplayOverlay;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseMixin {

    @Shadow @Final private Minecraft minecraft;
    @Shadow private int activeButton;
    @Shadow private double mousePressedTime;
    @Shadow private double xpos;
    @Shadow private double ypos;

    @Unique
    private boolean halo$active() {
        return minecraft.screen instanceof ChatScreen || minecraft.screen instanceof ClickGUI;
    }

    @Unique
    private double halo$scaledX(double x) {
        return x * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
    }

    @Unique
    private double halo$scaledY(double y) {
        return y * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void halo$onButton(long window, int button, int action, int modifiers, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow() || !halo$active()) return;
        double x = halo$scaledX(xpos), y = halo$scaledY(ypos);
        if (action == 1) { // GLFW_PRESS
            if (MusicDisplayOverlay.onMouseClicked(x, y, button) || DetachedNextElement.onMouseClicked(x, y, button)) {
                activeButton = button;
                mousePressedTime = Blaze3D.getTime();
                ci.cancel();
            }
        } else if (action == 0) { // GLFW_RELEASE
            boolean overlay = MusicDisplayOverlay.onMouseReleased(x, y, button);
            boolean detached = DetachedNextElement.onMouseReleased(x, y, button);
            if (overlay || detached) {
                activeButton = -1;
                ci.cancel();
            }
        }
    }

    @Inject(method = "onMove", at = @At("HEAD"))
    private void halo$onMove(long window, double newX, double newY, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow() || activeButton == -1 || !halo$active()) return;
        double x = halo$scaledX(newX), y = halo$scaledY(newY);
        double dx = halo$scaledX(newX - xpos), dy = halo$scaledY(newY - ypos);
        MusicDisplayOverlay.onMouseDragged(x, y, activeButton, dx, dy);
        DetachedNextElement.onMouseDragged(x, y, activeButton, dx, dy);
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void halo$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow() || !halo$active()) return;
        double x = halo$scaledX(xpos), y = halo$scaledY(ypos);
        if (MusicDisplayOverlay.onMouseScrolled(x, y, horizontal, vertical)
                || DetachedNextElement.onMouseScrolled(x, y, horizontal, vertical)
                || minecraft.screen instanceof ClickGUI gui && gui.onScroll(x, y, vertical)) {
            ci.cancel();
        }
    }
}
