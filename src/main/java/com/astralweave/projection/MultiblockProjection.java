package com.astralweave.projection;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;

/** Stateless scan helpers shared by the projector item and the hologram renderer. */
public final class MultiblockProjection {
    private MultiblockProjection() {
    }

    public record ScanResult(Blueprint blueprint, List<Blueprint.Entry> missing, int total) {
        public ScanResult {
            missing = List.copyOf(missing);
        }

        public int placed() {
            return this.total - this.missing.size();
        }

        public int remaining() {
            return this.missing.size();
        }

        public boolean complete() {
            return this.missing.isEmpty();
        }

        public float progress() {
            return this.total == 0 ? 1.0F : (float) this.placed() / (float) this.total;
        }
    }

    /** Compares every blueprint block against the world. Extra blocks are ignored. */
    public static ScanResult scan(Level level, BlockPos anchor, Blueprint blueprint) {
        List<Blueprint.Entry> missing = new ArrayList<>();
        for (Blueprint.Entry entry : blueprint.entries()) {
            BlockPos pos = blueprint.worldPos(anchor, entry);
            if (!level.isLoaded(pos)) {
                missing.add(entry);
                continue;
            }
            String actual = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
            if (!actual.equals(entry.blockId())) {
                missing.add(entry);
            }
        }
        return new ScanResult(blueprint, missing, blueprint.entries().size());
    }
}
