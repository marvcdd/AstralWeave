package com.astralweave.wood;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Starwood sapling with a small, self-contained tree grower.
 *
 * <p>The tree is built directly from Starwood log and leaf blocks, so growing
 * it needs no configured feature, placed feature or datapack. It advances
 * through the usual two sapling stages like a vanilla sapling and also grows
 * from bone meal.</p>
 */
public class StarwoodSaplingBlock extends SaplingBlock {
    /**
     * The vanilla grower is intentionally empty: all growth is performed by
     * {@link #growTree(ServerLevel, BlockPos, RandomSource)} below.
     */
    private static final TreeGrower UNUSED_VANILLA_GROWER =
            new TreeGrower("starwood", Optional.empty(), Optional.empty(), Optional.empty());

    public StarwoodSaplingBlock(Properties properties) {
        super(UNUSED_VANILLA_GROWER, properties);
    }

    @Override
    public MapCodec<? extends SaplingBlock> codec() {
        return SaplingBlock.CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Never force-load chunks while checking light or growing the tree.
        if (!level.isAreaLoaded(pos, 4)) {
            return;
        }
        if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(7) == 0) {
            this.advanceTree(level, pos, state, random);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        // The actual room check happens in advanceTree; returning true here
        // lets bone meal consume normally when space is available.
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        this.advanceTree(level, pos, state, random);
    }

    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            // Keep vanilla's lightweight client update flag for this visual stage change.
            level.setBlock(pos, state.cycle(STAGE), Block.UPDATE_CLIENTS);
            return;
        }
        this.growTree(level, pos, random);
    }

    /**
     * Grows a modest six-or-seven-block-tall Starwood tree above {@code saplingPos}.
     * Nothing is consumed if the trunk or canopy would intersect an obstruction.
     */
    private void growTree(ServerLevel level, BlockPos saplingPos, RandomSource random) {
        if (!level.isAreaLoaded(saplingPos, 4)) {
            return;
        }

        int trunkHeight = 4 + random.nextInt(2); // four or five log blocks
        int baseY = saplingPos.getY();
        int topY = baseY + trunkHeight; // lowest leaf layer above the trunk
        if (!level.isInsideBuildHeight(topY + 1)) {
            return;
        }

        List<BlockPos> logs = new ArrayList<>(trunkHeight);
        for (int i = 0; i < trunkHeight; i++) {
            logs.add(saplingPos.above(i));
        }

        // A plus-shaped cap above two trimmed 5x5 leaf layers.
        Set<BlockPos> leaves = new LinkedHashSet<>();
        for (int dy = -2; dy <= 1; dy++) {
            int y = topY + dy;
            int radius = dy <= 0 ? 2 : 1;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int ax = Math.abs(dx);
                    int az = Math.abs(dz);
                    if (ax == radius && az == radius) {
                        // Trim the four corners so the crown reads as a rounded star.
                        continue;
                    }
                    if (dy == 1 && ax + az > 1) {
                        // Top cap: just the centre and its four neighbours.
                        continue;
                    }
                    if (dy == -2 && ax + az == 3 && random.nextBoolean()) {
                        // Break up the lowest rim with a few deterministic-per-growth gaps.
                        continue;
                    }
                    BlockPos leafPos = new BlockPos(saplingPos.getX() + dx, y, saplingPos.getZ() + dz);
                    // Trunk cells are placed after the leaves and overwrite these positions.
                    leaves.add(leafPos);
                }
            }
        }

        // Check the complete footprint before changing any block.
        for (BlockPos logPos : logs) {
            // The grown trunk starts in the sapling's own cell. A sapling is
            // not a replaceable block, so it needs an explicit exception here;
            // otherwise the complete-footprint check would always reject growth.
            boolean occupiedByThisSapling = logPos.equals(saplingPos)
                    && level.getBlockState(logPos).is(this);
            if (!occupiedByThisSapling && !canReplaceAt(level, logPos)) {
                return;
            }
        }
        for (BlockPos leafPos : leaves) {
            if (!canReplaceAt(level, leafPos)) {
                return;
            }
        }

        BlockState leafState = StarwoodContent.STARWOOD_LEAVES.get().defaultBlockState();
        BlockState logState = StarwoodContent.STARWOOD_LOG.get().defaultBlockState();

        // Leaves first, then logs: the log placements send neighbour updates
        // that let the leaves compute their proper decay distance immediately.
        for (BlockPos leafPos : leaves) {
            level.setBlock(leafPos, leafState, Block.UPDATE_ALL);
        }
        for (BlockPos logPos : logs) {
            level.setBlock(logPos, logState, Block.UPDATE_ALL);
        }
    }

    private static boolean canReplaceAt(Level level, BlockPos pos) {
        if (!level.isInsideBuildHeight(pos.getY())) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        return existing.isAir() || existing.canBeReplaced();
    }
}
