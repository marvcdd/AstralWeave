package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.entity.AstralMobs;
import com.astralweave.bestiary.BestiaryContent;
import com.astralweave.bestiary.ConstellationSpecies;
import com.astralweave.projection.Blueprint;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModExpeditionTabs {
    private ModExpeditionTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AstralWeave.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXPEDITION =
            TABS.register("expedition", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.astralweave.expedition"))
                    .icon(() -> ModExpeditionItems.STAR_CORE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModExpeditionItems.STAR_CORE.get());
                        output.accept(ModExpeditionItems.CELESTIAL_TILE.get());
                        output.accept(ModExpeditionItems.CELESTIAL_CORE.get());
                        output.accept(ModExpeditionItems.CELESTIAL_BLUEPRINT.get());
                        output.accept(ModExpeditionItems.ASTRAL_GATE_KEY.get());
                        output.accept(ModExpeditionItems.ASTRAL_MOSS_BLOCK.get());
                        output.accept(AstralMobs.ASTRAL_WRAITH_SPAWN_EGG.get());
                        output.accept(AstralMobs.STAR_CRYSTAL_GOLEM_SPAWN_EGG.get());
                        for (ConstellationSpecies species : ConstellationSpecies.values()) {
                            output.accept(BestiaryContent.spawnEgg(species).get());
                        }
                        for (Blueprint blueprint : Blueprint.values()) {
                            output.accept(BestiaryContent.projector(blueprint).get());
                        }
                    })
                    .build());
}
