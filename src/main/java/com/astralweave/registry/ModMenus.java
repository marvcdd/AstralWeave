package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.menu.AstralCondenserMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    private ModMenus() {
    }

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AstralWeave.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<AstralCondenserMenu>> ASTRAL_CONDENSER =
            MENUS.register("astral_condenser",
                    () -> new MenuType<>(AstralCondenserMenu::new, FeatureFlags.DEFAULT_FLAGS));
}
