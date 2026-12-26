package com.astralweave.client.entity;

import com.astralweave.AstralWeave;
import com.astralweave.bestiary.BestiaryContent;
import com.astralweave.bestiary.ConstellationSpecies;
import com.astralweave.projection.Blueprint;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only renderer discovery for the bestiary and multiblock projections. NeoForge loads this
 * subscriber automatically on the client; nothing here is classloaded on a dedicated server.
 */
@EventBusSubscriber(modid = AstralWeave.MODID, value = Dist.CLIENT)
public final class BestiaryClient {
    private BestiaryClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (ConstellationSpecies species : ConstellationSpecies.values()) {
            event.registerEntityRenderer(BestiaryContent.type(species), BestiaryMobRenderer::new);
        }
        event.registerEntityRenderer(BestiaryContent.GRAVE_ECHO.get(), GraveEchoRenderer::new);
        for (Blueprint blueprint : Blueprint.values()) {
            event.registerEntityRenderer(BestiaryContent.hologramType(blueprint), MultiblockProjectionRenderer::new);
        }
    }
}
