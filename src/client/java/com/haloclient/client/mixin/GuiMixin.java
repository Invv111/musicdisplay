package com.haloclient.client.mixin;

import com.haloclient.client.HaloClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

    /** The target's arguments are left out: the second one is a float up to 1.20.6 and a DeltaTracker from 1.21. */
    @Inject(method = "render", at = @At("TAIL"))
    private void halo$afterHud(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        HaloClient.renderModules(new GuiGraphics(mc, mc.renderBuffers().bufferSource()));
    }
}
