package com.kingsandmonsters.world;

import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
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
        StructureManager manager = region.getLevel().structureManager().forWorldGenRegion(region);
        int chunkX = pos.getX() >> 4, chunkZ = pos.getZ() >> 4;
        ChunkPos center = region.getCenter();
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                // Only the generating chunk and its neighbours have structure references ready. Asking one
                // farther out, as for a tree a mod places from a neighbouring chunk, halts world generation.
                if (Math.abs(x - center.x) > 1 || Math.abs(z - center.z) > 1) {
                    continue;
                }
                for (StructureStart start : manager.startsForStructure(new ChunkPos(x, z), structure -> {
                    ResourceLocation key = structures.getKey(structure);
                    return key != null && key.getNamespace().equals(KingsAndMonsters.MODID);
                })) {
                    BoundingBox box = start.getBoundingBox();
                    ResourceLocation key = structures.getKey(start.getStructure());
                    int margin = key != null && key.getPath().equals("mud_wallow") ? WALLOW_MARGIN : MARGIN;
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
