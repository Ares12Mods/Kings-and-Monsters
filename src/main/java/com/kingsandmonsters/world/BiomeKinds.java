package com.kingsandmonsters.world;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.Set;

/**
 * Which biomes count as swamp. No Man's Land turns part of the vanilla swamp into its own swamps,
 * which count too. They are matched by id, so nothing is linked and nothing changes without it.
 */
public final class BiomeKinds {
    private static final Set<ResourceLocation> MODDED_SWAMPS = Set.of(
            ResourceLocation.fromNamespaceAndPath("nomansland", "bayou"),
            ResourceLocation.fromNamespaceAndPath("nomansland", "bog"),
            ResourceLocation.fromNamespaceAndPath("nomansland", "dark_swamp"));

    private BiomeKinds() {
    }

    public static boolean isSwamp(Holder<Biome> biome) {
        return biome.is(Biomes.SWAMP)
                || biome.unwrapKey().map(key -> MODDED_SWAMPS.contains(key.location())).orElse(false);
    }
}
