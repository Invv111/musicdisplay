package com.haloclient.client;

import com.haloclient.client.compat.GlGui;
import com.haloclient.client.config.ConfigManager;
import com.haloclient.client.gui.click.ClickGUI;
import com.haloclient.client.gui.click.HttpNotificationManager;
import com.haloclient.client.gui.click.MusicDisplayOverlay;
import com.haloclient.client.gui.click.SpotifyManager;
import com.haloclient.client.gui.click.WindowsMediaManager;
import com.haloclient.client.module.Module;
import com.haloclient.client.module.ModuleManager;
import com.haloclient.client.util.FrameClock;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

/** The part of the mod that is the same on Fabric, Forge and NeoForge. Each loader has its own small entry class. */
public final class HaloClient {

    public static final String MOD_ID = "musicdisplay";
    public static final KeyMapping OPEN_MENU = new KeyMapping("key.halo.clickgui", GLFW.GLFW_KEY_RIGHT_SHIFT, "key.category.halo.halo");

    /** Null until {@link #init}. */
    public static HaloClient INSTANCE;

    /** Without the Minecraft part: "2.7.0+1.21.4" is "2.7.0". */
    public final String version;
    private final ModuleManager moduleManager = new ModuleManager();

    private HaloClient(String version) {
        this.version = version.contains("+") ? version.substring(0, version.indexOf('+')) : version;
    }

    public static void init(String version) {
        HaloClient client = new HaloClient(version);
        INSTANCE = client;
        ConfigManager.load(client.moduleManager);
        SpotifyManager.getInstance().load();
        SpotifyManager.getInstance().startPolling();
        // The Windows media bridge only runs while "Windows" is the selected music source
        WindowsMediaManager.getInstance().syncWithSource(MusicDisplayOverlay.getMusicSource());
    }

    /** At the end of every client tick. */
    public static void tick(Minecraft mc) {
        if (INSTANCE == null) return;
        ConfigManager.tick(INSTANCE.moduleManager);
        while (OPEN_MENU.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new ClickGUI());
            }
        }
    }

    public static void stopping() {
        if (INSTANCE == null) return;
        try {
            ConfigManager.save(INSTANCE.moduleManager);
        } catch (Throwable ignored) {}
        try {
            SpotifyManager.getInstance().cleanOldArtworkCache();
        } catch (Throwable ignored) {}
        try {
            WindowsMediaManager.getInstance().stop();
        } catch (Throwable ignored) {}
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    /** After Minecraft drew its own HUD. */
    public static void renderHud() {
        Minecraft mc = Minecraft.getInstance();
        if (INSTANCE == null || mc.options.hideGui) return;
        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        FrameClock.update();
        INSTANCE.moduleManager.getModules().stream().filter(Module::isEnabled).forEach(m -> m.onRender(graphics));
        HttpNotificationManager.render(graphics);
        GlGui.flush(graphics);
    }
}
