package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.block.entity.CelestialCoreBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModExpeditionBlockEntities {
    private ModExpeditionBlockEntities() {
    }

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AstralWeave.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CelestialCoreBlockEntity>> CELESTIAL_CORE =
            BLOCK_ENTITIES.register("celestial_core",
                    () -> new BlockEntityType<>(CelestialCoreBlockEntity::new, ModExpeditionBlocks.CELESTIAL_CORE.get()));
}
