package com.astralweave.bestiary;

/**
 * Signature combat behaviours used by the Constellation Bestiary.
 *
 * <p>Every species owns exactly one behaviour in {@link ConstellationSpecies}; the shared
 * {@link ConstellationMob} AI executes it on a per-species cooldown. Keeping the contract here
 * documents all twenty-four skills in one place and makes it impossible to register a monster
 * without a designed ability.</p>
 */
public enum ConstellationSkill {
    /** Ember Imp - three homing cinders that ignite their victims. */
    FIREBOLT("三连烬火弹", "Triple Cinder Bolt", 12.0D),
    /** Frost Wisp - a freezing nova that slows everything nearby. */
    FROST_NOVA("霜星新星", "Frost Star Nova", 6.5D),
    /** Storm Herald - lightning that jumps between up to four targets. */
    CHAIN_LIGHTNING("连锁星雷", "Chained Star Lightning", 13.0D),
    /** Venom Stalker - a lingering toxic cloud at the prey's feet. */
    POISON_CLOUD("蚀毒星云", "Venom Nebula", 11.0D),
    /** Void Leaper - blinks behind its prey for a devastating backstab. */
    BLINK_STRIKE("虚空背刺", "Void Backstab", 12.0D),
    /** Grave Summoner - calls two grave-born echoes to its aid. */
    SUMMON("墓星唤灵", "Grave Star Summon", 14.0D),
    /** Crystal Mender - a healing pulse for nearby monsters. */
    HEAL_AURA("晶辉愈合", "Crystal Mending Pulse", 11.0D),
    /** Iron Colossus - a ground-shattering knockback shockwave. */
    SHOCKWAVE("铁穹震击", "Iron Dome Shockwave", 4.2D),
    /** Star Charger - a reckless comet dash that bowls over its target. */
    CHARGE("星彗冲锋", "Comet Charge", 14.0D),
    /** Gravity Weaver - drags prey inward twice, then collapses the well. */
    GRAVITY_WELL("引力星井", "Gravity Starwell", 14.0D),
    /** Chrono Moth - dust that ages prey, slowing them and tiring their arms. */
    CHRONO("时砂鳞粉", "Time-Sand Scales", 13.0D),
    /** Mirror Duelist - teleports to the far side and leaves a delayed mirror slash. */
    MIRROR_DUELIST("镜界双身斩", "Mirror Duel Slash", 8.0D),
    /** Soul Harvester - steals vitality from everything close by. */
    SOUL_DRAIN("噬魂虹吸", "Soul Siphon", 10.0D),
    /** Blood Berserker - passive fury that awakens at low health. */
    BERSERK("血星狂怒", "Blood-Star Fury", 3.0D),
    /** Meteor Shaman - calls a meteor on the target and a second falling star after it. */
    METEOR("双生陨星", "Twin Falling Stars", 16.0D),
    /** Web Spinner - pins prey in place with slowing star-silk. */
    WEB_SNARE("缚星蛛网", "Star-Silk Snare", 11.0D),
    /** Thornwarden - armored bruiser whose hide lashes back at attackers. */
    THORNS("星棘反伤", "Star-Thorn Retaliation", 3.0D),
    /** Sand Assassin - a blinding burst of glass-dust followed by a quick strike. */
    BLIND("灼砂盲袭", "Glass-Dust Blinding", 10.0D),
    /** Solar Oracle - a searing ray that burns every enemy along a line. */
    SOLAR_BEAM("曜日星束", "Solar Star Ray", 15.0D),
    /** Lunar Panther - coils and pounces across the gap onto its prey. */
    POUNCE("月影扑杀", "Moonlit Pounce", 12.0D),
    /** Bog Hydra - a fan of acid globs that pools around its prey. */
    ACID_SPIT("沼泽酸涎", "Bog Acid Spray", 13.0D),
    /** Ash Phoenix - once per life, burns away a killing blow and erupts in flame. */
    REBIRTH("灰烬涅槃", "Ashen Rebirth", 13.0D),
    /** Dream Eater - sends prey drifting upward in a nightmare haze. */
    DREAM("梦魇浮沉", "Nightmare Drift", 13.0D),
    /** Eclipse Warden - three escalating eclipse pulses around the warden. */
    ECLIPSE_VERDICT("蚀界终裁", "Eclipse Verdict", 8.0D);

    private final String zhName;
    private final String enName;
    private final double defaultRange;

    ConstellationSkill(String zhName, String enName, double defaultRange) {
        this.zhName = zhName;
        this.enName = enName;
        this.defaultRange = defaultRange;
    }

    public String zhName() {
        return this.zhName;
    }

    public String enName() {
        return this.enName;
    }

    public double defaultRange() {
        return this.defaultRange;
    }
}
