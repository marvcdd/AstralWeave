package com.astralweave.item;

import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Star-Step Blade. Right-click to dash up to eight blocks in the direction
 * you are looking. Hostile mobs along the dash are cut for 7 damage; the
 * dash has a 3.5 second cooldown and costs one point of durability when it
 * lands. The dash respects collision and never phases through walls.
 */
public class StarStepSwordItem extends Item {
    public static final int DASH_COOLDOWN_TICKS = 70;
    public static final int MAX_DASH_STEPS = 8;
    public static final float DASH_DAMAGE = 7.0F;

    public StarStepSwordItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }

        Vec3 direction = player.getLookAngle();
        if (direction.lengthSqr() < 1.0E-4) {
            return InteractionResult.PASS;
        }
        direction = direction.normalize();
        Vec3 start = player.position();
        Vec3 destination = start;
        for (int step = 1; step <= MAX_DASH_STEPS; step++) {
            Vec3 candidate = start.add(direction.scale(step));
            AABB movedBox = player.getBoundingBox().move(candidate.subtract(start));
            if (!level.noCollision(player, movedBox)) {
                break;
            }
            destination = candidate;
        }
        if (destination.distanceToSqr(start) < 0.5) {
            return InteractionResult.FAIL;
        }

        AABB sweep = player.getBoundingBox().expandTowards(destination.subtract(start)).inflate(1.0);
        List<Entity> targets = level.getEntitiesOfClass(Entity.class, sweep,
                entity -> entity instanceof Enemy && entity.isAlive() && entity != player);
        DamageSource damageSource = serverLevel.damageSources().playerAttack(player);
        for (Entity target : targets) {
            target.hurtServer(serverLevel, damageSource, DASH_DAMAGE);
        }

        for (int step = 0; step <= MAX_DASH_STEPS; step += 2) {
            Vec3 point = start.add(direction.scale(step));
            serverLevel.sendParticles(ParticleTypes.END_ROD, point.x, point.y + 1.0, point.z,
                    3, 0.18, 0.18, 0.18, 0.01);
        }
        serverPlayer.teleportTo(destination.x, destination.y, destination.z);
        serverLevel.playSound(null, start.x, start.y, start.z, SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.PLAYERS, 0.9F, 1.45F);
        serverLevel.playSound(null, destination.x, destination.y, destination.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.PLAYERS, 0.65F, 1.55F);
        serverLevel.sendParticles(ParticleTypes.PORTAL, destination.x, destination.y + 1.0, destination.z,
                24, 0.35, 0.5, 0.35, 0.08);

        serverPlayer.getCooldowns().addCooldown(stack, DASH_COOLDOWN_TICKS);
        stack.hurtAndBreak(1, serverLevel, serverPlayer, item -> { });
        return InteractionResult.SUCCESS;
    }
}
