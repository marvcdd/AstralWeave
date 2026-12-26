package com.astralweave.block.entity;

import com.astralweave.block.AstralCondenserBlock;
import com.astralweave.menu.AstralCondenserMenu;
import com.astralweave.recipe.AstralCondensingInput;
import com.astralweave.recipe.AstralCondensingRecipe;
import com.astralweave.registry.ModBlockEntities;
import com.astralweave.registry.ModItems;
import com.astralweave.registry.ModRecipes;
import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Machine logic for the Astral Condenser.
 *
 * <p>Slots: 0 = primary ingredient, 1 = secondary ingredient, 2 = fuel,
 * 3 = result. Starlight is buffered up to {@link #MAX_ENERGY}. Fuel is only
 * burned while a valid recipe is waiting for power. Progress pauses when the
 * required starlight is not available and the input changes reset progress.</p>
 */
public class AstralCondenserBlockEntity extends BaseContainerBlockEntity implements ContainerData {
    public static final int INPUT_A_SLOT = 0;
    public static final int INPUT_B_SLOT = 1;
    public static final int FUEL_SLOT = 2;
    public static final int OUTPUT_SLOT = 3;
    public static final int SLOT_COUNT = 4;

    public static final int MAX_ENERGY = 1000;
    public static final int DATA_ENERGY = 0;
    public static final int DATA_PROGRESS = 1;
    public static final int DATA_MAX_PROGRESS = 2;
    public static final int DATA_COUNT = 3;

    public static final int FRAGMENT_STARLIGHT = 240;
    public static final int AMETHYST_STARLIGHT = 120;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int energy;
    private int progress;
    private int maxProgress = 200;
    @Nullable
    private ResourceKey<Recipe<?>> activeRecipeId;

    public AstralCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ASTRAL_CONDENSER.get(), pos, state);
    }

    public static int fuelValue(ItemStack stack) {
        if (stack.is(ModItems.ASTRAL_FRAGMENT.get())) {
            return FRAGMENT_STARLIGHT;
        }
        if (stack.is(Items.AMETHYST_SHARD)) {
            return AMETHYST_STARLIGHT;
        }
        return 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AstralCondenserBlockEntity condenser) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        RecipeHolder<AstralCondensingRecipe> holder = condenser.findRecipe(serverLevel);
        if (holder == null) {
            condenser.resetProgress(serverLevel, pos, state);
            return;
        }
        AstralCondensingRecipe recipe = holder.value();
        if (!condenser.canAcceptResult(recipe.assemble(AstralCondensingInput.empty()))) {
            condenser.resetProgress(serverLevel, pos, state);
            return;
        }

        boolean changed = false;
        if (!holder.id().equals(condenser.activeRecipeId)) {
            condenser.activeRecipeId = holder.id();
            condenser.progress = 0;
            condenser.maxProgress = recipe.time();
            changed = true;
        }

        if (condenser.energy < recipe.starlight()) {
            if (condenser.tryConsumeFuel(recipe.starlight())) {
                changed = true;
            } else {
                condenser.setLit(serverLevel, pos, state, false);
                if (changed) {
                    condenser.setChanged();
                }
                return;
            }
        }

        condenser.setLit(serverLevel, pos, state, true);
        condenser.progress++;
        if (condenser.progress >= recipe.time()) {
            condenser.finishRecipe(serverLevel, recipe);
            condenser.progress = 0;
            condenser.activeRecipeId = null;
        }
        if (changed || condenser.progress > 0) {
            condenser.setChanged();
        }
    }

    @Nullable
    private RecipeHolder<AstralCondensingRecipe> findRecipe(ServerLevel level) {
        ItemStack first = this.items.get(INPUT_A_SLOT);
        ItemStack second = this.items.get(INPUT_B_SLOT);
        if (first.isEmpty() || second.isEmpty()) {
            return null;
        }
        return level.recipeAccess()
                .getRecipeFor(ModRecipes.ASTRAL_CONDENSING_TYPE.get(), new AstralCondensingInput(first, second), level)
                .orElse(null);
    }

    private boolean canAcceptResult(ItemStack result) {
        if (result.isEmpty()) {
            return false;
        }
        ItemStack output = this.items.get(OUTPUT_SLOT);
        if (output.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(output, result)) {
            return false;
        }
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    /**
     * Attempts to top up the starlight buffer until at least {@code required}
     * starlight is available. Exposed so game tests and add-ons can verify the
     * capped refuelling behaviour explained below.
     */
    public boolean tryConsumeFuel(int required) {
        if (this.energy >= required) {
            return true;
        }
        if (required > MAX_ENERGY) {
            return false;
        }
        ItemStack fuel = this.items.get(FUEL_SLOT);
        int value = fuelValue(fuel);
        if (value <= 0) {
            return false;
        }
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            this.items.set(FUEL_SLOT, ItemStack.EMPTY);
        }
        // Any surplus beyond the buffer capacity is simply lost. This lets a
        // nearly full condenser keep working instead of deadlocking on fuel.
        this.energy = Math.min(MAX_ENERGY, this.energy + value);
        this.setChanged();
        return this.energy >= required || this.tryConsumeFuel(required);
    }

    private void finishRecipe(ServerLevel level, AstralCondensingRecipe recipe) {
        ItemStack result = recipe.assemble(AstralCondensingInput.empty());
        ItemStack output = this.items.get(OUTPUT_SLOT);
        if (output.isEmpty()) {
            this.items.set(OUTPUT_SLOT, result.copy());
        } else {
            output.grow(result.getCount());
        }
        this.energy = Math.max(0, this.energy - recipe.starlight());

        ItemStack first = this.items.get(INPUT_A_SLOT);
        first.shrink(recipe.countA());
        if (first.isEmpty()) {
            this.items.set(INPUT_A_SLOT, ItemStack.EMPTY);
        }
        ItemStack second = this.items.get(INPUT_B_SLOT);
        second.shrink(recipe.countB());
        if (second.isEmpty()) {
            this.items.set(INPUT_B_SLOT, ItemStack.EMPTY);
        }
        this.setChanged();
    }

    private void resetProgress(ServerLevel level, BlockPos pos, BlockState state) {
        boolean changed = this.progress != 0 || this.activeRecipeId != null;
        this.progress = 0;
        this.activeRecipeId = null;
        this.setLit(level, pos, state, false);
        if (changed) {
            this.setChanged();
        }
    }

    private void setLit(ServerLevel level, BlockPos pos, BlockState state, boolean lit) {
        if (state.hasProperty(AstralCondenserBlock.LIT) && state.getValue(AstralCondenserBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(AstralCondenserBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_A_SLOT, INPUT_B_SLOT -> true;
            case FUEL_SLOT -> fuelValue(stack) > 0;
            default -> false;
        };
    }

    public int getEnergy() {
        return this.energy;
    }

    @Override
    public int get(int index) {
        return switch (index) {
            case DATA_ENERGY -> this.energy;
            case DATA_PROGRESS -> this.progress;
            case DATA_MAX_PROGRESS -> this.maxProgress;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case DATA_ENERGY -> this.energy = Math.clamp(value, 0, MAX_ENERGY);
            case DATA_PROGRESS -> this.progress = Math.max(0, value);
            case DATA_MAX_PROGRESS -> this.maxProgress = Math.max(1, value);
            default -> { }
        }
    }

    @Override
    public int getCount() {
        return DATA_COUNT;
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.astralweave.astral_condenser");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
        if (this.items.size() != SLOT_COUNT) {
            NonNullList<ItemStack> resized = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
            for (int i = 0; i < Math.min(this.items.size(), SLOT_COUNT); i++) {
                resized.set(i, this.items.get(i));
            }
            this.items = resized;
        }
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, net.minecraft.world.entity.player.Inventory inventory) {
        return new AstralCondenserMenu(containerId, inventory, this, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Items", ItemStack.OPTIONAL_CODEC.listOf(), this.items);
        output.store("Energy", Codec.INT, this.energy);
        output.store("Progress", Codec.INT, this.progress);
        output.store("MaxProgress", Codec.INT, this.maxProgress);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        List<ItemStack> loaded = input.read("Items", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        NonNullList<ItemStack> restored = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < Math.min(loaded.size(), SLOT_COUNT); i++) {
            ItemStack stack = loaded.get(i);
            restored.set(i, stack == null ? ItemStack.EMPTY : stack);
        }
        this.items = restored;
        this.energy = Math.clamp(input.read("Energy", Codec.INT).orElse(0), 0, MAX_ENERGY);
        this.progress = Math.max(0, input.read("Progress", Codec.INT).orElse(0));
        this.maxProgress = Math.max(1, input.read("MaxProgress", Codec.INT).orElse(200));
        this.activeRecipeId = null;
    }
}
