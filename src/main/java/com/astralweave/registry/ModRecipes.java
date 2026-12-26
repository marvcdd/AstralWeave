package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.recipe.AstralCondensingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    private ModRecipes() {
    }

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, AstralWeave.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, AstralWeave.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AstralCondensingRecipe>> ASTRAL_CONDENSING_TYPE =
            RECIPE_TYPES.register("astral_condensing",
                    () -> RecipeType.simple(Identifier.fromNamespaceAndPath(AstralWeave.MODID, "astral_condensing")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AstralCondensingRecipe>> ASTRAL_CONDENSING_SERIALIZER =
            RECIPE_SERIALIZERS.register("astral_condensing", () -> AstralCondensingRecipe.SERIALIZER);
}
