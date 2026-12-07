package com.locoelectrics.client;

import com.locoelectrics.LocoElectrics;
import com.locoelectrics.content.motor.ModBlockEntities;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = LocoElectrics.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.WIRE_HOLDER.get(), WireHolderRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PANTOGRAPH.get(), PantographRenderer::new);
    }
}
