package com.astralweave.combat;

import com.astralweave.registry.ModItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Astral Armory: three craftable end-game weapons and their creative tab.
 *
 * <p>Entry point for the mod constructor (mod event bus):
 * {@code ExpeditionWeapons.register(modEventBus);}</p>
 */
public final class ExpeditionWeapons {
    public static final String MOD_ID = "astralweave";

    /** Combat item registry. Kept separate from ModItems.ITEMS so this module stays self-contained. */
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    /** Creative tab registry: registers the tab id {@code astralweave:armory}. */
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // Sword attributes: attack damage shown = 1 (player base) + baseline + material bonus.
    // Astral material bonus is 4.0, so 8.0 gives a 13-damage, 0.6-speed hammer.
    public static final DeferredItem<Item> ASTRAL_WARHAMMER = ITEMS.registerItem(
            "astral_warhammer",
            AstralWarhammerItem::new,
            properties -> properties.sword(ModItems.ASTRAL_TOOL_MATERIAL, 8.0F, -3.4F)
                    .rarity(Rarity.EPIC)
                    .fireResistant());

    // 6.0 baseline -> 11 melee damage, with -2.8 speed -> 1.2 attacks per second.
    public static final DeferredItem<Item> ECLIPSE_SCYTHE = ITEMS.registerItem(
            "eclipse_scythe",
            EclipseScytheItem::new,
            properties -> properties.sword(ModItems.ASTRAL_TOOL_MATERIAL, 6.0F, -2.8F)
                    .rarity(Rarity.EPIC)
                    .fireResistant());

