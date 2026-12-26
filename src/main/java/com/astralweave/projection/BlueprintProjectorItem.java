package com.astralweave.projection;

import java.util.List;

import com.astralweave.bestiary.BestiaryContent;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Blueprint projector: right-click a solid block to anchor a ghost projection of the multiblock
 * and receive an exact missing-block report. It never places real blocks and never consumes
 * materials; the player builds the structure themselves.
 */
public class BlueprintProjectorItem extends Item {
    public static final int MAX_REPORTED_MISSING = 8;
    private final Blueprint blueprint;

    public BlueprintProjectorItem(Properties properties, Blueprint blueprint) {
        super(properties);
        this.blueprint = blueprint;
    }

    public Blueprint getBlueprint() {
        return this.blueprint;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_IN, SoundSource.PLAYERS, 0.8F, 1.1F);
            serverPlayer.sendSystemMessage(Component.translatable(
                    "message.astralweave.projection.guide",
                    Component.translatable(this.blueprint.translationKey()),
                    this.blueprint.sizeX(),
                    this.blueprint.sizeY(),
                    this.blueprint.sizeZ()).withStyle(ChatFormatting.AQUA));
            serverPlayer.sendSystemMessage(Component.translatable("message.astralweave.projection.guide_tip")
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
        BlockPos anchor = context.getClickedPos();

        // Only one live projection per blueprint near this anchor; re-clicking moves the ghost.
        AABB nearby = new AABB(anchor.getX() - 48.0D, anchor.getY() - 32.0D, anchor.getZ() - 48.0D,
                anchor.getX() + 49.0D, anchor.getY() + 33.0D, anchor.getZ() + 49.0D);
        for (MultiblockHologram old : serverLevel.getEntitiesOfClass(MultiblockHologram.class, nearby,
                hologram -> hologram.getBlueprint() == this.blueprint)) {
            old.discard();
        }

        MultiblockHologram hologram = BestiaryContent.createHologram(serverLevel, this.blueprint);
        hologram.snapTo(anchor.getX() + 0.5D, anchor.getY(), anchor.getZ() + 0.5D, 0.0F, 0.0F);
        serverLevel.addFreshEntity(hologram);

        MultiblockProjection.ScanResult result = MultiblockProjection.scan(serverLevel, anchor, this.blueprint);
        int percent = Math.round(result.progress() * 100.0F);
        player.sendSystemMessage(Component.translatable(
                "message.astralweave.projection.header",
                Component.translatable(this.blueprint.translationKey()),
                result.placed(), result.total(), percent).withStyle(ChatFormatting.GOLD));
        if (result.complete()) {
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.8F, 1.15F);
            player.sendSystemMessage(Component.translatable(
                    "message.astralweave.projection.complete",
                    Component.translatable(this.blueprint.translationKey())).withStyle(ChatFormatting.AQUA));
            return InteractionResult.SUCCESS;
        }

        serverLevel.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.6F, 1.2F);
        player.sendSystemMessage(Component.translatable(
                "message.astralweave.projection.missing_title",
                result.remaining()).withStyle(ChatFormatting.YELLOW));
        List<Blueprint.Entry> missing = result.missing();
        int shown = Math.min(missing.size(), MAX_REPORTED_MISSING);
        for (int i = 0; i < shown; i++) {
            Blueprint.Entry entry = missing.get(i);
            BlockPos pos = this.blueprint.worldPos(anchor, entry);
            player.sendSystemMessage(Component.translatable(
                    "message.astralweave.projection.missing_at",
                    entry.blockId(), pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GRAY));
        }
        if (missing.size() > shown) {
            player.sendSystemMessage(Component.translatable(
                    "message.astralweave.projection.more", missing.size() - shown).withStyle(ChatFormatting.DARK_GRAY));
        }
        return InteractionResult.SUCCESS;
    }
}
