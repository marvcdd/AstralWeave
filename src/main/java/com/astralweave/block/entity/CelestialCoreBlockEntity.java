package com.astralweave.block.entity;

import com.astralweave.block.CelestialCoreBlock;
import com.astralweave.registry.ModExpeditionBlockEntities;
import com.astralweave.registry.ModExpeditionBlocks;
import com.astralweave.registry.ModExpeditionItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Tracks whether the 50 x 50 celestial matrix around this core is complete.
 * The platform lies on the core's own Y level: dx and dz range from -25 to 24
 * (inclusive), which gives exactly 2500 positions. The core fills one of
 * them; the other 2499 have to be celestial tiles. Every 200 game ticks the
 * server verifies the platform again, so breaking one tile visibly dims the
 * core and filling the gap relights it.
 */
public class CelestialCoreBlockEntity extends BlockEntity {
    public static final int MIN_OFFSET = -25;
    public static final int MAX_OFFSET = 24;
    public static final int SIDE = 50;
    public static final int TOTAL_BLOCKS = SIDE * SIDE;
    public static final int CHECK_INTERVAL = 200;

    private boolean formed;
    private int missingCount = TOTAL_BLOCKS - 1;

    public CelestialCoreBlockEntity(BlockPos pos, BlockState state) {
        super(ModExpeditionBlockEntities.CELESTIAL_CORE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CelestialCoreBlockEntity core) {
        if (level instanceof ServerLevel serverLevel && serverLevel.getGameTime() % CHECK_INTERVAL == 0L) {
            core.refresh(serverLevel);
        }
    }

    /**
     * Re-scans the whole 50 x 50 footprint. This is intentionally explicit so
     * the blueprint item can give an immediately up-to-date answer.
     */
    public void refresh(ServerLevel level) {
        int missing = 0;
        Block tile = ModExpeditionBlocks.CELESTIAL_TILE.get();
        for (int dx = MIN_OFFSET; dx <= MAX_OFFSET; dx++) {
            for (int dz = MIN_OFFSET; dz <= MAX_OFFSET; dz++) {
                if (dx == 0 && dz == 0) {
                    // The core itself is the middle block of the platform.
                    continue;
                }
                if (!level.getBlockState(this.worldPosition.offset(dx, 0, dz)).is(tile)) {
                    missing++;
                }
            }
        }
        boolean nowFormed = missing == 0;
        boolean changed = nowFormed != this.formed || missing != this.missingCount;
        this.missingCount = missing;
        this.formed = nowFormed;
        BlockState oldState = this.getBlockState();
        if (oldState.getValue(CelestialCoreBlock.LIT) != nowFormed) {
            level.setBlock(this.worldPosition, oldState.setValue(CelestialCoreBlock.LIT, nowFormed), Block.UPDATE_ALL);
        }
        if (changed) {
            this.setChanged();
        }
    }

    public boolean isFormed() {
        return this.formed;
    }

    public int getMissingCount() {
        return this.missingCount;
    }

    public int getPlacedCount() {
        return TOTAL_BLOCKS - this.missingCount;
    }

    /** Used by the blueprint; returns absolute positions so they can be printed directly. */
    public List<BlockPos> findMissing(ServerLevel level, int limit) {
        List<BlockPos> result = new ArrayList<>();
        Block tile = ModExpeditionBlocks.CELESTIAL_TILE.get();
        for (int dx = MIN_OFFSET; dx <= MAX_OFFSET && result.size() < limit; dx++) {
            for (int dz = MIN_OFFSET; dz <= MAX_OFFSET && result.size() < limit; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos candidate = this.worldPosition.offset(dx, 0, dz);
                if (!level.getBlockState(candidate).is(tile)) {
                    result.add(candidate);
                }
            }
        }
        return result;
    }

    /** Empty-hand interaction: a complete matrix grants a reusable blessing. */
    public void activate(ServerLevel level, ServerPlayer player) {
        this.refresh(level);
        if (!this.formed) {
            this.setChanged();
            player.sendSystemMessage(Component.translatable("message.astralweave.celestial_core.incomplete",
                    this.getPlacedCount(), TOTAL_BLOCKS, this.missingCount).withStyle(ChatFormatting.GOLD));
            return;
        }
        ItemStack cooldownToken = new ItemStack(ModExpeditionItems.STAR_CORE.get());
        if (player.getCooldowns().isOnCooldown(cooldownToken)) {
            player.sendSystemMessage(Component.translatable("message.astralweave.celestial_core.cooldown")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        player.getCooldowns().addCooldown(cooldownToken, 1200);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600, 0));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 0));
        level.sendParticles(ParticleTypes.END_ROD, this.worldPosition.getX() + 0.5,
                this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, 48, 1.5, 1.0, 1.5, 0.06);
        level.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.2F, 1.3F);
        player.sendSystemMessage(Component.translatable("message.astralweave.celestial_core.blessed")
                .withStyle(ChatFormatting.AQUA));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("Formed", this.formed);
        output.putInt("MissingCount", this.missingCount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.formed = input.getBooleanOr("Formed", false);
        this.missingCount = Math.clamp(input.getIntOr("MissingCount", TOTAL_BLOCKS - 1), 0, TOTAL_BLOCKS - 1);
        this.formed = this.formed && this.missingCount == 0;
    }
}
