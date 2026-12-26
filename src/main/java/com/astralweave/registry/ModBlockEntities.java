package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.block.entity.AstralCondenserBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    private ModBlockEntities() {
    }

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AstralWeave.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AstralCondenserBlockEntity>> ASTRAL_CONDENSER =
            BLOCK_ENTITIES.register("astral_condenser",
                    () -> new BlockEntityType<>(AstralCondenserBlockEntity::new, ModBlocks.ASTRAL_CONDENSER.get()));
}
