package com.astralweave.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A weightless, star-cloaked undead spirit that floats toward prey and strikes with a spectral scythe.
 */
public class AstralWraith extends Monster {
    public AstralWraith(EntityType<? extends AstralWraith> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new WraithMoveControl(this);
        this.setNoGravity(true);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    /**
     * Three-dimensional steering modelled on Vex's movement controller. FlyingPathNavigation supplies
     * waypoints in the air and this controller turns them into thrust, never gravity-bound walking.
     */
    private static final class WraithMoveControl extends MoveControl {
        private final AstralWraith wraith;

        private WraithMoveControl(AstralWraith wraith) {
            super(wraith);
            this.wraith = wraith;
        }

        @Override
        public void tick() {
            if (this.operation != Operation.MOVE_TO) {
                return;
            }

            Vec3 delta = new Vec3(
                    this.wantedX - this.wraith.getX(),
                    this.wantedY - this.wraith.getY(),
                    this.wantedZ - this.wraith.getZ());
            double distance = delta.length();
            if (distance < this.wraith.getBoundingBox().getSize()) {
                this.operation = Operation.WAIT;
                this.wraith.setDeltaMovement(this.wraith.getDeltaMovement().scale(0.5));
                return;
            }

            this.wraith.setDeltaMovement(
                    this.wraith.getDeltaMovement().add(delta.scale(this.speedModifier * 0.05 / distance)));
            if (this.wraith.getTarget() == null) {
                Vec3 travel = this.wraith.getDeltaMovement();
                this.wraith.setYRot(-((float) Mth.atan2(travel.x, travel.z)) * (180.0F / (float) Math.PI));
                this.wraith.yBodyRot = this.wraith.getYRot();
            } else {
                double targetX = this.wraith.getTarget().getX() - this.wraith.getX();
                double targetZ = this.wraith.getTarget().getZ() - this.wraith.getZ();
                this.wraith.setYRot(-((float) Mth.atan2(targetX, targetZ)) * (180.0F / (float) Math.PI));
                this.wraith.yBodyRot = this.wraith.getYRot();
            }
        }
    }
}
