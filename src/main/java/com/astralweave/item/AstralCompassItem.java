package com.astralweave.item;

import com.astralweave.block.entity.AstralCondenserBlockEntity;
import com.astralweave.registry.ModTags;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Star Chart Compass: right-click to lock onto the nearest star anchor
 * (astral condenser, lodestone, lightning rod, or anything in the
 * {@code astralweave:star_anchors} block tag). Shift-right-click clears it.
 * The remembered position is stored in the vanilla lodestone tracker component
 * and is shown on the item as a glint.
 */
public class AstralCompassItem extends Item {
    public static final int SEARCH_RADIUS = 64;
    public static final int VERTICAL_RADIUS = 32;

    public AstralCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
        if (player.isShiftKeyDown()) {
            if (tracker != null) {
                stack.remove(DataComponents.LODESTONE_TRACKER);
                serverLevel.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK,
                        SoundSource.PLAYERS, 0.7F, 0.8F);
                player.sendSystemMessage(Component.translatable("message.astralweave.star_compass.cleared")
                        .withStyle(ChatFormatting.GRAY));
                return InteractionResult.SUCCESS;
            }
        }

        if (tracker != null && tracker.target().isPresent()) {
            GlobalPos saved = tracker.target().get();
            if (saved.dimension().equals(serverLevel.dimension()) && isValidAnchor(serverLevel, saved.pos())) {
                int distance = (int) Math.sqrt(saved.pos().distSqr(player.blockPosition()));
                if (distance <= SEARCH_RADIUS * 2) {
                    showLockedMessage(player, saved.pos(), distance);
                    serverLevel.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK,
                            SoundSource.PLAYERS, 0.8F, 1.25F);
                    return InteractionResult.SUCCESS;
                }
            }
            stack.remove(DataComponents.LODESTONE_TRACKER);
        }

        BlockPos target = findNearestAnchor(serverLevel, player.blockPosition());
        if (target == null) {
            player.sendSystemMessage(Component.translatable("message.astralweave.star_compass.not_found", SEARCH_RADIUS)
                    .withStyle(ChatFormatting.GRAY));
            return InteractionResult.CONSUME;
        }

        stack.set(DataComponents.LODESTONE_TRACKER,
                new LodestoneTracker(Optional.of(GlobalPos.of(serverLevel.dimension(), target)), false));
        int distance = (int) Math.sqrt(target.distSqr(player.blockPosition()));
        showLockedMessage(player, target, distance);
        serverLevel.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK,
                SoundSource.PLAYERS, 1.0F, 1.15F);
        return InteractionResult.SUCCESS;
    }

    private static boolean isValidAnchor(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ModTags.Blocks.STAR_ANCHORS) || level.getBlockEntity(pos) instanceof AstralCondenserBlockEntity;
    }

    private static void showLockedMessage(Player player, BlockPos pos, int distance) {
        player.sendSystemMessage(Component.translatable("message.astralweave.star_compass.locked",
                pos.getX(), pos.getY(), pos.getZ(), distance).withStyle(ChatFormatting.AQUA));
    }

    private static BlockPos findNearestAnchor(ServerLevel level, BlockPos origin) {
        int minY = Math.max(level.getMinY(), origin.getY() - VERTICAL_RADIUS);
        int maxY = Math.min(level.getMaxY(), origin.getY() + VERTICAL_RADIUS);
        BlockPos min = new BlockPos(origin.getX() - SEARCH_RADIUS, minY, origin.getZ() - SEARCH_RADIUS);
        BlockPos max = new BlockPos(origin.getX() + SEARCH_RADIUS, maxY, origin.getZ() + SEARCH_RADIUS);
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            if (!level.getBlockState(pos).is(ModTags.Blocks.STAR_ANCHORS)) {
                continue;
            }
            double distance = pos.distSqr(origin);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = pos.immutable();
            }
        }
        return nearest;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(DataComponents.LODESTONE_TRACKER) || super.isFoil(stack);
    }
}
