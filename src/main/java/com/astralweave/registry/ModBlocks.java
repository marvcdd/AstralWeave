package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.block.AstralCondenserBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private ModBlocks() {
    }

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AstralWeave.MODID);

    public static final DeferredBlock<Block> ASTRAL_ORE = BLOCKS.registerSimpleBlock("astral_ore",
            properties -> properties.mapColor(MapColor.STONE).strength(3.0F, 3.0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> DEEPSLATE_ASTRAL_ORE = BLOCKS.registerSimpleBlock("deepslate_astral_ore",
            properties -> properties.mapColor(MapColor.DEEPSLATE).strength(4.5F, 3.0F)
                    .sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> ASTRAL_INGOT_BLOCK = BLOCKS.registerSimpleBlock("astral_ingot_block",
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops());

    public static final DeferredBlock<AstralCondenserBlock> ASTRAL_CONDENSER = BLOCKS.registerBlock(
            "astral_condenser", AstralCondenserBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(3.5F, 6.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(AstralCondenserBlock.LIT) ? 10 : 0));
}
