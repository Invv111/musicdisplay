package com.haloclient.client.forge;

import com.haloclient.client.HaloClient;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(HaloClient.MOD_ID)
public class MusicDisplayForge {

    public MusicDisplayForge() {
        if (FMLEnvironment.dist.isClient()) { // does nothing on a server
            ForgeClient.register();
        }
    }
}
