package com.astralweave.recipe;

import com.astralweave.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A two-input, starlight-powered recipe used by the Astral Condenser.
 *
 * <p>{@code countA}/{@code countB} are how many items are consumed from each input slot.
 * {@code starlight} is the total energy needed to finish the recipe; it is charged on
 * completion, and processing pauses while the condenser holds less energy than that.
 * Both ingredients occupy distinct slots, so the order of {@code ingredient_a} and
 * {@code ingredient_b} matters.</p>
 */
public record AstralCondensingRecipe(
        Ingredient ingredientA,
        int countA,
        Ingredient ingredientB,
        int countB,
        ItemStackTemplate result,
        int time,
        int starlight
) implements Recipe<AstralCondensingInput> {

    private static final MapCodec<AstralCondensingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient_a").forGetter(AstralCondensingRecipe::ingredientA),
            Codec.intRange(1, 64).fieldOf("count_a").forGetter(AstralCondensingRecipe::countA),
            Ingredient.CODEC.fieldOf("ingredient_b").forGetter(AstralCondensingRecipe::ingredientB),
            Codec.intRange(1, 64).fieldOf("count_b").forGetter(AstralCondensingRecipe::countB),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(AstralCondensingRecipe::result),
            Codec.intRange(1, 1200).fieldOf("time").forGetter(AstralCondensingRecipe::time),
            Codec.intRange(0, 1000).fieldOf("starlight").forGetter(AstralCondensingRecipe::starlight)
    ).apply(instance, AstralCondensingRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, AstralCondensingRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC, AstralCondensingRecipe::ingredientA,
                    ByteBufCodecs.INT, AstralCondensingRecipe::countA,
                    Ingredient.CONTENTS_STREAM_CODEC, AstralCondensingRecipe::ingredientB,
                    ByteBufCodecs.INT, AstralCondensingRecipe::countB,
                    ItemStackTemplate.STREAM_CODEC, AstralCondensingRecipe::result,
                    ByteBufCodecs.INT, AstralCondensingRecipe::time,
                    ByteBufCodecs.INT, AstralCondensingRecipe::starlight,
                    AstralCondensingRecipe::new);

    public static final RecipeSerializer<AstralCondensingRecipe> SERIALIZER =
            new RecipeSerializer<>(CODEC, STREAM_CODEC);

    @Override
    public boolean matches(AstralCondensingInput input, Level level) {
        return matchesSlot(input.getItem(0), this.ingredientA, this.countA)
                && matchesSlot(input.getItem(1), this.ingredientB, this.countB);
    }

    private static boolean matchesSlot(ItemStack stack, Ingredient ingredient, int requiredCount) {
        return !stack.isEmpty() && stack.getCount() >= requiredCount && ingredient.test(stack);
    }

    @Override
    public ItemStack assemble(AstralCondensingInput input) {
        return this.result.create();
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    /**
     * Machine-only recipes are not shown in the crafting recipe book. Marking
     * them special prevents the recipe manager from logging a spurious
     * "can't be placed" warning for our intentionally non-placeable recipe.
     */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public String group() {
        return "astral_condensing";
    }

    @Override
    public RecipeSerializer<? extends Recipe<AstralCondensingInput>> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<? extends Recipe<AstralCondensingInput>> getType() {
        return ModRecipes.ASTRAL_CONDENSING_TYPE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.FURNACE_MISC;
    }
}
