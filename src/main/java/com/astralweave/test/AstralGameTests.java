package com.astralweave.test;

import com.astralweave.AstralWeave;
import com.astralweave.block.AstralCondenserBlock;
import com.astralweave.block.entity.AstralCondenserBlockEntity;
import com.astralweave.recipe.AstralCondensingInput;
import com.astralweave.recipe.AstralCondensingRecipe;
import com.astralweave.registry.ModBlocks;
import com.astralweave.registry.ModItems;
import com.astralweave.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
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

        helper.succeed();
    }
}
