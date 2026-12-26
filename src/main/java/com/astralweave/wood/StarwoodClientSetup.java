package com.astralweave.wood;

import net.minecraft.client.renderer.Sheets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only companion for Starwood.
 *
 * <p>In 26.1 sign faces are sprites on the sign atlas.  Custom wood types must
 * enqueue their sprite with {@link Sheets#addWoodType} during client setup;
 * {@code StarwoodContent.register} only calls into this class on the client,
 * so a dedicated server never loads these client classes.</p>
 */
public final class StarwoodClientSetup {
    private StarwoodClientSetup() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(StarwoodClientSetup::onClientSetup);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        // Sheets.addWoodType is documented as not thread-safe.
        event.enqueueWork(() -> Sheets.addWoodType(StarwoodContent.STARWOOD_WOOD_TYPE));
    }
}
