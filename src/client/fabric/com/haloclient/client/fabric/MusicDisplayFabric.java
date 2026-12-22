package com.haloclient.client.fabric;

import com.haloclient.client.HaloClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;

public class MusicDisplayFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(HaloClient.OPEN_MENU);
        HaloClient.init(FabricLoader.getInstance().getModContainer(HaloClient.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString());
        ClientTickEvents.END_CLIENT_TICK.register(HaloClient::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> HaloClient.stopping());
    }
}