    // Not sword-class: a one-handed casting focus with a custom 640-point durability pool.
    public static final DeferredItem<Item> STARFALL_STAFF = ITEMS.registerItem(
            "starfall_staff",
            StarfallStaffItem::new,
            properties -> properties.stacksTo(1)
                    .durability(640)
                    .rarity(Rarity.EPIC)
                    .fireResistant());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ASTRAL_ARMORY_TAB =
            CREATIVE_TABS.register("armory", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.astralweave.armory"))
                    .icon(() -> ASTRAL_WARHAMMER.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ASTRAL_WARHAMMER.get());
                        output.accept(STARFALL_STAFF.get());
                        output.accept(ECLIPSE_SCYTHE.get());
                    })
                    .build());

    private ExpeditionWeapons() {
    }

    /** Registers item and creative-tab DeferredRegisters on the NeoForge mod event bus. */
    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
    }

    /**
     * Shared target filter: living hostiles that the acting player may attack.
     * Excludes the player, spectators, dead/invulnerable entities, and non-Enemy mobs.
     */
    private static boolean isHostileTarget(ServerPlayer player, LivingEntity candidate) {
        return candidate instanceof Enemy
                && candidate != player
                && candidate.isAlive()
                && !candidate.isSpectator()
                && player.canAttack(candidate);
    }

    /**
     * Starfall Warhammer: right-click to ground-slam every hostile within 4.5 blocks.
     * Deals 10 player-attack damage and throws survivors outward and upward.
     */
    private static final class AstralWarhammerItem extends Item {
        private static final double SLAM_RADIUS = 4.5;
        private static final float SLAM_DAMAGE = 10.0F;
        private static final int SLAM_COOLDOWN_TICKS = 80;
        private static final int SLAM_DURABILITY_COST = 2;

        private AstralWarhammerItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            // Logical client only predicts the swing; the logical server performs the slam once.
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }

            ItemStack stack = serverPlayer.getItemInHand(hand);
            if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.FAIL;
            }

            slamGround(serverLevel, serverPlayer);
            serverPlayer.getCooldowns().addCooldown(stack, SLAM_COOLDOWN_TICKS);
            // The swing succeeded even if no mob stood in range, so the two durability are still spent.
            stack.hurtAndBreak(SLAM_DURABILITY_COST, serverLevel, serverPlayer, item -> { });
            return InteractionResult.SUCCESS;
        }

        private static void slamGround(ServerLevel level, ServerPlayer player) {
            Vec3 origin = player.position();
            double radiusSqr = SLAM_RADIUS * SLAM_RADIUS;
            AABB search = player.getBoundingBox().inflate(SLAM_RADIUS);
            List<LivingEntity> targets = level.getEntitiesOfClass(
                    LivingEntity.class, search, candidate -> isHostileTarget(player, candidate));

            for (LivingEntity target : targets) {
                Vec3 offset = target.position().subtract(origin);
                double distanceSqr = offset.lengthSqr();
                if (distanceSqr > radiusSqr) {
                    continue;
                }

                target.hurtServer(level, level.damageSources().playerAttack(player), SLAM_DAMAGE);
                if (!target.isAlive()) {
                    continue;
                }

                // Radial ground wave: always push away from the caster, even at zero horizontal offset.
                Vec3 radial = new Vec3(offset.x, 0.0, offset.z);
                if (radial.lengthSqr() < 1.0E-6) {
                    Vec3 look = player.getLookAngle();
                    radial = new Vec3(look.x, 0.0, look.z);
                }
                if (radial.lengthSqr() < 1.0E-6) {
                    radial = new Vec3(0.0, 0.0, 1.0);
                }
                radial = radial.normalize();
                double closeness = 1.0 - Math.sqrt(distanceSqr) / SLAM_RADIUS;
                double outwardStrength = 0.75 + 0.45 * closeness;
                double upwardStrength = 0.45 + 0.15 * closeness;
                target.push(radial.x * outwardStrength, upwardStrength, radial.z * outwardStrength);
            }

            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            level.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.25, z, 1, 0.0, 0.0, 0.0, 0.0);

            // Alternating cyan star sparks and pale end-rod motes form an expanding shock ring.
            final int ringPoints = 28;
            for (int i = 0; i < ringPoints; i++) {
                double angle = Math.PI * 2.0 * i / ringPoints;
                double ringRadius = SLAM_RADIUS * ((i & 1) == 0 ? 0.95 : 0.68);
                double px = x + Math.cos(angle) * ringRadius;
                double pz = z + Math.sin(angle) * ringRadius;
                if ((i & 1) == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, y + 0.20, pz, 2, 0.05, 0.02, 0.05, 0.03);
                } else {
                    level.sendParticles(ParticleTypes.END_ROD, px, y + 0.25, pz, 1, 0.02, 0.02, 0.02, 0.02);
                }
            }

            level.playSound(null, x, y, z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.15F, 0.8F);
            level.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 0.75F);
        }
    }

    /**
     * Starfall Staff: right-click to fire an instant 24-block star beam.
     * The first hostile intersected takes 9 player-attack damage; solid blocks stop the beam.
     */
    private static final class StarfallStaffItem extends Item {
        private static final double BEAM_RANGE = 24.0;
        private static final float BEAM_DAMAGE = 9.0F;
        private static final int BEAM_COOLDOWN_TICKS = 30;
        private static final int BEAM_DURABILITY_COST = 1;
        private static final double BEAM_TARGET_MARGIN = 0.30;
        private static final double BEAM_TRAIL_SPACING = 0.55;

        private StarfallStaffItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            // Only the logical server raytraces, damages, spawns particles, and spends durability.
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }

            ItemStack stack = serverPlayer.getItemInHand(hand);
            if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.FAIL;
            }

            fireStarBeam(serverLevel, serverPlayer);
            serverPlayer.getCooldowns().addCooldown(stack, BEAM_COOLDOWN_TICKS);
            stack.hurtAndBreak(BEAM_DURABILITY_COST, serverLevel, serverPlayer, item -> { });
            return InteractionResult.SUCCESS;
        }

        private static void fireStarBeam(ServerLevel level, ServerPlayer player) {
            Vec3 start = player.getEyePosition();
            Vec3 direction = player.getLookAngle().normalize();
            Vec3 maxEnd = start.add(direction.scale(BEAM_RANGE));

            // Stop at the first solid block; fluids do not interrupt starlight.
            BlockHitResult blockHit = level.clip(new ClipContext(
                    start, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 beamEnd = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();

            // Find the nearest hostile whose slightly expanded hitbox intersects the beam segment.
            LivingEntity hitTarget = null;
            Vec3 hitPoint = beamEnd;
            double nearestDistanceSqr = Double.MAX_VALUE;
            AABB search = new AABB(start, beamEnd).inflate(BEAM_TARGET_MARGIN + 0.5);
            List<LivingEntity> candidates = level.getEntitiesOfClass(
                    LivingEntity.class, search, candidate -> isHostileTarget(player, candidate));
            for (LivingEntity candidate : candidates) {
                AABB targetBox = candidate.getBoundingBox().inflate(BEAM_TARGET_MARGIN);
                Optional<Vec3> intersection = targetBox.clip(start, beamEnd);
                if (intersection.isPresent()) {
                    Vec3 point = intersection.get();
                    double distanceSqr = start.distanceToSqr(point);
                    if (distanceSqr < nearestDistanceSqr) {
                        nearestDistanceSqr = distanceSqr;
                        hitTarget = candidate;
                        hitPoint = point;
                    }
                }
            }

            if (hitTarget != null) {
                hitTarget.hurtServer(level, level.damageSources().playerAttack(player), BEAM_DAMAGE);
            }

            // Starlight trail: evenly spaced alternating electric sparks and end-rod motes.
            double beamLength = start.distanceTo(beamEnd);
            int trailPoints = Math.max(1, (int) Math.ceil(beamLength / BEAM_TRAIL_SPACING));
            for (int i = 1; i <= trailPoints; i++) {
                double t = (double) i / trailPoints;
                double px = start.x + (beamEnd.x - start.x) * t;
                double py = start.y + (beamEnd.y - start.y) * t;
                double pz = start.z + (beamEnd.z - start.z) * t;
                if ((i & 1) == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.01, 0.01, 0.01, 0.0);
                } else {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 1, 0.02, 0.02, 0.02, 0.0);
                }
            }

            // Bright impact burst at the hit entity or at the block/range endpoint.
            level.sendParticles(ParticleTypes.END_ROD, hitPoint.x, hitPoint.y, hitPoint.z, 10, 0.10, 0.10, 0.10, 0.04);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitPoint.x, hitPoint.y, hitPoint.z, 8, 0.14, 0.14, 0.14, 0.05);

            level.playSound(null, start.x, start.y, start.z, SoundEvents.ENDER_EYE_LAUNCH, SoundSource.PLAYERS, 1.0F, 1.55F);
            level.playSound(null, start.x, start.y, start.z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.8F, 1.7F);
            level.playSound(null, hitPoint.x, hitPoint.y, hitPoint.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.0F, hitTarget != null ? 1.9F : 1.45F);
        }
    }

    /**
     * Eclipse Scythe: right-click to reap all hostiles within 4 blocks for 7 damage.
     * Each damaged target heals the wielder for 2 health (capped at max health) and,
     * if still alive, receives Wither I for 60 ticks.
     */
    private static final class EclipseScytheItem extends Item {
        private static final double REAP_RADIUS = 4.0;
        private static final float REAP_DAMAGE = 7.0F;
        private static final float REAP_HEAL_PER_TARGET = 2.0F;
        private static final int WITHER_DURATION_TICKS = 60;
        private static final int REAP_COOLDOWN_TICKS = 55;
        private static final int REAP_DURABILITY_COST = 1;

        private EclipseScytheItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            // Client returns SUCCESS for prediction only; effects live exclusively on the server.
            if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
                return InteractionResult.SUCCESS;
            }

            ItemStack stack = serverPlayer.getItemInHand(hand);
            if (serverPlayer.getCooldowns().isOnCooldown(stack)) {
                return InteractionResult.FAIL;
            }

            reap(serverLevel, serverPlayer);
            serverPlayer.getCooldowns().addCooldown(stack, REAP_COOLDOWN_TICKS);
            stack.hurtAndBreak(REAP_DURABILITY_COST, serverLevel, serverPlayer, item -> { });
            return InteractionResult.SUCCESS;
        }

        private static void reap(ServerLevel level, ServerPlayer player) {
            Vec3 origin = player.position();
            double radiusSqr = REAP_RADIUS * REAP_RADIUS;
            AABB search = player.getBoundingBox().inflate(REAP_RADIUS);
            List<LivingEntity> targets = level.getEntitiesOfClass(
                    LivingEntity.class, search, candidate -> isHostileTarget(player, candidate));

            float healingEarned = 0.0F;
            for (LivingEntity target : targets) {
                if (target.position().distanceToSqr(origin) > radiusSqr) {
                    continue;
                }

                boolean damaged = target.hurtServer(level, level.damageSources().playerAttack(player), REAP_DAMAGE);
                if (!damaged) {
                    continue;
                }

                healingEarned += REAP_HEAL_PER_TARGET;
                if (target.isAlive()) {
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_DURATION_TICKS, 0), player);
                }
            }

            if (healingEarned > 0.0F) {
                float missingHealth = player.getMaxHealth() - player.getHealth();
                if (missingHealth > 0.0F) {
                    player.heal(Math.min(healingEarned, missingHealth));
                }
            }

            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();

            // A wide, staggered eclipse ring: sweep arcs, violet witch motes, and sculk soul wisps.
            final int ringPoints = 18;
            for (int i = 0; i < ringPoints; i++) {
                double angle = Math.PI * 2.0 * i / ringPoints;
                double ringRadius = 1.4 + 0.55 * (i % 3);
                double px = x + Math.cos(angle) * ringRadius;
                double pz = z + Math.sin(angle) * ringRadius;
                double py = y + 0.9 + 0.18 * Math.sin(angle * 2.0);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
                if ((i & 1) == 0) {
                    level.sendParticles(ParticleTypes.WITCH, px, py, pz, 2, 0.12, 0.18, 0.12, 0.0);
                } else {
                    level.sendParticles(ParticleTypes.SCULK_SOUL, px, y + 0.65, pz, 1, 0.04, 0.08, 0.04, 0.01);
                }
            }

            level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.55F);
            level.playSound(null, x, y, z, SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 0.9F, 0.65F);
        }
    }
}
