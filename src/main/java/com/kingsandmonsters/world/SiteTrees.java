package com.kingsandmonsters.world;

import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.Set;

/**
 * Stops trees and boulders being placed against our structures during world generation. Cutting them away
 * afterwards left half trees behind wherever canopies touched.
 */
public final class SiteTrees {
    /** Wider than the widest grading around a site, so no trunk or canopy stands where ground is reshaped. */
    private static final int MARGIN = 14;
    /** Boar wallows sit among the trees on purpose, so only their own ground is kept clear. */
    private static final int WALLOW_MARGIN = 2;
    /** How far from the generating chunk structure starts can be read. */
    private static final int STARTS_REACH = 8;
    /** Tree shapes of other mods that are not vanilla tree features. */
    private static final Set<ResourceLocation> MODDED_TREES = Set.of(
            ResourceLocation.fromNamespaceAndPath("nomansland", "fallen_tree"),
            ResourceLocation.fromNamespaceAndPath("nomansland", "ancient_tree"),
            ResourceLocation.fromNamespaceAndPath("wildscapes", "template_tree"),
            ResourceLocation.fromNamespaceAndPath("wildscapes", "cypress_tree"));

    private SiteTrees() {
    }

    /** Trees, and No Man's Land's rocks and boulders, which stand high enough to fill a courtyard. */
    public static boolean isObstacle(ConfiguredFeature<?, ?> configured, WorldGenRegion region) {
        if (isTree(configured.feature())) {
            return true;
        }
        ResourceLocation id = region.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getKey(configured);
        return id != null && id.getNamespace().equals("nomansland")
                && (id.getPath().startsWith("crag_rock") || id.getPath().endsWith("boulder"));
    }

    public static boolean isTree(Feature<?> feature) {
        if (feature instanceof TreeFeature || feature instanceof AbstractHugeMushroomFeature) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.FEATURE.getKey(feature);
        return id != null && MODDED_TREES.contains(id);
    }

    public static boolean isBesideSite(WorldGenRegion region, BlockPos pos) {
        var structures = region.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkPos center = region.getCenter();
        // Read each site from the chunk it starts in. Those are ready this far out, whereas structure
        // references are only ready next to the generating chunk, and mods place trees from farther off.
        for (int x = center.x - STARTS_REACH; x <= center.x + STARTS_REACH; x++) {
            for (int z = center.z - STARTS_REACH; z <= center.z + STARTS_REACH; z++) {
                for (var entry : region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) {
                    ResourceLocation key = structures.getKey(entry.getKey());
                    StructureStart start = entry.getValue();
                    if (key == null || !key.getNamespace().equals(KingsAndMonsters.MODID) || !start.isValid()) {
                        continue;
                    }
                    BoundingBox box = start.getBoundingBox();
                    int margin = key.getPath().equals("mud_wallow") ? WALLOW_MARGIN : MARGIN;
                    if (pos.getX() >= box.minX() - margin && pos.getX() <= box.maxX() + margin
                            && pos.getZ() >= box.minZ() - margin && pos.getZ() <= box.maxZ() + margin) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
