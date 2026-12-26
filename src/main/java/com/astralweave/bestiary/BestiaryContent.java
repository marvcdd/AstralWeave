package com.astralweave.bestiary;

import java.util.EnumMap;
import java.util.Map;

import com.astralweave.AstralWeave;
import com.astralweave.projection.Blueprint;
import com.astralweave.projection.BlueprintProjectorItem;
import com.astralweave.projection.MultiblockHologram;
import com.astralweave.registry.ModCreativeTabs;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One-call registration entry point for the Constellation Bestiary and multiblock projection.
 *
 * <p>The mod constructor only needs {@code BestiaryContent.register(modEventBus);}. This class
 * owns every entity type, spawn egg and projector item it creates. Client renderers are bound
 * separately by {@code BestiaryClient} on the client-only event bus.</p>
 */
public final class BestiaryContent {
    public static final String MOD_ID = AstralWeave.MODID;
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    private static final Map<ConstellationSpecies, DeferredHolder<EntityType<?>, EntityType<ConstellationMob>>> MOB_TYPES =
            new EnumMap<>(ConstellationSpecies.class);
    private static final Map<ConstellationSpecies, DeferredItem<SpawnEggItem>> SPAWN_EGGS =
            new EnumMap<>(ConstellationSpecies.class);
    private static final Map<Blueprint, DeferredHolder<EntityType<?>, EntityType<MultiblockHologram>>> HOLOGRAM_TYPES =
            new EnumMap<>(Blueprint.class);

    public static final DeferredHolder<EntityType<?>, EntityType<GraveEcho>> GRAVE_ECHO =
            ENTITY_TYPES.register("grave_echo", () -> EntityType.Builder.of(GraveEcho::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.85F)
                    .eyeHeight(1.55F)
                    .clientTrackingRange(10)
                    .notInPeaceful()
                    .build(entityKey("grave_echo")));

    public static final DeferredItem<BlueprintProjectorItem> STARHAVEN_OBSERVATORY_PROJECTOR = ITEMS.registerItem(
            Blueprint.STARHAVEN_OBSERVATORY.itemId(),
            properties -> new BlueprintProjectorItem(properties, Blueprint.STARHAVEN_OBSERVATORY),
            properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<BlueprintProjectorItem> RESONANCE_ARRAY_PROJECTOR = ITEMS.registerItem(
            Blueprint.RESONANCE_ARRAY.itemId(),
            properties -> new BlueprintProjectorItem(properties, Blueprint.RESONANCE_ARRAY),
            properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<BlueprintProjectorItem> STARWOOD_WAYGATE_PROJECTOR = ITEMS.registerItem(
            Blueprint.STARWOOD_WAYGATE.itemId(),
            properties -> new BlueprintProjectorItem(properties, Blueprint.STARWOOD_WAYGATE),
            properties -> properties.stacksTo(1).rarity(Rarity.EPIC));

    static {
        for (ConstellationSpecies species : ConstellationSpecies.values()) {
            DeferredHolder<EntityType<?>, EntityType<ConstellationMob>> holder = ENTITY_TYPES.register(species.id(), () -> {
                EntityType.Builder<ConstellationMob> builder = EntityType.Builder.of(
                                (EntityType.EntityFactory<ConstellationMob>) (type, level) -> new ConstellationMob(type, level, species),
                                MobCategory.MONSTER)
                        .sized(species.width(), species.height())
                        .eyeHeight(species.eyeHeight())
                        .clientTrackingRange(12)
                        .notInPeaceful();
                if (species.fireImmune()) {
                    builder.fireImmune();
                }
                return builder.build(entityKey(species.id()));
            });
            MOB_TYPES.put(species, holder);
            SPAWN_EGGS.put(species, ITEMS.registerItem(
                    species.id() + "_spawn_egg",
                    SpawnEggItem::new,
                    () -> new Item.Properties().spawnEgg(holder.get())));
        }
        for (Blueprint blueprint : Blueprint.values()) {
            HOLOGRAM_TYPES.put(blueprint, ENTITY_TYPES.register(blueprint.hologramId(), () -> EntityType.Builder.of(
                            (EntityType.EntityFactory<MultiblockHologram>) (type, level) -> {
                                MultiblockHologram hologram = new MultiblockHologram(type, level);
                                hologram.setBlueprint(blueprint);
                                return hologram;
                            },
                            MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build(entityKey(blueprint.hologramId()))));
        }
    }

    private BestiaryContent() {
    }

    private static ResourceKey<EntityType<?>> entityKey(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, name));
    }

    /** Registers all entity types, items, attributes and spawn placements. */
    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(BestiaryContent::registerAttributes);
        modEventBus.addListener(BestiaryContent::registerSpawnPlacements);
        modEventBus.addListener(BestiaryContent::addCreativeTabItems);
    }

    /** Makes the new content reachable in survival-free creative testing without /give. */
    private static void addCreativeTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            for (ConstellationSpecies species : ConstellationSpecies.values()) {
                event.accept(spawnEgg(species).get());
            }
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (Blueprint blueprint : Blueprint.values()) {
                event.accept(projector(blueprint).get());
            }
        } else if (event.getTabKey() == ModCreativeTabs.ASTRAL_WEAVE.getKey()) {
            for (ConstellationSpecies species : ConstellationSpecies.values()) {
                event.accept(spawnEgg(species).get());
            }
            for (Blueprint blueprint : Blueprint.values()) {
                event.accept(projector(blueprint).get());
            }
        }
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        for (ConstellationSpecies species : ConstellationSpecies.values()) {
            event.put(type(species), ConstellationMob.createAttributes(species).build());
        }
        event.put(GRAVE_ECHO.get(), GraveEcho.createAttributes().build());
    }

    private static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        for (ConstellationSpecies species : ConstellationSpecies.values()) {
            event.register(
                    type(species),
                    SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Monster::checkMonsterSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    public static EntityType<ConstellationMob> type(ConstellationSpecies species) {
        return MOB_TYPES.get(species).get();
    }

    public static DeferredItem<SpawnEggItem> spawnEgg(ConstellationSpecies species) {
        return SPAWN_EGGS.get(species);
    }

    public static EntityType<MultiblockHologram> hologramType(Blueprint blueprint) {
        return HOLOGRAM_TYPES.get(blueprint).get();
    }

    public static DeferredItem<BlueprintProjectorItem> projector(Blueprint blueprint) {
        return switch (blueprint) {
            case STARHAVEN_OBSERVATORY -> STARHAVEN_OBSERVATORY_PROJECTOR;
            case RESONANCE_ARRAY -> RESONANCE_ARRAY_PROJECTOR;
            case STARWOOD_WAYGATE -> STARWOOD_WAYGATE_PROJECTOR;
        };
    }

    /** Creates a fresh hologram entity wired to the supplied blueprint (not yet added to the level). */
    public static MultiblockHologram createHologram(ServerLevel level, Blueprint blueprint) {
        MultiblockHologram hologram = new MultiblockHologram(hologramType(blueprint), level);
        hologram.setBlueprint(blueprint);
        return hologram;
    }

    /** Spawns a short-lived grave echo. Returns whether the level accepted the entity. */
    public static boolean spawnGraveEcho(ServerLevel level, double x, double y, double z, LivingEntity target) {
        GraveEcho echo = new GraveEcho(GRAVE_ECHO.get(), level);
        echo.snapTo(x, y, z, 0.0F, 0.0F);
        echo.setTarget(target);
        echo.setPersistenceRequired();
        return level.addFreshEntity(echo);
    }
}
