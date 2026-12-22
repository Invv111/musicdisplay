package com.haloclient.client.forge;

import com.haloclient.client.HaloClient;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

final class ForgeClient {

    private ForgeClient() {
    }

    static void register() {
        String version = ModLoadingContext.get().getActiveContainer().getModInfo().getVersion().toString();
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(HaloClient.OPEN_MENU));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> HaloClient.init(version)));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END) {
                HaloClient.tick(Minecraft.getInstance());
            }
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderGuiEvent.Post e) -> HaloClient.renderHud());
        MinecraftForge.EVENT_BUS.addListener((GameShuttingDownEvent e) -> HaloClient.stopping());
    }
}
