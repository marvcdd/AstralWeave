package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.block.CelestialCoreBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks used by the 2.0 expedition: the 50 x 50 celestial matrix and its main core. */
public final class ModExpeditionBlocks {
    private ModExpeditionBlocks() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralWeave.MODID);

    public static final DeferredBlock<Block> CELESTIAL_TILE = BLOCKS.registerSimpleBlock("celestial_tile",
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(4.0F, 1200.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> ASTRAL_MOSS_BLOCK = BLOCKS.registerSimpleBlock("astral_moss_block",
            properties -> properties.mapColor(MapColor.COLOR_CYAN).strength(0.6F, 1.0F)
                    .sound(SoundType.MOSS));

    public static final DeferredBlock<CelestialCoreBlock> CELESTIAL_CORE = BLOCKS.registerBlock(
            "celestial_core", CelestialCoreBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(6.0F, 1200.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().lightLevel(CelestialCoreBlock::lightLevel));
}
