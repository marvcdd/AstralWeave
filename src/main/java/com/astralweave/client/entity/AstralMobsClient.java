package com.astralweave.client.entity;

import com.astralweave.AstralWeave;
import com.astralweave.entity.AstralMobs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only renderer registration. NeoForge discovers this subscriber automatically on the client;
 * the class and its renderer types are never loaded on a dedicated server.
 */
@EventBusSubscriber(modid = AstralWeave.MODID, value = Dist.CLIENT)
public final class AstralMobsClient {
    private AstralMobsClient() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AstralMobs.ASTRAL_WRAITH.get(), AstralWraithRenderer::new);
        event.registerEntityRenderer(AstralMobs.STAR_CRYSTAL_GOLEM.get(), StarCrystalGolemRenderer::new);
    }
}
