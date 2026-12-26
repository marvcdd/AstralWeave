package com.astralweave.bestiary;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shared body and AI for every monster in the Constellation Bestiary.
 *
 * <p>The species enum decides the silhouette, hitbox, attributes and the single bespoke skill
 * executed by {@link #useSkill(ServerLevel, LivingEntity)}. Delayed effects (comet charges,
 * gravity wells, falling stars, mirror echoes and eclipse verdicts) run in
 * {@link #tickTimers(ServerLevel)} so the monster remains dangerous even if its target breaks
 * line of sight mid-cast.</p>
 */
public class ConstellationMob extends Monster {
    private final ConstellationSpecies species;
    private int skillCooldown;
    private int chargeTicks;
    private final Set<UUID> chargeVictims = new HashSet<>();
    private int leapTicks;
    private boolean leapHit;
    private int echoTicks;
    private float echoDamage;
    private int gravityTicks;
    private int meteorTicks;
    private double meteorX;
    private double meteorY;
    private double meteorZ;
    private float meteorDamage;
    private int eclipseTicks;
    private int cloudTicks;
    private double cloudX;
    private double cloudY;
    private double cloudZ;
    private boolean rebirthUsed;
    private boolean berserkActive;

    public ConstellationMob(EntityType<? extends ConstellationMob> entityType, Level level, ConstellationSpecies species) {
        super(entityType, level);
        this.species = species;
        this.skillCooldown = 30 + this.random.nextInt(30);
    }

    public ConstellationSpecies species() {
        return this.species;
    }

    public static AttributeSupplier.Builder createAttributes(ConstellationSpecies species) {
        AttributeSupplier.Builder builder = Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, species.maxHealth())
                .add(Attributes.ATTACK_DAMAGE, species.attackDamage())
                .add(Attributes.MOVEMENT_SPEED, species.movementSpeed())
                .add(Attributes.ARMOR, species.armor())
                .add(Attributes.KNOCKBACK_RESISTANCE, species.knockbackResistance())
                .add(Attributes.FOLLOW_RANGE, 30.0D);
        if (species.stepHeight() > 0.0D) {
            builder.add(Attributes.STEP_HEIGHT, species.stepHeight());
        }
        return builder;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return switch (this.species.bodyPlan()) {
            case BIPED, BRUTE -> SoundEvents.ENDERMAN_AMBIENT;
            case STALKER, SERPENT -> SoundEvents.SPIDER_AMBIENT;
            case ORB, FLYER -> SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM;
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return switch (this.species.bodyPlan()) {
            case BIPED, BRUTE -> SoundEvents.ENDERMAN_HURT;
            case STALKER, SERPENT -> SoundEvents.SPIDER_HURT;
            case ORB, FLYER -> SoundEvents.ALLAY_HURT;
        };
    }

    @Override
    protected SoundEvent getDeathSound() {
        return switch (this.species.bodyPlan()) {
            case BIPED, BRUTE -> SoundEvents.ENDERMAN_DEATH;
            case STALKER, SERPENT -> SoundEvents.SPIDER_DEATH;
            case ORB, FLYER -> SoundEvents.ALLAY_DEATH;
        };
    }

    @Override
    public float getSoundVolume() {
        return 0.8F;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return this.species.spawnWeight() > 1 && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.species.skill() == ConstellationSkill.REBIRTH && !this.rebirthUsed
                && amount > 0.0F && this.getHealth() - amount <= 0.0F) {
            this.rebirthUsed = true;
            float health = this.getHealth();
            float nonLethal = health > 1.0F ? Math.min(amount, health - 1.0F) : health * 0.5F;
            boolean struck = super.hurtServer(level, source, nonLethal);
            if (!struck) {
                this.rebirthUsed = false;
                return false;
            }
            if (!this.isDeadOrDying()) {
                this.setHealth(Math.max(1.0F, Math.min(this.getMaxHealth(), this.getMaxHealth() * 0.55F)));
                this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
                this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160, 0));
                level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.9D, this.getZ(), 55, 0.8D, 0.9D, 0.8D, 0.09D);
                level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 0.6D, this.getZ(), 16, 0.7D, 0.5D, 0.7D, 0.04D);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 1.0D, this.getZ(), 35, 0.5D, 0.7D, 0.5D, 0.06D);
                this.playSound(SoundEvents.BLAZE_SHOOT, 1.3F, 0.6F);
                for (Player player : playersNear(level, this.position(), 5.0D)) {
                    this.hurtWithSkill(level, player, (float) (this.species.attackDamage() * 0.65D), true);
                }
            }
            return true;
        }
        boolean result = super.hurtServer(level, source, amount);
        if (result && this.species.skill() == ConstellationSkill.THORNS
                && source.getEntity() instanceof Player attacker && attacker.isAlive()
                && attacker.distanceToSqr(this) <= 36.0D) {
            float reflected = (float) (this.species.attackDamage() * 0.45D);
            this.hurtWithSkill(level, attacker, reflected, false);
            level.sendParticles(ParticleTypes.CRIT, attacker.getX(), attacker.getY() + 1.0D, attacker.getZ(), 14, 0.35D, 0.45D, 0.35D, 0.07D);
        }
        return result;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        this.tickTimers(level);
        if (this.species.skill() == ConstellationSkill.BERSERK) {
            this.updateBerserk(level);
        }
        if (this.skillCooldown > 0) {
            this.skillCooldown--;
        }
        ConstellationSkill skill = this.species.skill();
        if (skill == ConstellationSkill.BERSERK || skill == ConstellationSkill.THORNS || skill == ConstellationSkill.REBIRTH) {
            return;
        }
        if (this.skillCooldown > 0 || this.chargeTicks > 0 || this.leapTicks > 0
                || this.gravityTicks > 0 || this.meteorTicks > 0 || this.eclipseTicks > 0) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || !this.canUseSkill(target)) {
            return;
        }
        // Short wind-up so a player who creates distance or breaks line of sight can deny the cast.
        if (this.random.nextFloat() < 0.16F) {
            return;
        }
        this.useSkill(level, target);
        this.skillCooldown = this.species.skillCooldownTicks();
    }

    private boolean canUseSkill(LivingEntity target) {
        if (!this.canAttack(target)) {
            return false;
        }
        double range = this.species.triggerRange() + 1.5D;
        if (this.distanceToSqr(target) > range * range) {
            return false;
        }
        return switch (this.species.skill()) {
            case FROST_NOVA, SHOCKWAVE, SOUL_DRAIN, HEAL_AURA, ECLIPSE_VERDICT -> true;
            default -> this.hasLineOfSight(target);
        };
    }

    private void updateBerserk(ServerLevel level) {
        float health = this.getHealth();
        boolean shouldRage = health < this.getMaxHealth() * 0.40F;
        if (!this.berserkActive && shouldRage) {
            this.setBerserk(true);
            this.playSound(SoundEvents.RAVAGER_ROAR, 1.1F, 1.25F);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY() + this.getBbHeight() + 0.4D, this.getZ(), 28, 0.8D, 0.4D, 0.8D, 0.06D);
            level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.2D, this.getZ(), 28, 0.6D, 0.8D, 0.6D, 0.08D);
        } else if (this.berserkActive && health > this.getMaxHealth() * 0.55F) {
            this.setBerserk(false);
        }
    }

    private void setBerserk(boolean berserk) {
        this.berserkActive = berserk;
        AttributeInstance attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.setBaseValue(this.species.attackDamage() * (berserk ? 1.5D : 1.0D));
        }
    }

    private void tickTimers(ServerLevel level) {
        if (this.cloudTicks > 0) {
            this.cloudTicks--;
            if (this.cloudTicks % 10 == 0) {
                Vec3 cloud = new Vec3(this.cloudX, this.cloudY, this.cloudZ);
                for (Player player : playersNear(level, cloud, 4.2D)) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 70, 1));
                }
                level.sendParticles(ParticleTypes.WITCH, this.cloudX, this.cloudY + 0.8D, this.cloudZ, 16, 1.6D, 0.4D, 1.6D, 0.02D);
                level.sendParticles(ParticleTypes.ITEM_SLIME, this.cloudX, this.cloudY + 0.5D, this.cloudZ, 10, 1.5D, 0.3D, 1.5D, 0.03D);
            }
        }
        if (this.chargeTicks > 0) {
            this.chargeTicks--;
            AABB sweep = this.getBoundingBox().inflate(0.8D, 0.2D, 0.8D);
            for (Player player : level.getEntitiesOfClass(Player.class, sweep, Player::isAlive)) {
                if (!this.chargeVictims.add(player.getUUID())) {
                    continue;
                }
                this.hurtWithSkill(level, player, (float) (this.species.attackDamage() * 1.0D), false);
                player.knockback(0.65D, this.getX() - player.getX(), this.getZ() - player.getZ());
                level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0D, player.getZ(), 16, 0.35D, 0.35D, 0.35D, 0.08D);
            }
            if (this.chargeTicks == 0) {
                this.chargeVictims.clear();
            }
        }
        if (this.leapTicks > 0) {
            this.leapTicks--;
            LivingEntity target = this.getTarget();
            if (!this.leapHit && target != null && target.isAlive() && this.distanceToSqr(target) <= 8.0D) {
                this.leapHit = true;
                this.hurtWithSkill(level, target, (float) (this.species.attackDamage() * 1.35D), false);
                target.knockback(0.55D, this.getX() - target.getX(), this.getZ() - target.getZ());
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(), 6, 0.4D, 0.3D, 0.4D, 0.02D);
            }
        }
        if (this.echoTicks > 0) {
            this.echoTicks--;
            if (this.echoTicks == 0) {
                LivingEntity target = this.getTarget();
                if (target != null && target.isAlive() && this.distanceToSqr(target) <= 144.0D) {
                    this.hurtWithSkill(level, target, this.echoDamage, false);
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ(), 8, 0.45D, 0.35D, 0.45D, 0.02D);
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY() + 1.0D, target.getZ(), 18, 0.4D, 0.7D, 0.4D, 0.06D);
                    this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.25F);
                }
            }
        }
        if (this.gravityTicks > 0) {
            this.gravityTicks--;
            if (this.gravityTicks == 12) {
                this.pullPlayers(level, 7.5D, 0.55D);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 1.0D, this.getZ(), 30, 1.2D, 0.9D, 1.2D, 0.08D);
            } else if (this.gravityTicks == 0) {
                Vec3 center = this.position();
                this.impactArea(level, center, 5.2D, (float) (this.species.attackDamage() * 0.9D), false);
                level.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.5D, center.z, 42, 1.4D, 0.3D, 1.4D, 0.13D);
                level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.4D, center.z, 4, 1.2D, 0.1D, 1.2D, 0.0D);
                this.playSound(SoundEvents.RAVAGER_ROAR, 1.0F, 0.7F);
            }
        }
        if (this.meteorTicks > 0) {
            this.meteorTicks--;
            Vec3 falling = new Vec3(this.meteorX, this.meteorY + this.meteorTicks * 0.38D, this.meteorZ);
            level.sendParticles(ParticleTypes.FLAME, falling.x, falling.y, falling.z, 2, 0.16D, 0.16D, 0.16D, 0.02D);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, falling.x, falling.y, falling.z, 1, 0.12D, 0.12D, 0.12D, 0.01D);
            if (this.meteorTicks == 0) {
                Vec3 impact = new Vec3(this.meteorX, this.meteorY, this.meteorZ);
                this.impactArea(level, impact, 3.4D, this.meteorDamage, true);
                level.sendParticles(ParticleTypes.FLAME, impact.x, impact.y + 0.3D, impact.z, 48, 1.8D, 0.35D, 1.8D, 0.08D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, impact.x, impact.y + 0.2D, impact.z, 24, 1.6D, 0.3D, 1.6D, 0.04D);
                level.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y + 0.3D, impact.z, 3, 0.8D, 0.1D, 0.8D, 0.0D);
                this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.1F, 1.15F);
            }
        }
        if (this.eclipseTicks > 0) {
            this.eclipseTicks--;
            if (this.eclipseTicks == 20 || this.eclipseTicks == 0) {
                this.eclipsePulse(level, false);
            }
        }
    }

    private void useSkill(ServerLevel level, LivingEntity target) {
        switch (this.species.skill()) {
            case FIREBOLT -> {
                Vec3 aim = target.getEyePosition().subtract(this.getEyePosition()).normalize();
                for (int i = -1; i <= 1; i++) {
                    Vec3 dir = rotateYaw(aim, i * 0.13D);
                    for (int step = 1; step <= 9; step++) {
                        Vec3 p = this.getEyePosition().add(dir.scale(step * 0.65D));
                        level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.03D, 0.03D, 0.03D, 0.005D);
                    }
                }
                this.impactArea(level, target.position(), 3.2D, (float) (this.species.attackDamage() * 0.72D), true);
                level.sendParticles(ParticleTypes.SMALL_FLAME, target.getX(), target.getY() + 0.3D, target.getZ(), 22, 1.3D, 0.2D, 1.3D, 0.05D);
                this.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.15F);
            }
            case FROST_NOVA -> {
                Vec3 center = this.position();
                this.impactArea(level, center, 6.5D, (float) (this.species.attackDamage() * 0.65D), false);
                for (Player player : playersNear(level, center, 6.5D)) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 2));
                    player.setTicksFrozen(Math.max(player.getTicksFrozen(), 100));
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 0.8D, center.z, 70, 3.2D, 0.9D, 3.2D, 0.06D);
                level.sendParticles(ParticleTypes.GLOW, center.x, center.y + 1.0D, center.z, 36, 2.2D, 0.6D, 2.2D, 0.04D);
                this.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 0.55F);
            }
            case CHAIN_LIGHTNING -> {
                Set<UUID> struck = new HashSet<>();
                LivingEntity current = target;
                struck.add(target.getUUID());
                for (int jump = 0; jump < 4 && current != null; jump++) {
                    float damage = (float) (this.species.attackDamage() * (jump == 0 ? 0.9D : 0.62D));
                    this.hurtWithSkill(level, current, damage, false);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, current.getX(), current.getY() + current.getBbHeight() * 0.55D, current.getZ(), 16, 0.45D, 0.6D, 0.45D, 0.1D);
                    if (jump == 3) {
                        break;
                    }
                    Player next = null;
                    double best = 8.0D * 8.0D;
                    for (Player candidate : playersNear(level, current.position(), 8.0D)) {
                        if (struck.contains(candidate.getUUID())) {
                            continue;
                        }
                        double distance = candidate.distanceToSqr(current);
                        if (distance < best) {
                            best = distance;
                            next = candidate;
                        }
                    }
                    if (next == null) {
                        break;
                    }
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, (current.getX() + next.getX()) * 0.5D, (current.getY() + next.getY()) * 0.5D + 1.0D, (current.getZ() + next.getZ()) * 0.5D, 12, 0.6D, 0.3D, 0.6D, 0.12D);
                    struck.add(next.getUUID());
                    current = next;
                }
                this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.75F, 1.45F);
            }
            case POISON_CLOUD -> {
                this.cloudX = target.getX();
                this.cloudY = target.getY();
                this.cloudZ = target.getZ();
                this.cloudTicks = 70;
                this.impactArea(level, target.position(), 4.2D, (float) (this.species.attackDamage() * 0.35D), false);
                for (Player player : playersNear(level, target.position(), 4.2D)) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 90, 1));
                }
                level.sendParticles(ParticleTypes.WITCH, this.cloudX, this.cloudY + 0.8D, this.cloudZ, 32, 1.8D, 0.5D, 1.8D, 0.04D);
                this.playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.65F);
            }
            case BLINK_STRIKE -> {
                Vec3 look = target.getLookAngle();
                double destX = target.getX() - look.x * 1.9D;
                double destZ = target.getZ() - look.z * 1.9D;
                Vec3 from = this.position();
                if (!this.teleportTo(level, destX, target.getY(), destZ, Set.of(), target.getYRot(), 0.0F, false)) {
                    this.teleportTo(level, target.getX() + look.z * 1.9D, target.getY(), target.getZ() - look.x * 1.9D, Set.of(), target.getYRot(), 0.0F, false);
                }
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1.0D, from.z, 26, 0.45D, 0.7D, 0.45D, 0.07D);
                level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0D, this.getZ(), 26, 0.45D, 0.7D, 0.45D, 0.07D);
                this.hurtWithSkill(level, target, (float) (this.species.attackDamage() * 1.3D), false);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0D, target.getZ(), 5, 0.3D, 0.3D, 0.3D, 0.02D);
                this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.25F);
            }
            case SUMMON -> {
                double angle = this.random.nextDouble() * Math.PI * 2.0D;
                for (int i = 0; i < 2; i++) {
                    double a = angle + i * Math.PI;
                    double x = this.getX() + Math.cos(a) * 2.1D;
                    double z = this.getZ() + Math.sin(a) * 2.1D;
                    if (BestiaryContent.spawnGraveEcho(level, x, this.getY(), z, target)) {
                        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, this.getY() + 0.8D, z, 24, 0.4D, 0.7D, 0.4D, 0.06D);
                        level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, this.getY() + 0.8D, z, 20, 0.35D, 0.6D, 0.35D, 0.06D);
                    }
                }
                this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.1F, 0.65F);
            }
            case HEAL_AURA -> {
                List<ConstellationMob> allies = level.getEntitiesOfClass(ConstellationMob.class, this.getBoundingBox().inflate(10.0D), mob -> mob.isAlive());
                for (ConstellationMob ally : allies) {
                    ally.heal((float) (ally.getMaxHealth() * 0.16F));
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
                    level.sendParticles(ParticleTypes.HEART, ally.getX(), ally.getY() + ally.getBbHeight() + 0.35D, ally.getZ(), 5, 0.35D, 0.25D, 0.35D, 0.02D);
                }
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.1D, this.getZ(), 30, 1.1D, 0.7D, 1.1D, 0.04D);
                this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F, 0.8F);
            }
            case SHOCKWAVE -> {
                Vec3 center = this.position();
                this.impactArea(level, center, 5.2D, (float) (this.species.attackDamage() * 0.85D), false);
                for (Player player : playersNear(level, center, 5.2D)) {
                    player.knockback(0.9D, player.getX() - this.getX(), player.getZ() - this.getZ());
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
                }
                level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.25D, center.z, 55, 2.4D, 0.16D, 2.4D, 0.05D);
                level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 0.35D, center.z, 32, 2.2D, 0.2D, 2.2D, 0.1D);
                level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.3D, center.z, 4, 1.6D, 0.08D, 1.6D, 0.0D);
                this.playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.75F);
            }
            case CHARGE -> {
                Vec3 delta = target.position().subtract(this.position());
                double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                if (horizontal < 1.0E-4D) {
                    return;
                }
                this.setDeltaMovement(delta.x / horizontal * 1.55D, 0.12D, delta.z / horizontal * 1.55D);
                this.chargeVictims.clear();
                this.chargeTicks = 10;
                level.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 0.6D, this.getZ(), 18, 0.45D, 0.45D, 0.45D, 0.08D);
                this.playSound(SoundEvents.RAVAGER_ATTACK, 1.1F, 1.35F);
            }
            case GRAVITY_WELL -> {
                this.gravityTicks = 24;
                this.pullPlayers(level, 7.5D, 0.5D);
                level.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0D, this.getZ(), 45, 2.6D, 1.0D, 2.6D, 0.12D);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 1.0D, this.getZ(), 30, 1.5D, 0.9D, 1.5D, 0.08D);
                this.playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.2F, 0.65F);
            }
            case CHRONO -> {
                Vec3 center = target.position();
                this.impactArea(level, center, 5.0D, (float) (this.species.attackDamage() * 0.45D), false);
                for (Player player : playersNear(level, center, 5.0D)) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 2));
                    player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 160, 1));
                }
                level.sendParticles(ParticleTypes.ENCHANT, center.x, center.y + 0.9D, center.z, 46, 1.8D, 0.7D, 1.8D, 0.16D);
                level.sendParticles(ParticleTypes.WITCH, center.x, center.y + 0.7D, center.z, 22, 1.7D, 0.5D, 1.7D, 0.03D);
                this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F, 0.45F);
            }
            case MIRROR_DUELIST -> {
                Vec3 look = target.getLookAngle();
                double side = this.random.nextBoolean() ? 1.9D : -1.9D;
                Vec3 from = this.position();
                Vec3 dest = new Vec3(target.getX() - look.z * side, target.getY(), target.getZ() + look.x * side);
                this.teleportTo(level, dest.x, dest.y, dest.z, Set.of(), target.getYRot() + 180.0F, 0.0F, false);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1.0D, from.z, 22, 0.4D, 0.7D, 0.4D, 0.06D);
                level.sendParticles(ParticleTypes.GLOW, dest.x, dest.y + 1.0D, dest.z, 22, 0.4D, 0.7D, 0.4D, 0.04D);
                this.hurtWithSkill(level, target, (float) (this.species.attackDamage() * 1.05D), false);
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                this.echoTicks = 10;
                this.echoDamage = (float) (this.species.attackDamage() * 0.85D);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0D, target.getZ(), 5, 0.35D, 0.3D, 0.35D, 0.02D);
                this.playSound(SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.0F);
            }
            case SOUL_DRAIN -> {
                float drained = 0.0F;
                for (Player player : playersNear(level, this.position(), 9.5D)) {
                    if (this.hurtWithSkill(level, player, (float) (this.species.attackDamage() * 0.55D), false)) {
                        drained += 1.0F;
                    }
                    level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.1D, player.getZ(), 12, 0.36D, 0.55D, 0.36D, 0.05D);
                    level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1.0D, player.getZ(), 6, 0.3D, 0.45D, 0.3D, 0.03D);
                }
                if (drained > 0.0F) {
                    this.heal(Math.min(8.0F, drained * 2.0F));
                    level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 1.0D, this.getZ(), 24, 0.55D, 0.7D, 0.55D, 0.05D);
                }
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 1.0D, this.getZ(), 22, 1.7D, 0.9D, 1.7D, 0.09D);
                this.playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.0F, 1.25F);
            }
            case BERSERK -> {
                // Passive: handled by hurtServer/tick timers.
            }
            case METEOR -> {
                Vec3 first = target.position();
                this.impactArea(level, first, 3.2D, (float) (this.species.attackDamage() * 0.9D), true);
                level.sendParticles(ParticleTypes.FLAME, first.x, first.y + 0.3D, first.z, 50, 1.8D, 0.4D, 1.8D, 0.08D);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, first.x, first.y + 0.2D, first.z, 24, 1.7D, 0.35D, 1.7D, 0.04D);
                level.sendParticles(ParticleTypes.EXPLOSION, first.x, first.y + 0.3D, first.z, 3, 0.8D, 0.1D, 0.8D, 0.0D);
                this.meteorX = first.x + (this.random.nextDouble() - 0.5D) * 5.0D;
                this.meteorY = first.y;
                this.meteorZ = first.z + (this.random.nextDouble() - 0.5D) * 5.0D;
                this.meteorDamage = (float) (this.species.attackDamage() * 0.8D);
                this.meteorTicks = 24;
                this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.25F, 0.65F);
            }
            case WEB_SNARE -> {
                Vec3 center = target.position();
                this.impactArea(level, center, 4.2D, (float) (this.species.attackDamage() * 0.35D), false);
                for (Player player : playersNear(level, center, 4.2D)) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 4));
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                }
                level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 0.5D, center.z, 34, 1.6D, 0.4D, 1.6D, 0.02D);
                level.sendParticles(ParticleTypes.ITEM_SLIME, center.x, center.y + 0.6D, center.z, 18, 1.5D, 0.35D, 1.5D, 0.04D);
                this.playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 1.35F);
            }
            case THORNS -> {
                // Passive: handled in hurtServer.
            }
            case BLIND -> {
                Vec3 center = target.position();
                this.hurtWithSkill(level, target, (float) (this.species.attackDamage() * 1.15D), false);
                target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0));
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
                level.sendParticles(ParticleTypes.CLOUD, center.x, center.y + 1.0D, center.z, 36, 1.1D, 0.7D, 1.1D, 0.08D);
                level.sendParticles(ParticleTypes.WITCH, center.x, center.y + 1.0D, center.z, 22, 1.0D, 0.6D, 1.0D, 0.05D);
                this.playSound(SoundEvents.PHANTOM_BITE, 1.0F, 1.2F);
            }
            case SOLAR_BEAM -> {
                Vec3 start = this.getEyePosition();
                Vec3 end = target.getEyePosition();
                Vec3 delta = end.subtract(start);
                if (delta.lengthSqr() < 1.0E-4D) {
                    return;
                }
                Vec3 dir = delta.normalize();
                double length = Math.min(20.0D, start.distanceTo(end) + 2.0D);
                Vec3 far = start.add(dir.scale(length));
                for (double d = 0.0D; d <= length; d += 0.4D) {
                    Vec3 p = start.add(dir.scale(d));
                    level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
                    if (((int) (d * 10.0D)) % 8 == 0) {
                        level.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
                    }
                }
                for (Player player : level.players()) {
                    if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(this) > 28.0D * 28.0D) {
                        continue;
                    }
                    Vec3 torso = player.position().add(0.0D, player.getBbHeight() * 0.55D, 0.0D);
                    if (distanceToSegmentSqr(torso, start, far) <= 1.2D * 1.2D) {
                        this.hurtWithSkill(level, player, (float) (this.species.attackDamage() * 0.95D), true);
                        level.sendParticles(ParticleTypes.FLAME, torso.x, torso.y, torso.z, 16, 0.35D, 0.55D, 0.35D, 0.05D);
                    }
                }
                this.playSound(SoundEvents.BLAZE_SHOOT, 1.25F, 1.15F);
            }
            case POUNCE -> {
                Vec3 delta = target.position().subtract(this.position());
                double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
                if (horizontal < 0.05D) {
                    return;
                }
                double speed = Mth.clamp(horizontal * 0.13D + 0.32D, 0.45D, 1.35D);
                this.setDeltaMovement(delta.x / horizontal * speed, 0.48D + Math.min(horizontal, 10.0D) * 0.024D, delta.z / horizontal * speed);
                this.leapTicks = 32;
                this.leapHit = false;
                level.sendParticles(ParticleTypes.GLOW, this.getX(), this.getY() + 0.4D, this.getZ(), 26, 0.55D, 0.25D, 0.55D, 0.05D);
                level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2D, this.getZ(), 14, 0.5D, 0.12D, 0.5D, 0.03D);
                this.playSound(SoundEvents.RAVAGER_ATTACK, 1.0F, 1.5F);
            }
            case ACID_SPIT -> {
                Vec3 center = target.position();
                Vec3 toward = center.subtract(this.position());
                Vec3 side = new Vec3(-toward.z, 0.0D, toward.x);
                if (side.lengthSqr() > 1.0E-4D) {
                    side = side.normalize();
                } else {
                    side = Vec3.ZERO;
                }
                for (int i = -1; i <= 1; i++) {
                    double ox = side.x * i * 1.55D;
                    double oz = side.z * i * 1.55D;
                    AreaEffectCloud cloud = new AreaEffectCloud(level, center.x + ox, center.y + 0.08D, center.z + oz);
                    cloud.setOwner(this);
                    cloud.setRadius(2.35F);
                    cloud.setDuration(75);
                    cloud.setWaitTime(8 + Math.abs(i) * 4);
                    cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                    level.addFreshEntity(cloud);
                    Vec3 dest = new Vec3(center.x + ox, center.y + 0.25D, center.z + oz);
                    for (int step = 1; step <= 9; step++) {
                        double t = step / 9.0D;
                        Vec3 p = this.getEyePosition().lerp(dest, t).add(0.0D, Math.sin(t * Math.PI) * 1.4D, 0.0D);
                        level.sendParticles(ParticleTypes.ITEM_SLIME, p.x, p.y, p.z, 1, 0.06D, 0.06D, 0.06D, 0.01D);
                    }
                }
                this.hurtWithSkill(level, target, (float) (this.species.attackDamage() * 0.4D), false);
                this.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 0.6F);
            }
            case REBIRTH -> {
                // Passive: handled in hurtServer.
            }
            case DREAM -> {
                Vec3 center = target.position();
                this.impactArea(level, center, 5.0D, (float) (this.species.attackDamage() * 0.45D), false);
                for (Player player : playersNear(level, center, 5.0D)) {
                    player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 70, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0));
                }
                level.sendParticles(ParticleTypes.PORTAL, center.x, center.y + 1.0D, center.z, 45, 2.1D, 0.9D, 2.1D, 0.12D);
                level.sendParticles(ParticleTypes.SCULK_SOUL, center.x, center.y + 1.0D, center.z, 24, 1.7D, 0.8D, 1.7D, 0.05D);
                this.playSound(SoundEvents.SHULKER_TELEPORT, 1.2F, 0.7F);
            }
            case ECLIPSE_VERDICT -> {
                this.eclipseTicks = 40;
                this.eclipsePulse(level, true);
            }
        }
    }

    private void eclipsePulse(ServerLevel level, boolean first) {
        Vec3 center = this.position();
        float damage = (float) (this.species.attackDamage() * (first ? 0.9D : 0.55D));
        this.impactArea(level, center, 8.5D, damage, false);
        if (first) {
            for (Player player : playersNear(level, center, 8.5D)) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 1));
                player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
            }
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y + 1.0D, center.z, 80, 4.2D, 0.7D, 4.2D, 0.09D);
            level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y + 1.0D, center.z, 50, 3.8D, 0.9D, 3.8D, 0.08D);
            this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.1F, 0.8F);
        } else {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y + 1.0D, center.z, 65, 4.0D, 0.8D, 4.0D, 0.1D);
            level.sendParticles(ParticleTypes.SOUL, center.x, center.y + 1.0D, center.z, 42, 3.5D, 0.7D, 3.5D, 0.08D);
            level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.6D, center.z, 4, 3.0D, 0.2D, 3.0D, 0.0D);
            this.playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 0.6F);
        }
    }

    private void pullPlayers(ServerLevel level, double radius, double strength) {
        Vec3 center = this.position().add(0.0D, 0.9D, 0.0D);
        for (Player player : playersNear(level, this.position(), radius)) {
            Vec3 delta = center.subtract(player.position().add(0.0D, 0.8D, 0.0D));
            if (delta.lengthSqr() < 0.01D) {
                continue;
            }
            Vec3 pull = delta.normalize().multiply(strength, Math.min(0.28D, strength * 0.45D), strength);
            player.setDeltaMovement(player.getDeltaMovement().add(pull));
            player.hurtMarked = true;
            level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 0.6D, player.getZ(), 4, 0.25D, 0.35D, 0.25D, 0.03D);
        }
    }

    private void impactArea(ServerLevel level, Vec3 center, double radius, float damage, boolean ignite) {
        for (Player player : playersNear(level, center, radius)) {
            this.hurtWithSkill(level, player, damage, ignite);
        }
    }

    private boolean hurtWithSkill(ServerLevel level, LivingEntity victim, float amount, boolean ignite) {
        if (victim == this || !victim.isAlive()) {
            return false;
        }
        if (victim instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        boolean hurt = victim.hurtServer(level, level.damageSources().indirectMagic(this, this), amount);
        if (hurt && ignite) {
            victim.igniteForSeconds(4.0F);
        }
        return hurt;
    }

    private static List<Player> playersNear(ServerLevel level, Vec3 center, double radius) {
        double r2 = radius * radius;
        AABB area = new AABB(center.x - radius, center.y - radius, center.z - radius, center.x + radius, center.y + radius, center.z + radius);
        List<Player> found = new ArrayList<>();
        for (Player player : level.getEntitiesOfClass(Player.class, area, Player::isAlive)) {
            if (!player.isSpectator() && player.position().distanceToSqr(center) <= r2) {
                found.add(player);
            }
        }
        found.sort(Comparator.comparingDouble(player -> player.distanceToSqr(center)));
        return found;
    }

    private static Vec3 rotateYaw(Vec3 direction, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3(direction.x * cos - direction.z * sin, direction.y, direction.x * sin + direction.z * cos);
    }

    private static double distanceToSegmentSqr(Vec3 point, Vec3 start, Vec3 end) {
        Vec3 segment = end.subtract(start);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0E-7D) {
            return point.distanceToSqr(start);
        }
        double t = Mth.clamp(point.subtract(start).dot(segment) / lengthSqr, 0.0D, 1.0D);
        return point.distanceToSqr(start.add(segment.scale(t)));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("SkillCooldown", this.skillCooldown);
        output.putBoolean("RebirthUsed", this.rebirthUsed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.skillCooldown = input.getIntOr("SkillCooldown", 30);
        this.rebirthUsed = input.getBooleanOr("RebirthUsed", false);
    }
}
