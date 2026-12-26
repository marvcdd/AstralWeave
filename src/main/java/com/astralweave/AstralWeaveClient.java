package com.astralweave;

import com.astralweave.client.AstralCondenserScreen;
import com.astralweave.registry.ModMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client-only entry point. Never loaded on a dedicated server.
 */
@Mod(value = AstralWeave.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = AstralWeave.MODID, value = Dist.CLIENT)
public final class AstralWeaveClient {
    public AstralWeaveClient(ModContainer modContainer) {
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ASTRAL_CONDENSER.get(), AstralCondenserScreen::new);
    }
}
