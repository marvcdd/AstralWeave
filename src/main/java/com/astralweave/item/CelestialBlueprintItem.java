package com.astralweave.item;

import com.astralweave.block.entity.CelestialCoreBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Construction guide for the celestial matrix. Use it on the main core (or
 * any celestial tile of an unfinished platform) to get an exact progress
 * readout and the coordinates of the first missing tiles. Using it in the
 * air explains the blueprint and the starchart key.
 */
public class CelestialBlueprintItem extends Item {
    public static final int MAX_REPORTED_MISSING = 8;

    public CelestialBlueprintItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_IN, SoundSource.PLAYERS, 0.8F, 1.1F);
            serverPlayer.sendSystemMessage(Component.translatable("message.astralweave.blueprint.guide",
                    CelestialCoreBlockEntity.SIDE, CelestialCoreBlockEntity.SIDE,
                    CelestialCoreBlockEntity.MIN_OFFSET, CelestialCoreBlockEntity.MAX_OFFSET,
                    CelestialCoreBlockEntity.SIDE * CelestialCoreBlockEntity.SIDE - 1).withStyle(ChatFormatting.AQUA));
            serverPlayer.sendSystemMessage(Component.translatable("message.astralweave.blueprint.guide_tip")
                    .withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level instanceof ServerLevel serverLevel) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        CelestialCoreBlockEntity core = findCore(serverLevel, context.getClickedPos());
        if (core == null) {
            player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.no_core")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        report(serverLevel, player, core);
        return InteractionResult.SUCCESS;
    }

    @Nullable
    private static CelestialCoreBlockEntity findCore(ServerLevel level, BlockPos clicked) {
        if (level.getBlockEntity(clicked) instanceof CelestialCoreBlockEntity core) {
            return core;
        }
        CelestialCoreBlockEntity nearest = null;
        double best = Double.MAX_VALUE;
        // A celestial tile is at most 25 blocks away from its core on each axis.
        for (int dx = -25; dx <= 25; dx++) {
            for (int dz = -25; dz <= 25; dz++) {
                BlockPos candidate = clicked.offset(dx, 0, dz);
                if (level.getBlockEntity(candidate) instanceof CelestialCoreBlockEntity core) {
                    double distance = candidate.distSqr(clicked);
                    if (distance < best) {
                        best = distance;
                        nearest = core;
                    }
                }
            }
        }
        return nearest;
    }

    private static void report(ServerLevel level, ServerPlayer player, CelestialCoreBlockEntity core) {
        core.refresh(level);
        BlockPos origin = core.getBlockPos();
        int placed = core.getPlacedCount();
        int percent = placed * 100 / CelestialCoreBlockEntity.TOTAL_BLOCKS;
        level.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.5F, 1.25F);
        player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.header",
                placed, CelestialCoreBlockEntity.TOTAL_BLOCKS, percent).withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.bounds",
                origin.getX() + CelestialCoreBlockEntity.MIN_OFFSET, origin.getX() + CelestialCoreBlockEntity.MAX_OFFSET,
                origin.getZ() + CelestialCoreBlockEntity.MIN_OFFSET, origin.getZ() + CelestialCoreBlockEntity.MAX_OFFSET,
                origin.getY()).withStyle(ChatFormatting.GRAY));
        if (core.isFormed()) {
            player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.complete")
                    .withStyle(ChatFormatting.AQUA));
            return;
        }
        int missing = core.getMissingCount();
        List<BlockPos> positions = core.findMissing(level, MAX_REPORTED_MISSING);
        player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.missing_title", missing)
                .withStyle(ChatFormatting.YELLOW));
        for (BlockPos pos : positions) {
            player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.missing_at",
                    pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GRAY));
        }
        if (missing > positions.size()) {
            player.sendSystemMessage(Component.translatable("message.astralweave.blueprint.more",
                    missing - positions.size()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
