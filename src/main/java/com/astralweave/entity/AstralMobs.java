package com.astralweave.entity;

import com.astralweave.AstralWeave;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registries, attributes and natural-spawn predicates for Astral Weave's monsters.
 *
 * <p>Call {@link #register(IEventBus)} once from the mod's common constructor. Client renderers are
 * auto-discovered separately by the client-only {@code AstralMobsClient} subscriber.</p>
 */
public final class AstralMobs {
    public static final String MOD_ID = AstralWeave.MODID;
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<AstralWraith>> ASTRAL_WRAITH =
            ENTITY_TYPES.register("astral_wraith", () -> EntityType.Builder.of(AstralWraith::new, MobCategory.MONSTER)
                    .sized(0.80F, 2.10F)
                    .eyeHeight(1.65F)
                    .clientTrackingRange(10)
                    .fireImmune()
                    .notInPeaceful()
                    .build(entityKey("astral_wraith")));

    public static final DeferredHolder<EntityType<?>, EntityType<StarCrystalGolem>> STAR_CRYSTAL_GOLEM =
            ENTITY_TYPES.register("star_crystal_golem", () -> EntityType.Builder.of(StarCrystalGolem::new, MobCategory.MONSTER)
                    .sized(1.70F, 2.95F)
                    .eyeHeight(2.45F)
                    .clientTrackingRange(10)
                    .notInPeaceful()
                    .build(entityKey("star_crystal_golem")));

    public static final DeferredItem<SpawnEggItem> ASTRAL_WRAITH_SPAWN_EGG = ITEMS.registerItem(
            "astral_wraith_spawn_egg",
            SpawnEggItem::new,
            () -> new Item.Properties().spawnEgg(ASTRAL_WRAITH.get()));

    public static final DeferredItem<SpawnEggItem> STAR_CRYSTAL_GOLEM_SPAWN_EGG = ITEMS.registerItem(
            "star_crystal_golem_spawn_egg",
            SpawnEggItem::new,
            () -> new Item.Properties().spawnEgg(STAR_CRYSTAL_GOLEM.get()));

    private AstralMobs() {
    }

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, name));
    }

    /**
     * Registers our entity types, spawn eggs, default attributes and spawn placements on the mod event bus.
     * Safe on both the dedicated server and the physical client.
     */
    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(AstralMobs::registerAttributes);
        modEventBus.addListener(AstralMobs::registerSpawnPlacements);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ASTRAL_WRAITH.get(), AstralWraith.createAttributes().build());
        event.put(STAR_CRYSTAL_GOLEM.get(), StarCrystalGolem.createAttributes().build());
    }

    private static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        // A five-argument REPLACE registration supplies the required placement and heightmap for a new type.
        event.register(
                ASTRAL_WRAITH.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(
                STAR_CRYSTAL_GOLEM.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
