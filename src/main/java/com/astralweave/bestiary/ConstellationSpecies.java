package com.astralweave.bestiary;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The twenty-four original monsters of the Constellation Bestiary.
 *
 * <p>A species is a data-rich enum constant: id, silhouette family, bespoke skill, stats and
 * natural-spawn weight. Everything else (entity type, egg, loot, spawn placement, renderer) is
 * derived from this table, so adding a species is a single-entry change.</p>
 */
public enum ConstellationSpecies {
    EMBER_IMP("ember_imp", BodyPlan.BIPED, ConstellationSkill.FIREBOLT, 26.0D, 4.0D, 0.29D, 0.0D, 9, 70, 8, true, 0.0D, 0.0D),
    FROST_WISP("frost_wisp", BodyPlan.ORB, ConstellationSkill.FROST_NOVA, 22.0D, 3.5D, 0.27D, 0.0D, 9, 95, 7, false, 0.0D, 0.0D),
    STORM_HERALD("storm_herald", BodyPlan.BIPED, ConstellationSkill.CHAIN_LIGHTNING, 36.0D, 5.0D, 0.28D, 2.0D, 14, 95, 5, false, 0.0D, 0.0D),
    VENOM_STALKER("venom_stalker", BodyPlan.STALKER, ConstellationSkill.POISON_CLOUD, 30.0D, 4.0D, 0.31D, 0.0D, 11, 100, 7, false, 0.0D, 0.0D),
    VOID_LEAPER("void_leaper", BodyPlan.STALKER, ConstellationSkill.BLINK_STRIKE, 34.0D, 6.0D, 0.33D, 0.0D, 13, 85, 6, false, 0.0D, 0.0D),
    GRAVE_SUMMONER("grave_summoner", BodyPlan.BIPED, ConstellationSkill.SUMMON, 38.0D, 4.0D, 0.25D, 1.0D, 15, 180, 3, false, 0.0D, 0.0D),
    CRYSTAL_MENDER("crystal_mender", BodyPlan.BIPED, ConstellationSkill.HEAL_AURA, 44.0D, 3.5D, 0.25D, 3.0D, 15, 140, 4, false, 0.0D, 0.0D),
    IRON_COLOSSUS("iron_colossus", BodyPlan.BRUTE, ConstellationSkill.SHOCKWAVE, 92.0D, 8.0D, 0.20D, 10.0D, 25, 110, 2, false, 0.75D, 1.0D),
    STAR_CHARGER("star_charger", BodyPlan.STALKER, ConstellationSkill.CHARGE, 42.0D, 6.0D, 0.30D, 2.0D, 15, 100, 5, false, 0.25D, 0.0D),
    GRAVITY_WEAVER("gravity_weaver", BodyPlan.BIPED, ConstellationSkill.GRAVITY_WELL, 40.0D, 4.0D, 0.25D, 2.0D, 17, 150, 3, false, 0.0D, 0.0D),
    CHRONO_MOTH("chrono_moth", BodyPlan.FLYER, ConstellationSkill.CHRONO, 26.0D, 3.0D, 0.30D, 0.0D, 12, 130, 6, false, 0.0D, 0.0D),
    MIRROR_DUELIST("mirror_duelist", BodyPlan.BIPED, ConstellationSkill.MIRROR_DUELIST, 38.0D, 5.0D, 0.33D, 2.0D, 16, 120, 4, false, 0.15D, 0.0D),
    SOUL_HARVESTER("soul_harvester", BodyPlan.BIPED, ConstellationSkill.SOUL_DRAIN, 44.0D, 5.0D, 0.29D, 2.0D, 14, 100, 5, false, 0.0D, 0.0D),
    BLOOD_BERSERKER("blood_berserker", BodyPlan.BRUTE, ConstellationSkill.BERSERK, 64.0D, 8.0D, 0.31D, 3.0D, 19, 0, 4, false, 0.30D, 0.0D),
    METEOR_SHAMAN("meteor_shaman", BodyPlan.BIPED, ConstellationSkill.METEOR, 40.0D, 4.0D, 0.25D, 0.0D, 18, 130, 4, false, 0.0D, 0.0D),
    WEB_SPINNER("web_spinner", BodyPlan.STALKER, ConstellationSkill.WEB_SNARE, 32.0D, 4.0D, 0.30D, 1.0D, 12, 90, 6, false, 0.0D, 0.0D),
    THORNWARDEN("thornwarden", BodyPlan.BRUTE, ConstellationSkill.THORNS, 56.0D, 5.0D, 0.24D, 8.0D, 16, 30, 4, false, 0.35D, 0.0D),
    SAND_ASSASSIN("sand_assassin", BodyPlan.STALKER, ConstellationSkill.BLIND, 34.0D, 6.0D, 0.35D, 0.0D, 14, 110, 5, false, 0.0D, 0.0D),
    SOLAR_ORACLE("solar_oracle", BodyPlan.BIPED, ConstellationSkill.SOLAR_BEAM, 46.0D, 5.0D, 0.26D, 2.0D, 19, 100, 3, true, 0.0D, 0.0D),
    LUNAR_PANTHER("lunar_panther", BodyPlan.STALKER, ConstellationSkill.POUNCE, 38.0D, 6.0D, 0.36D, 0.0D, 14, 90, 5, false, 0.0D, 0.0D),
    BOG_HYDRA("bog_hydra", BodyPlan.SERPENT, ConstellationSkill.ACID_SPIT, 58.0D, 6.0D, 0.24D, 4.0D, 20, 80, 3, false, 0.25D, 0.0D),
    ASH_PHOENIX("ash_phoenix", BodyPlan.FLYER, ConstellationSkill.REBIRTH, 46.0D, 6.0D, 0.33D, 2.0D, 22, 140, 3, true, 0.0D, 0.0D),
    DREAM_EATER("dream_eater", BodyPlan.ORB, ConstellationSkill.DREAM, 36.0D, 3.0D, 0.29D, 1.0D, 14, 130, 5, false, 0.0D, 0.0D),
    ECLIPSE_WARDEN("eclipse_warden", BodyPlan.BRUTE, ConstellationSkill.ECLIPSE_VERDICT, 124.0D, 9.0D, 0.27D, 8.0D, 40, 170, 1, false, 0.80D, 1.0D);

