package com.astralweave.registry;

import com.astralweave.AstralWeave;
import com.astralweave.item.AstralGateKeyItem;
import com.astralweave.item.CelestialBlueprintItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModExpeditionItems {
    private ModExpeditionItems() {
    }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AstralWeave.MODID);

    public static final DeferredItem<BlockItem> CELESTIAL_TILE = ITEMS.registerSimpleBlockItem(
            "celestial_tile", ModExpeditionBlocks.CELESTIAL_TILE);
    public static final DeferredItem<BlockItem> CELESTIAL_CORE = ITEMS.registerSimpleBlockItem(
            "celestial_core", ModExpeditionBlocks.CELESTIAL_CORE);
    public static final DeferredItem<BlockItem> ASTRAL_MOSS_BLOCK = ITEMS.registerSimpleBlockItem(
            "astral_moss_block", ModExpeditionBlocks.ASTRAL_MOSS_BLOCK);

    public static final DeferredItem<Item> STAR_CORE = ITEMS.registerSimpleItem("star_core",
            properties -> properties.rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<Item> CELESTIAL_BLUEPRINT = ITEMS.registerItem(
            "celestial_blueprint", CelestialBlueprintItem::new,
            properties -> properties.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ASTRAL_GATE_KEY = ITEMS.registerItem(
            "astral_gate_key", AstralGateKeyItem::new,
            properties -> properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
}
