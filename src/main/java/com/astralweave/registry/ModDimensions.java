package com.astralweave.registry;

import com.astralweave.AstralWeave;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Resource keys for the Starlit Realm, a new dimension added in 2.0.0. */
public final class ModDimensions {
    private ModDimensions() {
    }

    public static final ResourceKey<Level> ASTRAL_REALM = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(AstralWeave.MODID, "astral_realm"));
}