    /** Silhouette families shared by the procedural renderer and the hitbox table. */
    public enum BodyPlan {
        BIPED(0.80F, 1.95F, 1.62F),
        BRUTE(1.50F, 2.45F, 2.10F),
        STALKER(1.10F, 1.25F, 0.95F),
        SERPENT(1.80F, 1.55F, 1.25F),
        ORB(0.80F, 1.20F, 0.90F),
        FLYER(1.25F, 1.45F, 1.15F);

        private final float width;
        private final float height;
        private final float eyeHeight;

        BodyPlan(float width, float height, float eyeHeight) {
            this.width = width;
            this.height = height;
            this.eyeHeight = eyeHeight;
        }

        public float width() {
            return this.width;
        }

        public float height() {
            return this.height;
        }

        public float eyeHeight() {
            return this.eyeHeight;
        }

        public boolean hovers() {
            return this == ORB || this == FLYER;
        }
    }

    private static final Map<String, ConstellationSpecies> BY_ID =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(ConstellationSpecies::id, Function.identity()));

    private final String id;
    private final BodyPlan bodyPlan;
    private final ConstellationSkill skill;
    private final double maxHealth;
    private final double attackDamage;
    private final double movementSpeed;
    private final double armor;
    private final int xpReward;
    private final int skillCooldownTicks;
    private final int spawnWeight;
    private final boolean fireImmune;
    private final double knockbackResistance;
    private final double stepHeight;

    ConstellationSpecies(
            String id,
            BodyPlan bodyPlan,
            ConstellationSkill skill,
            double maxHealth,
            double attackDamage,
            double movementSpeed,
            double armor,
            int xpReward,
            int skillCooldownTicks,
            int spawnWeight,
            boolean fireImmune,
            double knockbackResistance,
            double stepHeight) {
        this.id = id;
        this.bodyPlan = bodyPlan;
        this.skill = skill;
        this.maxHealth = maxHealth;
        this.attackDamage = attackDamage;
        this.movementSpeed = movementSpeed;
        this.armor = armor;
        this.xpReward = xpReward;
        this.skillCooldownTicks = skillCooldownTicks;
        this.spawnWeight = spawnWeight;
        this.fireImmune = fireImmune;
        this.knockbackResistance = knockbackResistance;
        this.stepHeight = stepHeight;
    }

    public String id() {
        return this.id;
    }

    public BodyPlan bodyPlan() {
        return this.bodyPlan;
    }

    public ConstellationSkill skill() {
        return this.skill;
    }

    public double maxHealth() {
        return this.maxHealth;
    }

    public double attackDamage() {
        return this.attackDamage;
    }

    public double movementSpeed() {
        return this.movementSpeed;
    }

    public double armor() {
        return this.armor;
    }

    public int xpReward() {
        return this.xpReward;
    }

    public int skillCooldownTicks() {
        return this.skillCooldownTicks;
    }

    public int spawnWeight() {
        return this.spawnWeight;
    }

    public boolean fireImmune() {
        return this.fireImmune;
    }

    public double knockbackResistance() {
        return this.knockbackResistance;
    }

    public double stepHeight() {
        return this.stepHeight;
    }

    public double triggerRange() {
        return this.skill.defaultRange();
    }

    public float width() {
        return this.bodyPlan.width();
    }

    public float height() {
        return this.bodyPlan.height();
    }

    public float eyeHeight() {
        return this.bodyPlan.eyeHeight();
    }

    public static Optional<ConstellationSpecies> byId(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }
}
