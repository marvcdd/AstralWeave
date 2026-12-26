package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.item.AstralCompassItem;
import com.astralweave.item.StarStepSwordItem;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private ModItems() {
    }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AstralWeave.MODID);

    public static final DeferredItem<BlockItem> ASTRAL_ORE = ITEMS.registerSimpleBlockItem("astral_ore", ModBlocks.ASTRAL_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_ASTRAL_ORE = ITEMS.registerSimpleBlockItem(
            "deepslate_astral_ore", ModBlocks.DEEPSLATE_ASTRAL_ORE);
    public static final DeferredItem<BlockItem> ASTRAL_INGOT_BLOCK = ITEMS.registerSimpleBlockItem(
            "astral_ingot_block", ModBlocks.ASTRAL_INGOT_BLOCK);
    public static final DeferredItem<BlockItem> ASTRAL_CONDENSER = ITEMS.registerSimpleBlockItem(
            "astral_condenser", ModBlocks.ASTRAL_CONDENSER);

    public static final DeferredItem<Item> ASTRAL_FRAGMENT = ITEMS.registerSimpleItem("astral_fragment",
            properties -> properties.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ASTRAL_INGOT = ITEMS.registerSimpleItem("astral_ingot",
            properties -> properties.rarity(Rarity.RARE));

    public static final ToolMaterial ASTRAL_TOOL_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 9.0F, 4.0F, 18, ModTags.Items.ASTRAL_REPAIR_MATERIALS);

    public static final DeferredItem<Item> ASTRAL_PICKAXE = ITEMS.registerItem("astral_pickaxe", Item::new,
            properties -> properties.pickaxe(ASTRAL_TOOL_MATERIAL, 2.0F, -2.8F).rarity(Rarity.RARE));

    public static final DeferredItem<Item> ASTRAL_SWORD = ITEMS.registerItem("astral_sword", StarStepSwordItem::new,
            properties -> properties.sword(ASTRAL_TOOL_MATERIAL, 3.0F, -2.4F).rarity(Rarity.RARE));

    public static final DeferredItem<Item> STAR_COMPASS = ITEMS.registerItem("star_compass", AstralCompassItem::new,
            properties -> properties.stacksTo(1).rarity(Rarity.UNCOMMON));

    private static final FoodProperties ASTRAL_ELIXIR_FOOD = new FoodProperties.Builder()
            .nutrition(2).saturationModifier(0.6F).alwaysEdible().build();

    private static final Consumable ASTRAL_ELIXIR_CONSUMABLE = Consumable.builder()
            .consumeSeconds(1.6F)
            .animation(ItemUseAnimation.DRINK)
            .sound(net.minecraft.sounds.SoundEvents.GENERIC_DRINK)
            .hasConsumeParticles(false)
            .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.REGENERATION, 120, 1),
                    new MobEffectInstance(MobEffects.ABSORPTION, 240, 0),
                    new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0))))
            .build();

    public static final DeferredItem<Item> ASTRAL_ELIXIR = ITEMS.registerItem("astral_elixir", Item::new,
            properties -> properties.stacksTo(16).rarity(Rarity.RARE)
                    .food(ASTRAL_ELIXIR_FOOD, ASTRAL_ELIXIR_CONSUMABLE));
}
