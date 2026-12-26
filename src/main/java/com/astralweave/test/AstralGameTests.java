package com.astralweave.test;

import com.astralweave.AstralWeave;
import com.astralweave.block.AstralCondenserBlock;
import com.astralweave.block.entity.AstralCondenserBlockEntity;
import com.astralweave.recipe.AstralCondensingInput;
import com.astralweave.recipe.AstralCondensingRecipe;
import com.astralweave.registry.ModBlocks;
import com.astralweave.registry.ModItems;
import com.astralweave.registry.ModRecipes;
import com.astralweave.block.entity.CelestialCoreBlockEntity;
import com.astralweave.combat.ExpeditionWeapons;
import com.astralweave.entity.AstralMobs;
import com.astralweave.entity.AstralWraith;
import com.astralweave.entity.StarCrystalGolem;
import com.astralweave.registry.ModDimensions;
import com.astralweave.registry.ModExpeditionBlocks;
import com.astralweave.registry.ModExpeditionItems;
import com.astralweave.wood.StarwoodContent;
import com.astralweave.bestiary.BestiaryContent;
import com.astralweave.bestiary.ConstellationMob;
import com.astralweave.bestiary.ConstellationSpecies;
import com.astralweave.bestiary.GraveEcho;
import com.astralweave.projection.Blueprint;
import com.astralweave.projection.BlueprintProjectorItem;
import com.astralweave.projection.MultiblockHologram;
import com.astralweave.projection.MultiblockProjection;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Runtime checks executed by {@code gradlew runGameTestServer}.
 *
 * <p>NeoForge for Minecraft 26.1 registers game tests through
 * {@link RegisterGameTestsEvent} instead of the old annotation-based
 * {@code @GameTest} holder. The tests below use the vanilla empty structure
 * and build their setup directly in code.</p>
 *
 * <p>Game tests are also synchronized from an integrated development server
 * to its client. That makes the test instance's {@linkplain #codec() codec}
 * part of the network-facing registry data, so our instances use a real,
 * registered MapCodec instead of a unit codec capturing a server-side
 * object.</p>
 */
public final class AstralGameTests {
    /** Registered as {@code astralweave:astral} in the test instance type registry. */
    public static final DeferredRegister<MapCodec<? extends GameTestInstance>> TEST_INSTANCE_TYPES =
            DeferredRegister.create(Registries.TEST_INSTANCE_TYPE, AstralWeave.MODID);

    static {
        TEST_INSTANCE_TYPES.register("astral", () -> AstralTestInstance.CODEC);
    }

    private static final Identifier ENVIRONMENT_ID = id("default");
    private static final Identifier EMPTY_STRUCTURE = Identifier.withDefaultNamespace("empty");
    private static final int TEST_TICKS = 190;

    private static final String CONDENSER_CRAFTS = "astral_condenser_crafts_astral_ingot";
    private static final String CAPPED_REFUEL = "astral_condenser_capped_refuel";
    private static final String RECIPES_MATCH = "recipes_match_expected_results";
    private static final String CELESTIAL_MATRIX = "celestial_matrix_formation";
    private static final String ASTRAL_REALM_WORLDGEN = "astral_realm_worldgen_loaded";
    private static final String ASTRAL_MOBS_SPAWN = "astral_mobs_spawn_with_attributes";
    private static final String STARWOOD_GROWTH = "starwood_sapling_grows";
    private static final String STARWOOD_STRIPPING = "starwood_axe_stripping_datamap";
    private static final String CONSTELLATION_BESTIARY = "constellation_bestiary_roster_and_attributes";
    private static final String PROJECTION_BLUEPRINTS = "projection_blueprints_and_complete_scan";

