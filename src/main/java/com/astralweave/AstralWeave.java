package com.astralweave;

import com.astralweave.registry.ModBlockEntities;
import com.astralweave.registry.ModBlocks;
import com.astralweave.registry.ModCreativeTabs;
import com.astralweave.registry.ModExpeditionBlockEntities;
import com.astralweave.registry.ModExpeditionBlocks;
import com.astralweave.registry.ModExpeditionItems;
import com.astralweave.registry.ModExpeditionTabs;
import com.astralweave.registry.ModItems;
import com.astralweave.registry.ModMenus;
import com.astralweave.registry.ModRecipes;
import com.astralweave.test.AstralGameTests;
import com.astralweave.bestiary.BestiaryContent;
import com.astralweave.combat.ExpeditionWeapons;
import com.astralweave.entity.AstralMobs;
import com.astralweave.wood.StarwoodContent;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Entry point of Astral Weave. All content is registered through DeferredRegisters
 * on the mod event bus; client-only screens live in {@link AstralWeaveClient}.
 */
@Mod(AstralWeave.MODID)
public final class AstralWeave {
    public static final String MODID = "astralweave";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AstralWeave(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModExpeditionBlocks.BLOCKS.register(modEventBus);
        ModExpeditionItems.ITEMS.register(modEventBus);
        ModExpeditionBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModExpeditionTabs.TABS.register(modEventBus);
        ExpeditionWeapons.register(modEventBus);
        AstralMobs.register(modEventBus);
        StarwoodContent.register(modEventBus);
        BestiaryContent.register(modEventBus);
        AstralGameTests.TEST_INSTANCE_TYPES.register(modEventBus);
        modEventBus.addListener(AstralGameTests::registerGameTests);
        LOGGER.info("Astral Weave is weaving its constellations");
    }
}
