package com.astralweave.item;

import com.astralweave.registry.ModDimensions;
import com.astralweave.registry.ModExpeditionBlocks;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A reusable two-way key to the Starlit Realm. Entering from any other
 * dimension remembers the exact departure position in the key's lodestone
 * tracker component; using the key inside the realm teleports back there.
 */
public class AstralGateKeyItem extends Item {
    public static final int USE_COOLDOWN_TICKS = 80;
    public static final BlockPos LANDING_CENTER = new BlockPos(0, 96, 0);

    public AstralGateKeyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (player.getCooldowns().isOnCooldown(stack)) {
            player.sendSystemMessage(Component.translatable("message.astralweave.gate_key.cooldown")
                    .withStyle(ChatFormatting.GRAY));
            return InteractionResult.FAIL;
        }

        MinecraftServer server = serverLevel.getServer();
        if (serverLevel.dimension() == ModDimensions.ASTRAL_REALM) {
            LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
            stack.remove(DataComponents.LODESTONE_TRACKER);
            ServerLevel target = null;
            Vec3 destination = null;
            if (tracker != null && tracker.target().isPresent()) {
                GlobalPos saved = tracker.target().get();
                if (saved.dimension() != ModDimensions.ASTRAL_REALM) {
                    ServerLevel savedLevel = server.getLevel(saved.dimension());
                    if (savedLevel != null) {
                        target = savedLevel;
                        BlockPos p = saved.pos();
                        destination = new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    }
                }
            }
            if (target == null) {
                target = server.overworld();
                BlockPos respawn = target.getRespawnData().pos();
                destination = new Vec3(respawn.getX() + 0.5, respawn.getY(), respawn.getZ() + 0.5);
            }
            return travel(serverLevel, target, serverPlayer, stack, destination,
                    "message.astralweave.gate_key.returned", ModDimensions.ASTRAL_REALM);
        }

        ServerLevel realm = server.getLevel(ModDimensions.ASTRAL_REALM);
        if (realm == null) {
            player.sendSystemMessage(Component.translatable("message.astralweave.gate_key.no_dimension")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        ensureLandingPlatform(realm);
        GlobalPos origin = GlobalPos.of(serverLevel.dimension(), serverPlayer.blockPosition().immutable());
        stack.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(origin), false));
        Vec3 destination = new Vec3(LANDING_CENTER.getX() + 0.5, LANDING_CENTER.getY() + 1.0,
                LANDING_CENTER.getZ() + 0.5);
        InteractionResult result = travel(serverLevel, realm, serverPlayer, stack, destination,
                "message.astralweave.gate_key.entered", ModDimensions.ASTRAL_REALM);
        if (result == InteractionResult.SUCCESS) {
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 600, 0));
        }
        return result;
    }

    /**
     * Returns whether the destination is the realm (used only for the entry
     * particle colour). Both directions share the same safe teleport flow.
     */
    private static InteractionResult travel(ServerLevel from, ServerLevel target, ServerPlayer player, ItemStack stack,
                                            Vec3 destination, String messageKey, ResourceKey<Level> particleTarget) {
        from.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(),
                36, 0.4, 0.8, 0.4, 0.08);
        boolean success = player.teleportTo(target, destination.x, destination.y, destination.z,
                Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        if (!success) {
            player.sendSystemMessage(Component.translatable("message.astralweave.gate_key.blocked")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.getCooldowns().addCooldown(stack, USE_COOLDOWN_TICKS);
        target.sendParticles(ParticleTypes.END_ROD, destination.x, destination.y + 1.0, destination.z,
                48, 0.8, 1.0, 0.8, 0.08);
        target.playSound(null, destination.x, destination.y, destination.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        player.sendSystemMessage(Component.translatable(messageKey,
                destination.x, destination.y, destination.z).withStyle(ChatFormatting.AQUA));
        return InteractionResult.SUCCESS;
    }

    /**
     * Creates a small 9 x 9 landing pad high above the central island the
     * first time somebody enters. The pad uses our own blocks only and sits
     * above the island's tallest terrain, so no terrain is replaced.
     */
    public static void ensureLandingPlatform(ServerLevel realm) {
        BlockPos center = LANDING_CENTER;
        if (realm.getBlockState(center).is(ModExpeditionBlocks.CELESTIAL_TILE.get())) {
            return;
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                BlockState state;
                if (corner) {
                    state = net.minecraft.world.level.block.Blocks.GLOWSTONE.defaultBlockState();
                } else if (edge) {
                    state = ModExpeditionBlocks.CELESTIAL_TILE.get().defaultBlockState();
                } else {
                    state = ModExpeditionBlocks.ASTRAL_MOSS_BLOCK.get().defaultBlockState();
                }
                realm.setBlock(center.offset(dx, 0, dz), state, Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(DataComponents.LODESTONE_TRACKER) || super.isFoil(stack);
    }
}
