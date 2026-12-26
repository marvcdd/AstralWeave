package com.astralweave.wood;

import com.astralweave.AstralWeave;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Self-contained registration for the Starwood wood family (version 2.0.0).
 *
 * <p>The only entry point needed by the mod constructor is
 * {@link #register(IEventBus)}. All block, item, creative-tab and vanilla
 * sign block-entity hooks are installed there.</p>
 */
public final class StarwoodContent {
    public static final String MOD_ID = AstralWeave.MODID;
    public static final String NAMESPACE = MOD_ID;

    private StarwoodContent() {
    }

    /**
     * Registers the Starwood wood type before any block that references it is created.
     * Neither registration touches a registry immediately; both are deferred until the
     * appropriate registry event.
     */
    public static final BlockSetType STARWOOD_BLOCK_SET = BlockSetType.register(new BlockSetType("starwood"));
    public static final WoodType STARWOOD_WOOD_TYPE = WoodType.register(new WoodType("starwood", STARWOOD_BLOCK_SET));

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // ---------------------------------------------------------------------
    // Blocks (declaration order is also registration order).
    // ---------------------------------------------------------------------
    public static final DeferredBlock<RotatedPillarBlock> STARWOOD_LOG = BLOCKS.registerBlock(
            "starwood_log", RotatedPillarBlock::new, () -> wood(2.0F, 3.0F, MapColor.COLOR_PURPLE));
    public static final DeferredBlock<RotatedPillarBlock> STARWOOD_WOOD = BLOCKS.registerBlock(
            "starwood_wood", RotatedPillarBlock::new, () -> wood(2.0F, 3.0F, MapColor.COLOR_PURPLE));
    public static final DeferredBlock<RotatedPillarBlock> STARWOOD_STRIPPED_LOG = BLOCKS.registerBlock(
            "starwood_stripped_log", RotatedPillarBlock::new, () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE));
    public static final DeferredBlock<RotatedPillarBlock> STARWOOD_STRIPPED_WOOD = BLOCKS.registerBlock(
            "starwood_stripped_wood", RotatedPillarBlock::new, () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE));
    public static final DeferredBlock<Block> STARWOOD_PLANKS = BLOCKS.registerSimpleBlock(
            "starwood_planks", () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE));

    public static final DeferredBlock<TintedParticleLeavesBlock> STARWOOD_LEAVES = BLOCKS.registerBlock(
            "starwood_leaves", props -> new TintedParticleLeavesBlock(0.01F, props),
            StarwoodContent::leavesProperties);

    public static final DeferredBlock<StarwoodSaplingBlock> STARWOOD_SAPLING = BLOCKS.registerBlock(
            "starwood_sapling", StarwoodSaplingBlock::new, StarwoodContent::saplingProperties);

    public static final DeferredBlock<StairBlock> STARWOOD_STAIRS = BLOCKS.registerBlock(
            "starwood_stairs",
            props -> new StairBlock(STARWOOD_PLANKS.get().defaultBlockState(), props),
            () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE));
    public static final DeferredBlock<SlabBlock> STARWOOD_SLAB = BLOCKS.registerBlock(
            "starwood_slab", SlabBlock::new, () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE));
    public static final DeferredBlock<FenceBlock> STARWOOD_FENCE = BLOCKS.registerBlock(
            "starwood_fence", FenceBlock::new,
            () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE).forceSolidOn());
    public static final DeferredBlock<FenceGateBlock> STARWOOD_FENCE_GATE = BLOCKS.registerBlock(
            "starwood_fence_gate", props -> new FenceGateBlock(STARWOOD_WOOD_TYPE, props),
            () -> wood(2.0F, 3.0F, MapColor.COLOR_BLUE).forceSolidOn());
    public static final DeferredBlock<DoorBlock> STARWOOD_DOOR = BLOCKS.registerBlock(
            "starwood_door", props -> new DoorBlock(STARWOOD_BLOCK_SET, props),
            () -> wood(3.0F, 3.0F, MapColor.COLOR_BLUE).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<TrapDoorBlock> STARWOOD_TRAPDOOR = BLOCKS.registerBlock(
            "starwood_trapdoor", props -> new TrapDoorBlock(STARWOOD_BLOCK_SET, props),
            () -> wood(3.0F, 3.0F, MapColor.COLOR_BLUE).noOcclusion());
    public static final DeferredBlock<PressurePlateBlock> STARWOOD_PRESSURE_PLATE = BLOCKS.registerBlock(
            "starwood_pressure_plate", props -> new PressurePlateBlock(STARWOOD_BLOCK_SET, props),
            () -> wood(0.5F, 0.5F, MapColor.COLOR_BLUE).forceSolidOn().noCollision()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<ButtonBlock> STARWOOD_BUTTON = BLOCKS.registerBlock(
            "starwood_button", props -> new ButtonBlock(STARWOOD_BLOCK_SET, 30, props),
            () -> wood(0.5F, 0.5F, MapColor.COLOR_BLUE).noCollision().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<StandingSignBlock> STARWOOD_SIGN = BLOCKS.registerBlock(
            "starwood_sign", props -> new StandingSignBlock(STARWOOD_WOOD_TYPE, props),
            () -> wood(1.0F, 1.0F, MapColor.COLOR_BLUE).forceSolidOn().noCollision());
    public static final DeferredBlock<WallSignBlock> STARWOOD_WALL_SIGN = BLOCKS.registerBlock(
            "starwood_wall_sign", props -> new WallSignBlock(STARWOOD_WOOD_TYPE, props),
            () -> wood(1.0F, 1.0F, MapColor.COLOR_BLUE).forceSolidOn().noCollision());

    // ---------------------------------------------------------------------
    // Block items. Every registered block gets its own item, including the
    // wall sign; the sign/door items use their required special item classes.
    // ---------------------------------------------------------------------
    public static final DeferredItem<BlockItem> STARWOOD_LOG_ITEM = simpleBlockItem("starwood_log", STARWOOD_LOG);
    public static final DeferredItem<BlockItem> STARWOOD_WOOD_ITEM = simpleBlockItem("starwood_wood", STARWOOD_WOOD);
    public static final DeferredItem<BlockItem> STARWOOD_STRIPPED_LOG_ITEM =
            simpleBlockItem("starwood_stripped_log", STARWOOD_STRIPPED_LOG);
    public static final DeferredItem<BlockItem> STARWOOD_STRIPPED_WOOD_ITEM =
            simpleBlockItem("starwood_stripped_wood", STARWOOD_STRIPPED_WOOD);
    public static final DeferredItem<BlockItem> STARWOOD_PLANKS_ITEM = simpleBlockItem("starwood_planks", STARWOOD_PLANKS);
    public static final DeferredItem<BlockItem> STARWOOD_LEAVES_ITEM = simpleBlockItem("starwood_leaves", STARWOOD_LEAVES);
    public static final DeferredItem<BlockItem> STARWOOD_SAPLING_ITEM = simpleBlockItem("starwood_sapling", STARWOOD_SAPLING);
    public static final DeferredItem<BlockItem> STARWOOD_STAIRS_ITEM = simpleBlockItem("starwood_stairs", STARWOOD_STAIRS);
    public static final DeferredItem<BlockItem> STARWOOD_SLAB_ITEM = simpleBlockItem("starwood_slab", STARWOOD_SLAB);
    public static final DeferredItem<BlockItem> STARWOOD_FENCE_ITEM = simpleBlockItem("starwood_fence", STARWOOD_FENCE);
    public static final DeferredItem<BlockItem> STARWOOD_FENCE_GATE_ITEM =
            simpleBlockItem("starwood_fence_gate", STARWOOD_FENCE_GATE);

    public static final DeferredItem<DoubleHighBlockItem> STARWOOD_DOOR_ITEM = ITEMS.registerItem(
            "starwood_door", props -> new DoubleHighBlockItem(STARWOOD_DOOR.get(), props));
    public static final DeferredItem<BlockItem> STARWOOD_TRAPDOOR_ITEM =
            simpleBlockItem("starwood_trapdoor", STARWOOD_TRAPDOOR);
    public static final DeferredItem<BlockItem> STARWOOD_PRESSURE_PLATE_ITEM =
            simpleBlockItem("starwood_pressure_plate", STARWOOD_PRESSURE_PLATE);
    public static final DeferredItem<BlockItem> STARWOOD_BUTTON_ITEM = simpleBlockItem("starwood_button", STARWOOD_BUTTON);

    public static final DeferredItem<SignItem> STARWOOD_SIGN_ITEM = ITEMS.registerItem(
            "starwood_sign",
            props -> new SignItem(STARWOOD_SIGN.get(), STARWOOD_WALL_SIGN.get(), props),
            props -> props.stacksTo(16));
    public static final DeferredItem<BlockItem> STARWOOD_WALL_SIGN_ITEM =
            simpleBlockItem("starwood_wall_sign", STARWOOD_WALL_SIGN);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> STARWOOD_TAB = CREATIVE_TABS.register(
            "starwood", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.astralweave.starwood"))
                    .icon(() -> STARWOOD_PLANKS_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(STARWOOD_LOG_ITEM.get());
                        output.accept(STARWOOD_WOOD_ITEM.get());
                        output.accept(STARWOOD_STRIPPED_LOG_ITEM.get());
                        output.accept(STARWOOD_STRIPPED_WOOD_ITEM.get());
                        output.accept(STARWOOD_PLANKS_ITEM.get());
                        output.accept(STARWOOD_STAIRS_ITEM.get());
                        output.accept(STARWOOD_SLAB_ITEM.get());
                        output.accept(STARWOOD_FENCE_ITEM.get());
                        output.accept(STARWOOD_FENCE_GATE_ITEM.get());
                        output.accept(STARWOOD_DOOR_ITEM.get());
                        output.accept(STARWOOD_TRAPDOOR_ITEM.get());
                        output.accept(STARWOOD_PRESSURE_PLATE_ITEM.get());
                        output.accept(STARWOOD_BUTTON_ITEM.get());
                        output.accept(STARWOOD_SIGN_ITEM.get());
                        output.accept(STARWOOD_WALL_SIGN_ITEM.get());
                        output.accept(STARWOOD_LEAVES_ITEM.get());
                        output.accept(STARWOOD_SAPLING_ITEM.get());
                    })
                    .build());

    /**
     * Single registration entry point for the main mod constructor.
     */
    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(StarwoodContent::onBlockEntityTypeAddBlocks);
        if (FMLEnvironment.getDist().isClient()) {
            StarwoodClientSetup.register(modEventBus);
        }
    }

    /**
     * Standing and wall signs both use vanilla's sign block entity. NeoForge
     * requires our blocks to be added to the vanilla SIGN block-entity type
     * through this event; no custom block-entity type is necessary.
     */
    private static void onBlockEntityTypeAddBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.SIGN, STARWOOD_SIGN.get(), STARWOOD_WALL_SIGN.get());
    }

    private static <T extends Block> DeferredItem<BlockItem> simpleBlockItem(
            String name, DeferredBlock<? extends T> block) {
        return ITEMS.registerSimpleBlockItem(name, block);
    }

    private static BlockBehaviour.Properties wood(float destroyTime, float explosionResistance, MapColor mapColor) {
        return BlockBehaviour.Properties.of()
                .mapColor(mapColor)
                .instrument(NoteBlockInstrument.BASS)
                .strength(destroyTime, explosionResistance)
                .sound(SoundType.WOOD)
                .ignitedByLava();
    }

    private static BlockBehaviour.Properties leavesProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .strength(0.2F)
                .randomTicks()
                .sound(SoundType.GRASS)
                .noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties saplingProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.PLANT)
                .noCollision()
                .randomTicks()
                .instabreak()
                .sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY);
    }
}
