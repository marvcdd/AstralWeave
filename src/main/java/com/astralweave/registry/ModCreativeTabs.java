package com.astralweave.registry;

import com.astralweave.AstralWeave;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    private ModCreativeTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AstralWeave.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ASTRAL_WEAVE =
            TABS.register("astral_weave", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.astralweave"))
                    .icon(() -> ModItems.ASTRAL_INGOT.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ASTRAL_ORE.get());
                        output.accept(ModItems.DEEPSLATE_ASTRAL_ORE.get());
                        output.accept(ModItems.ASTRAL_FRAGMENT.get());
                        output.accept(ModItems.ASTRAL_INGOT.get());
                        output.accept(ModItems.ASTRAL_INGOT_BLOCK.get());
                        output.accept(ModItems.ASTRAL_CONDENSER.get());
                        output.accept(ModItems.ASTRAL_PICKAXE.get());
                        output.accept(ModItems.ASTRAL_SWORD.get());
                        output.accept(ModItems.STAR_COMPASS.get());
                        output.accept(ModItems.ASTRAL_ELIXIR.get());
                    })
                    .build());
}
