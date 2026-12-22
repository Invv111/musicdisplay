package com.haloclient.client.neoforge;

import com.haloclient.client.HaloClient;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

@Mod(value = HaloClient.MOD_ID, dist = Dist.CLIENT)
public class MusicDisplayNeoForge {

    public MusicDisplayNeoForge(IEventBus modBus, ModContainer container) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(HaloClient.OPEN_MENU));
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> HaloClient.init(container.getModInfo().getVersion().toString())));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> HaloClient.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (RenderGuiEvent.Post e) -> HaloClient.renderHud());
        NeoForge.EVENT_BUS.addListener((GameShuttingDownEvent e) -> HaloClient.stopping());
    }
}
