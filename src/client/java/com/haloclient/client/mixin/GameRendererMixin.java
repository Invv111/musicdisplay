package com.haloclient.client.mixin;

import com.haloclient.client.render.CaptureManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void halo$onAfterRenderLevel(CallbackInfo ci) {
        // Po wyrenderowaniu poziomu, ale przed GUI: kopia klatki pod rozmycie
        CaptureManager.updateCapture(Minecraft.getInstance());
    }

}
