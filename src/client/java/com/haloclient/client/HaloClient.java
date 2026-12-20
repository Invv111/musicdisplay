package com.haloclient.client;

import com.haloclient.client.config.ConfigManager;
import com.haloclient.client.render.HaloRenderPipelines;
import com.haloclient.client.util.FrameClock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import com.haloclient.client.module.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;

public class HaloClient implements ClientModInitializer {

    
    public static HaloClient INSTANCE;
    public ModuleManager moduleManager;

    public static final net.minecraft.client.KeyMapping.Category HALO_CATEGORY = net.minecraft.client.KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("halo", "halo"));

    public static final net.minecraft.client.KeyMapping openClickGuiKey = new net.minecraft.client.KeyMapping(
            "key.halo.clickgui",
            InputConstants.KEY_RSHIFT,
            HALO_CATEGORY
    );

    @Override
    public void onInitializeClient() {
        INSTANCE = this;
        HaloRenderPipelines.init();
        moduleManager = new ModuleManager();
        ConfigManager.load(moduleManager);
        com.haloclient.client.gui.click.SpotifyManager.getInstance().load();
        com.haloclient.client.gui.click.SpotifyManager.getInstance().startPolling();
        // The Windows media bridge only runs while "Windows" is the selected music source
        com.haloclient.client.gui.click.WindowsMediaManager.getInstance()
                .syncWithSource(com.haloclient.client.gui.click.MusicDisplayOverlay.getMusicSource());

        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ConfigManager.tick(moduleManager);
            while (openClickGuiKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new com.haloclient.client.gui.click.ClickGUI());
                }
            }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try {
                ConfigManager.save(moduleManager);
            } catch (Throwable ignored) {}
            try {
                com.haloclient.client.gui.click.SpotifyManager.getInstance().cleanOldArtworkCache();
            } catch (Throwable ignored) {}
            try {
                com.haloclient.client.gui.click.WindowsMediaManager.getInstance().stop();
            } catch (Throwable ignored) {}
        });
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public static void renderModules(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        FrameClock.update();

        if (INSTANCE != null && INSTANCE.moduleManager != null) {
            INSTANCE.moduleManager.getModules().stream()
                    .filter(com.haloclient.client.module.Module::isEnabled)
                    .forEach(m -> m.onRender(graphics, deltaTracker));
        }

        com.haloclient.client.gui.click.HttpNotificationManager.render(graphics);
    }
}
