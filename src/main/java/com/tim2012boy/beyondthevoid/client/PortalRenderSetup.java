package com.tim2012boy.beyondthevoid.client;

import com.tim2012boy.beyondthevoid.registry.ModBlocks;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Registers the portal as translucent so its animated texture reads as an energy gate. */
@Mod.EventBusSubscriber(
    modid = "beyondthevoid",
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT
)
public final class PortalRenderSetup {
    private PortalRenderSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.VOID_PORTAL.get(), RenderType.translucent())
        );
    }
}