    private AstralGameTests() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(AstralWeave.MODID, path);
    }

    /**
     * Called from the mod constructor on the mod event bus.
     */
    public static void registerGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment =
                event.registerEnvironment(ENVIRONMENT_ID, new TestEnvironmentDefinition.AllOf());

        event.registerTest(id(CONDENSER_CRAFTS),
                new AstralTestInstance(CONDENSER_CRAFTS, testData(environment, 210)));
        event.registerTest(id(CAPPED_REFUEL),
                new AstralTestInstance(CAPPED_REFUEL, testData(environment, 20)));
        event.registerTest(id(RECIPES_MATCH),
                new AstralTestInstance(RECIPES_MATCH, testData(environment, 20)));
        event.registerTest(id(CELESTIAL_MATRIX),
                new AstralTestInstance(CELESTIAL_MATRIX, testData(environment, 40)));
        event.registerTest(id(ASTRAL_REALM_WORLDGEN),
                new AstralTestInstance(ASTRAL_REALM_WORLDGEN, testData(environment, 20)));
        event.registerTest(id(ASTRAL_MOBS_SPAWN),
                new AstralTestInstance(ASTRAL_MOBS_SPAWN, testData(environment, 20)));
        event.registerTest(id(STARWOOD_GROWTH),
                new AstralTestInstance(STARWOOD_GROWTH, testData(environment, 20)));
        event.registerTest(id(STARWOOD_STRIPPING),
                new AstralTestInstance(STARWOOD_STRIPPING, testData(environment, 20)));
        event.registerTest(id(CONSTELLATION_BESTIARY),
                new AstralTestInstance(CONSTELLATION_BESTIARY, testData(environment, 20)));
        event.registerTest(id(PROJECTION_BLUEPRINTS),
                new AstralTestInstance(PROJECTION_BLUEPRINTS, testData(environment, 20)));
    }

    private static TestData<Holder<TestEnvironmentDefinition<?>>> testData(
            Holder<TestEnvironmentDefinition<?>> environment, int maxTicks) {
        return new TestData<>(environment, EMPTY_STRUCTURE, maxTicks, 0, true);
    }

    /**
     * A codec-backed test instance. The only variable part is the test name;
     * all three checks share the same structure and environment. This keeps
     * the encoded registry entry small and, importantly, decodable on both
     * sides of a development client/server connection.
     */
    public static final class AstralTestInstance extends GameTestInstance {
        public static final MapCodec<AstralTestInstance> CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.STRING.fieldOf("test").forGetter(AstralTestInstance::testName),
                        TestData.CODEC.forGetter(AstralTestInstance::testData)
                ).apply(instance, AstralTestInstance::new));

        private final String testName;

        public AstralTestInstance(String testName, TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
            this.testName = testName;
        }

        public String testName() {
            return this.testName;
        }

        private TestData<Holder<TestEnvironmentDefinition<?>>> testData() {
            return this.info();
        }

        @Override
        public MapCodec<? extends GameTestInstance> codec() {
            return CODEC;
        }

        @Override
        protected MutableComponent typeDescription() {
            return Component.translatable("test_instance.astralweave.astral");
        }

        @Override
        public void run(GameTestHelper helper) {
            switch (this.testName) {
                case CONDENSER_CRAFTS -> runCondenserCrafts(helper);
                case CAPPED_REFUEL -> runCappedRefuel(helper);
                case RECIPES_MATCH -> runRecipeLoading(helper);
                case CELESTIAL_MATRIX -> runCelestialMatrix(helper);
                case ASTRAL_REALM_WORLDGEN -> runAstralRealmWorldgenLoaded(helper);
            case ASTRAL_MOBS_SPAWN -> runAstralMobsSpawn(helper);
            case STARWOOD_GROWTH -> runStarwoodGrowth(helper);
            case STARWOOD_STRIPPING -> runStarwoodStripping(helper);
            case CONSTELLATION_BESTIARY -> runConstellationBestiary(helper);
            case PROJECTION_BLUEPRINTS -> runProjectionBlueprints(helper);
            default -> helper.fail(Component.literal("Unknown Astral Weave game test: " + this.testName));
            }
        }
    }

    /**
     * Places a condenser, feeds it one complete ingot recipe plus one astral
     * fragment as fuel, and checks the result after the 160-tick process.
     */
    private static void runCondenserCrafts(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO;
        helper.setBlock(pos, ModBlocks.ASTRAL_CONDENSER.get().defaultBlockState()
                .setValue(AstralCondenserBlock.FACING, Direction.NORTH));
        AstralCondenserBlockEntity condenser = helper.getBlockEntity(pos, AstralCondenserBlockEntity.class);
        condenser.setItem(AstralCondenserBlockEntity.INPUT_A_SLOT,
                new ItemStack(ModItems.ASTRAL_FRAGMENT.get(), 2));
        condenser.setItem(AstralCondenserBlockEntity.INPUT_B_SLOT,
                new ItemStack(Items.AMETHYST_SHARD, 1));
        condenser.setItem(AstralCondenserBlockEntity.FUEL_SLOT,
                new ItemStack(ModItems.ASTRAL_FRAGMENT.get(), 1));
        condenser.setChanged();

        // The recipe takes 160 ticks. Leave a generous margin, then inspect
        // the persisted state before the test instance times out.
        helper.runAfterDelay(TEST_TICKS, () -> {
            ItemStack output = condenser.getItem(AstralCondenserBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(output.is(ModItems.ASTRAL_INGOT.get()),
                    "Astral condenser did not produce an astral ingot");
            helper.assertValueEqual(output.getCount(), 1, "astral ingot output count");
            helper.assertTrue(condenser.getItem(AstralCondenserBlockEntity.INPUT_A_SLOT).isEmpty(),
                    "Primary ingredient should be consumed");
            helper.assertTrue(condenser.getItem(AstralCondenserBlockEntity.INPUT_B_SLOT).isEmpty(),
                    "Secondary ingredient should be consumed");
            helper.assertTrue(condenser.getItem(AstralCondenserBlockEntity.FUEL_SLOT).isEmpty(),
                    "Fragment fuel should be consumed");
            // One fragment supplies 240 starlight; the recipe costs 120.
            helper.assertValueEqual(condenser.getEnergy(), 120, "remaining starlight");
            helper.assertFalse(helper.getBlockState(pos).getValue(AstralCondenserBlock.LIT),
                    "Condenser should switch its light off once idle");
            helper.succeed();
        });
    }

    /** Builds the complete 50x50 matrix, removes one tile, then repairs it. */
    private static void runCelestialMatrix(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = new BlockPos(1000, 4, 1000);
        helper.setBlock(base, ModExpeditionBlocks.CELESTIAL_CORE.get());
        CelestialCoreBlockEntity core = helper.getBlockEntity(base, CelestialCoreBlockEntity.class);
        core.refresh(level);
        helper.assertFalse(core.isFormed(), "A lone core must not form the matrix");
        helper.assertValueEqual(core.getPlacedCount(), 1, "placed tiles before construction");
        var tile = ModExpeditionBlocks.CELESTIAL_TILE.get().defaultBlockState();
        for (int dx = CelestialCoreBlockEntity.MIN_OFFSET; dx <= CelestialCoreBlockEntity.MAX_OFFSET; dx++) {
            for (int dz = CelestialCoreBlockEntity.MIN_OFFSET; dz <= CelestialCoreBlockEntity.MAX_OFFSET; dz++) {
                if (dx != 0 || dz != 0) {
                    helper.setBlock(base.offset(dx, 0, dz), tile);
                }
            }
        }
        core.refresh(level);
        helper.assertTrue(core.isFormed(), "All 2499 tiles should activate the 50x50 matrix");
        helper.assertValueEqual(core.getPlacedCount(), CelestialCoreBlockEntity.TOTAL_BLOCKS, "complete matrix count");
        helper.assertValueEqual(core.getMissingCount(), 0, "complete matrix missing count");
        BlockPos absoluteBase = helper.absolutePos(base);
        helper.assertTrue(helper.getBlockState(base).getValue(com.astralweave.block.CelestialCoreBlock.LIT),
                "A completed matrix should light the core");
        helper.assertValueEqual(helper.getBlockState(base).getAnalogOutputSignal(level, absoluteBase, Direction.NORTH),
                15, "complete matrix comparator output");
        BlockPos broken = base.offset(10, 0, -7);
        helper.setBlock(broken, net.minecraft.world.level.block.Blocks.STONE);
        core.refresh(level);
        helper.assertFalse(core.isFormed(), "Removing one tile must deactivate the matrix");
        helper.assertValueEqual(core.getMissingCount(), 1, "missing count after removing one tile");
        helper.assertTrue(core.findMissing(level, 1).getFirst().equals(helper.absolutePos(broken)),
                "Site report should locate the removed tile");
        helper.setBlock(broken, tile);
        core.refresh(level);
        helper.assertTrue(core.isFormed(), "Replacing the missing tile should restore the matrix");
        helper.succeed();
    }

    private static void runAstralRealmWorldgenLoaded(GameTestHelper helper) {
        // GameTestServer deliberately bakes an empty level-stem list and only
        // creates the Overworld. Check the generated datapack registries here;
        // a normal server/client startup test covers the live dimension.
        var registries = helper.getLevel().getServer().registryAccess();
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.containsKey(Identifier.fromNamespaceAndPath(AstralWeave.MODID, "astral_grove")),
                "The astral_grove biome must be registered");
        helper.assertTrue(biomes.containsKey(Identifier.fromNamespaceAndPath(AstralWeave.MODID, "starlight_meadow")),
                "The starlight_meadow biome must be registered");
        var noiseSettings = registries.lookupOrThrow(Registries.NOISE_SETTINGS);
        helper.assertTrue(noiseSettings.containsKey(Identifier.fromNamespaceAndPath(AstralWeave.MODID, "astral_realm")),
                "The Astral Realm noise settings must be registered");
        var placedFeatures = registries.lookupOrThrow(Registries.PLACED_FEATURE);
        helper.assertTrue(placedFeatures.containsKey(Identifier.fromNamespaceAndPath(AstralWeave.MODID, "astral_realm_trees_grove")),
                "The grove starwood feature must be registered");
        helper.succeed();
    }

    /**
     * Spawns both new monsters with their AI disabled and checks the attributes
     * supplied by EntityAttributeCreationEvent. A missing attribute map makes
     * spawn(...) fail before these assertions can run.
     */
    private static void runAstralMobsSpawn(GameTestHelper helper) {
        AstralWraith wraith = helper.spawnWithNoFreeWill(AstralMobs.ASTRAL_WRAITH.get(), new BlockPos(4, 5, 4));
        StarCrystalGolem golem = helper.spawnWithNoFreeWill(AstralMobs.STAR_CRYSTAL_GOLEM.get(), new BlockPos(8, 5, 8));
        helper.assertTrue(wraith instanceof Enemy && wraith.isNoGravity(),
                "Astral Wraith must be a weightless hostile monster");
        helper.assertTrue(golem instanceof Enemy, "Star Crystal Golem must be a hostile monster");
        helper.assertValueEqual(wraith.getAttributeValue(Attributes.MAX_HEALTH), 24.0, "wraith max health");
        helper.assertValueEqual(wraith.getAttributeValue(Attributes.ATTACK_DAMAGE), 4.0, "wraith attack damage");
        helper.assertValueEqual(golem.getAttributeValue(Attributes.MAX_HEALTH), 80.0, "golem max health");
        helper.assertValueEqual(golem.getAttributeValue(Attributes.ARMOR), 8.0, "golem armor");
        helper.assertTrue(AstralMobs.ASTRAL_WRAITH_SPAWN_EGG.get() != null
                        && AstralMobs.STAR_CRYSTAL_GOLEM_SPAWN_EGG.get() != null,
                "Both spawn eggs should be registered");
        helper.succeed();
    }

    /**
     * Exercises the custom sapling grower through both growth stages. The first
     * call advances the sapling from stage 0 to 1; the second builds the trunk
     * and star-shaped canopy. This also confirms that the log and leaf block
     * state definitions are usable without a configured tree feature.
     */
    private static void runStarwoodGrowth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos soil = new BlockPos(4, 3, 4);
        helper.setBlock(soil, Blocks.DIRT);
        BlockPos sapling = soil.above();
        helper.setBlock(sapling, StarwoodContent.STARWOOD_SAPLING.get());
        BlockPos absoluteSapling = helper.absolutePos(sapling);
        var grower = StarwoodContent.STARWOOD_SAPLING.get();
        grower.advanceTree(level, absoluteSapling, helper.getBlockState(sapling), level.getRandom());
        helper.assertTrue(helper.getBlockState(sapling).is(grower), "First growth stage should keep the sapling");
        grower.advanceTree(level, absoluteSapling, helper.getBlockState(sapling), level.getRandom());
        helper.assertTrue(helper.getBlockState(sapling).is(StarwoodContent.STARWOOD_LOG.get()),
                "Mature starwood should replace the sapling with a log");
        int minY = absoluteSapling.getY() - 10;
        int maxY = absoluteSapling.getY() + 10;
        int logs = 0;
        int leaves = 0;
        for (BlockPos p : BlockPos.betweenClosed(absoluteSapling.getX() - 3, minY, absoluteSapling.getZ() - 3,
                absoluteSapling.getX() + 3, maxY, absoluteSapling.getZ() + 3)) {
            if (level.getBlockState(p).is(StarwoodContent.STARWOOD_LOG.get())) {
                logs++;
            } else if (level.getBlockState(p).is(StarwoodContent.STARWOOD_LEAVES.get())) {
                leaves++;
            }
        }
        helper.assertTrue(logs >= 4, "A grown starwood tree should have a trunk of at least four logs");
        helper.assertTrue(leaves >= 20, "A grown starwood tree should have a layered leaf canopy");
        helper.succeed();
    }

    /**
     * NeoForge 26.1 moved axe stripping from a static Java map to the synced
     * {@code neoforge:strippables} block data map. Exercise the same lookup
     * AxeItem performs so a missing JSON resource cannot silently leave
     * stripped logs unobtainable in survival.
     */
    private static void runStarwoodStripping(GameTestHelper helper) {
        var strippedLog = AxeItem.getAxeStrippingState(
                StarwoodContent.STARWOOD_LOG.get().defaultBlockState());
        var strippedWood = AxeItem.getAxeStrippingState(
                StarwoodContent.STARWOOD_WOOD.get().defaultBlockState());
        helper.assertTrue(strippedLog != null && strippedLog.is(StarwoodContent.STARWOOD_STRIPPED_LOG.get()),
                "Stripping a starwood log with an axe should produce a stripped log");
        helper.assertTrue(strippedWood != null && strippedWood.is(StarwoodContent.STARWOOD_STRIPPED_WOOD.get()),
                "Stripping starwood wood with an axe should produce stripped wood");
        helper.succeed();
    }

    /**
     * Spawns every catalogued species through its registered EntityType. This
     * catches missing attribute listeners, egg registrations or a species
     * accidentally sharing another species' type. Grave Echo is a summoned
     * combat helper, deliberately counted separately from the 24 catalogued
     * species.
     */
    private static void runConstellationBestiary(GameTestHelper helper) {
        ConstellationSpecies[] species = ConstellationSpecies.values();
        helper.assertValueEqual(species.length, 24, "independently designed constellation species");
        for (int i = 0; i < species.length; i++) {
            ConstellationSpecies current = species[i];
            var type = BestiaryContent.type(current);
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(id(current.id())),
                    "Constellation entity type must use its species id: " + current.id());
            helper.assertTrue(BuiltInRegistries.ITEM.getKey(BestiaryContent.spawnEgg(current).get())
                            .equals(id(current.id() + "_spawn_egg")),
                    "Spawn egg must exist for: " + current.id());
            ConstellationMob mob = helper.spawnWithNoFreeWill(type,
                    new BlockPos(1 + (i % 6) * 2, 2 + i / 12, 1 + (i / 6) * 2));
            helper.assertTrue(mob.getType() == type && mob instanceof Enemy,
                    "Species must spawn as its own hostile entity: " + current.id());
            helper.assertTrue(Math.abs(mob.getAttributeValue(Attributes.MAX_HEALTH) - current.maxHealth()) < 1.0E-4D,
                    "Max health attribute mismatch for: " + current.id());
            helper.assertTrue(Math.abs(mob.getAttributeValue(Attributes.ATTACK_DAMAGE) - current.attackDamage()) < 1.0E-4D,
                    "Attack attribute mismatch for: " + current.id());
            helper.assertTrue(Math.abs(mob.getAttributeValue(Attributes.ARMOR) - current.armor()) < 1.0E-4D,
                    "Armor attribute mismatch for: " + current.id());
            helper.assertTrue(Math.abs(mob.getAttributeValue(Attributes.MOVEMENT_SPEED) - current.movementSpeed()) < 1.0E-4D,
                    "Movement speed attribute mismatch for: " + current.id());
        }
        GraveEcho echo = helper.spawnWithNoFreeWill(BestiaryContent.GRAVE_ECHO.get(), new BlockPos(1, 6, 1));
        helper.assertTrue(echo instanceof Enemy
                        && BuiltInRegistries.ENTITY_TYPE.getKey(echo.getType()).equals(id("grave_echo")),
                "Grave Summoner's temporary helper must be registered as astralweave:grave_echo");
        helper.assertTrue(Math.abs(echo.getAttributeValue(Attributes.MAX_HEALTH) - 14.0D) < 1.0E-4D,
                "Grave echo max health");
        helper.assertTrue(Math.abs(echo.getAttributeValue(Attributes.ATTACK_DAMAGE) - 2.0D) < 1.0E-4D,
                "Grave echo attack damage");
        helper.succeed();
    }

    private static BlockState blueprintBlockState(String blockId) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.parse(blockId))
                .orElseThrow(() -> new IllegalStateException("Blueprint references unknown block: " + blockId))
                .defaultBlockState();
    }

    /**
     * Exercises all three real blueprint definitions against blocks in the
     * server level: empty footprint, fully built, one required block removed,
     * and repaired. Also creates each registered projection entity type.
     */
    private static void runProjectionBlueprints(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Blueprint[] blueprints = Blueprint.values();
        helper.assertValueEqual(blueprints.length, 3, "projection blueprints");
        int[] expectedBlocks = {81, 43, 21};
        for (int i = 0; i < blueprints.length; i++) {
            Blueprint blueprint = blueprints[i];
            var projector = BestiaryContent.projector(blueprint).get();
            helper.assertTrue(projector instanceof BlueprintProjectorItem item && item.getBlueprint() == blueprint,
                    "Projector item must expose its blueprint: " + blueprint.id());
            helper.assertValueEqual(blueprint.entries().size(), expectedBlocks[i],
                    "authored blueprint block count for " + blueprint.id());
            // GameTest helper positions are relative to this batch; the stateless projection
            // scanner and the spawned entity, however, operate in real ServerLevel coordinates.
            BlockPos anchor = new BlockPos(1300 + i * 16, 4, 1300).offset(blueprint.anchorX(), blueprint.anchorY(), blueprint.anchorZ());
            BlockPos absoluteAnchor = helper.absolutePos(anchor);
            var empty = MultiblockProjection.scan(level, absoluteAnchor, blueprint);
            helper.assertTrue(empty.placed() == 0 && empty.remaining() == expectedBlocks[i] && !empty.complete(),
                    "An empty footprint should miss every authored block: " + blueprint.id());
            for (Blueprint.Entry entry : blueprint.entries()) {
                helper.setBlock(blueprint.worldPos(anchor, entry), blueprintBlockState(entry.blockId()));
            }
            var complete = MultiblockProjection.scan(level, absoluteAnchor, blueprint);
            helper.assertTrue(complete.complete() && complete.placed() == expectedBlocks[i] && complete.remaining() == 0,
                    "A correctly built blueprint should scan as complete: " + blueprint.id());
            helper.assertTrue(Math.abs(complete.progress() - 1.0F) < 1.0E-5D,
                    "Completed projection progress must be 100%: " + blueprint.id());
            Blueprint.Entry removed = blueprint.entries().get(blueprint.entries().size() / 2);
            helper.setBlock(blueprint.worldPos(anchor, removed), Blocks.AIR.defaultBlockState());
            var incomplete = MultiblockProjection.scan(level, absoluteAnchor, blueprint);
            helper.assertTrue(incomplete.remaining() == 1 && incomplete.placed() == expectedBlocks[i] - 1
                            && incomplete.missing().getFirst().equals(removed),
                    "Removing one required block must report exactly that missing entry: " + blueprint.id());
            helper.setBlock(blueprint.worldPos(anchor, removed), blueprintBlockState(removed.blockId()));
            helper.assertTrue(MultiblockProjection.scan(level, absoluteAnchor, blueprint).complete(),
                    "Replacing the missing block should restore a complete scan: " + blueprint.id());
            MultiblockHologram hologram = BestiaryContent.createHologram(level, blueprint);
            helper.assertTrue(hologram.getBlueprint() == blueprint
                            && BuiltInRegistries.ENTITY_TYPE.getKey(hologram.getType()).equals(id(blueprint.hologramId())),
                    "Each blueprint needs its own registered hologram type: " + blueprint.id());
            hologram.snapTo(absoluteAnchor.getX() + 0.5D, absoluteAnchor.getY(), absoluteAnchor.getZ() + 0.5D, 0.0F, 0.0F);
            helper.assertTrue(level.addFreshEntity(hologram),
                    "The server should accept the anchored projection entity: " + blueprint.id());
        }
        helper.succeed();
    }

    /**
     * Regression test for capped refuelling: with 900 starlight stored and a
     * 240-starlight fragment, a request for 950 must still burn the fuel. The
     * surplus is clamped to 1000, but the request succeeds instead of stalling.
     */
    private static void runCappedRefuel(GameTestHelper helper) {
        BlockPos pos = BlockPos.ZERO;
        helper.setBlock(pos, ModBlocks.ASTRAL_CONDENSER.get());
        AstralCondenserBlockEntity condenser = helper.getBlockEntity(pos, AstralCondenserBlockEntity.class);
        condenser.set(AstralCondenserBlockEntity.DATA_ENERGY, 900);
        condenser.setItem(AstralCondenserBlockEntity.FUEL_SLOT,
                new ItemStack(ModItems.ASTRAL_FRAGMENT.get(), 1));

        helper.assertTrue(condenser.tryConsumeFuel(950),
                "A nearly full condenser must be able to burn fuel for a high-cost recipe");
        helper.assertValueEqual(condenser.getEnergy(), AstralCondenserBlockEntity.MAX_ENERGY,
                "starlight buffer should be capped");
        helper.assertTrue(condenser.getItem(AstralCondenserBlockEntity.FUEL_SLOT).isEmpty(),
                "Fuel stack should be consumed");
        BlockPos absolutePos = helper.absolutePos(pos);
        helper.assertValueEqual(
                helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), absolutePos, Direction.NORTH),
                15, "full starlight comparator signal");
        condenser.set(AstralCondenserBlockEntity.DATA_ENERGY, 0);
        helper.assertValueEqual(
                helper.getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), absolutePos, Direction.NORTH),
                0, "empty starlight comparator signal");
        helper.succeed();
    }

    /**
     * Confirms that the data-driven recipes were deserialized and indexed, and
     * that both the custom condenser recipe and ordinary crafting recipes match.
     */
    private static void runRecipeLoading(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        AstralCondensingInput condensingInput = new AstralCondensingInput(
                new ItemStack(ModItems.ASTRAL_FRAGMENT.get(), 2),
                new ItemStack(Items.AMETHYST_SHARD, 1));
        RecipeHolder<AstralCondensingRecipe> condensing = level.recipeAccess()
                .getRecipeFor(ModRecipes.ASTRAL_CONDENSING_TYPE.get(), condensingInput, level)
                .orElse(null);
        helper.assertTrue(condensing != null,
                "The astral condensing recipe was not loaded from datapack resources");
        helper.assertValueEqual(condensing.value().time(), 160, "condensing time");
        helper.assertValueEqual(condensing.value().starlight(), 120, "condensing starlight cost");
        helper.assertTrue(condensing.value().assemble(AstralCondensingInput.empty())
                        .is(ModItems.ASTRAL_INGOT.get()),
                "Condensing recipe should assemble an astral ingot");

        ItemStack ingot = new ItemStack(ModItems.ASTRAL_INGOT.get());
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack air = ItemStack.EMPTY;
        CraftingInput swordGrid = CraftingInput.of(3, 3, List.of(
                air, ingot.copy(), air,
                air, ingot.copy(), air,
                air, stick, air));
        var swordRecipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, swordGrid, level);
        helper.assertTrue(swordRecipe.isPresent(), "Astral sword crafting recipe did not match");
        helper.assertTrue(swordRecipe.get().value().assemble(swordGrid).is(ModItems.ASTRAL_SWORD.get()),
                "Astral sword crafting recipe returned the wrong item");

        ItemStack block = new ItemStack(ModBlocks.ASTRAL_INGOT_BLOCK.get().asItem());
        CraftingInput blockGrid = CraftingInput.of(3, 3, List.of(
                ingot.copy(), ingot.copy(), ingot.copy(),
                ingot.copy(), ingot.copy(), ingot.copy(),
                ingot.copy(), ingot.copy(), ingot.copy()));
        var blockRecipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, blockGrid, level);
        helper.assertTrue(blockRecipe.isPresent(), "Astral ingot block recipe did not match");
        helper.assertTrue(blockRecipe.get().value().assemble(blockGrid).is(block.getItem()),
                "Astral ingot block recipe returned the wrong item");

        SingleRecipeInput oreInput = new SingleRecipeInput(new ItemStack(ModBlocks.ASTRAL_ORE.get()));
        var smeltingRecipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, oreInput, level);
        helper.assertTrue(smeltingRecipe.isPresent(), "Astral ore smelting recipe did not match");
        helper.assertTrue(smeltingRecipe.get().value().assemble(oreInput).is(ModItems.ASTRAL_FRAGMENT.get()),
                "Smelting astral ore should return an astral fragment");

        ItemStack starCore = new ItemStack(ModExpeditionItems.STAR_CORE.get());
        CraftingInput hammerGrid = CraftingInput.of(3, 3, List.of(
                ingot.copy(), starCore.copy(), ingot.copy(),
                ingot.copy(), stick.copy(), ingot.copy(),
                air, stick.copy(), air));
        var hammerRecipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, hammerGrid, level);
        helper.assertTrue(hammerRecipe.isPresent(), "Starfall Warhammer crafting recipe did not match");
        helper.assertTrue(hammerRecipe.get().value().assemble(hammerGrid).is(ExpeditionWeapons.ASTRAL_WARHAMMER.get()),
                "Starfall Warhammer crafting recipe returned the wrong item");

        helper.succeed();
    }
}
