package com.astralweave.registry;

import com.astralweave.AstralWeave;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    private ModTags() {
    }

    public static final class Blocks {
        private Blocks() {
        }

        /** Blocks a Star Compass may lock onto. Datapack files can extend this tag. */
        public static final TagKey<Block> STAR_ANCHORS = TagKey.create(
                Registries.BLOCK, Identifier.fromNamespaceAndPath(AstralWeave.MODID, "star_anchors"));
    }

    public static final class Items {
        private Items() {
        }

        public static final TagKey<Item> ASTRAL_REPAIR_MATERIALS = TagKey.create(
                Registries.ITEM, Identifier.fromNamespaceAndPath(AstralWeave.MODID, "astral_repair_materials"));
    }
}
