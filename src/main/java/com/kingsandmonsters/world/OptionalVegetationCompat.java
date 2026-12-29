package com.kingsandmonsters.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/**
 * Optional vegetation recognized by structure cleanup without linking against other mods. Blocks are
 * looked up by id in the live registry, so everything here is simply empty when the other mod is
 * absent and structures behave exactly as they do without it.
 */
final class OptionalVegetationCompat {
    private static final ResourceLocation NO_MANS_LAND_CUT_VINE =
            ResourceLocation.fromNamespaceAndPath("nomansland", "cut_vine");
    private static final ResourceLocation NO_MANS_LAND_SHELF_MUSHROOM_BLOCK =
            ResourceLocation.fromNamespaceAndPath("nomansland", "shelf_mushroom_block");

    /**
     * Wildscapes decorates the vanilla swamp after structures are placed: duckweed and rushes along
     * the water, hanging moss and moss carpet, glowing mushrooms, and cypress trees standing on land
     * and in the shallows. Small plants are cleared like any other undergrowth near a structure,
     * and cypress is cleared like any other tree.
     */
    private static final String WILDSCAPES = "wildscapes";
    private static final String[] WILDSCAPES_PLANTS = {
            "duckweed", "rushes", "short_rushes", "moss_carpet", "hanging_moss",
            "luminous_mushroom", "shelf_luminous_mushroom", "cypress_sapling"
    };
    private static final String[] WILDSCAPES_TREE_BLOCKS = {
            "cypress_log", "cypress_wood", "stripped_cypress_log", "stripped_cypress_wood", "cypress_leaves"
    };

    private static final String NO_MANS_LAND = "nomansland";
    /** Modded ground cover that has a thin shape, so the empty-collision check below misses it. */
    private static final Set<String> THIN_DECORATION = Set.of(
            "duckweed", "water_mosaic", "pebbles", "seashells", "moss_carpet", "apple", "pear");

    private static volatile boolean resolved;
    private static Block noMansLandCutVine;
    private static Block noMansLandShelfMushroomBlock;
    private static Set<Block> wildscapesPlants = Set.of();
    private static Set<Block> wildscapesTreeBlocks = Set.of();

    private OptionalVegetationCompat() {
    }

    static boolean isCutVine(BlockState state) {
        resolveBlocks();
        return noMansLandCutVine != null && state.is(noMansLandCutVine);
    }

    static boolean isShelfMushroomBlock(BlockState state) {
        resolveBlocks();
        return noMansLandShelfMushroomBlock != null && state.is(noMansLandShelfMushroomBlock);
    }

    /** Rushes, duckweed, moss, glowing mushrooms and saplings from Wildscapes. */
    static boolean isWildscapesPlant(BlockState state) {
        resolveBlocks();
        return !wildscapesPlants.isEmpty() && wildscapesPlants.contains(state.getBlock());
    }

    /** Cypress logs, wood and leaves from Wildscapes. */
    static boolean isWildscapesTreeBlock(BlockState state) {
        resolveBlocks();
        return !wildscapesTreeBlocks.isEmpty() && wildscapesTreeBlocks.contains(state.getBlock());
    }

    private static boolean isFromSupportedMod(BlockState state) {
        String namespace = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
        return namespace.equals(NO_MANS_LAND) || namespace.equals(WILDSCAPES);
    }

    /** No Man's Land and Wildscapes grasses, flowers, mushrooms, reeds, pebbles and fruit. */
    static boolean isModPlant(BlockState state) {
        if (!isFromSupportedMod(state) || state.hasBlockEntity()) {
            return false;
        }
        return THIN_DECORATION.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath())
                || state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty()
                && !(state.getBlock() instanceof LiquidBlock);
    }

    /** Modded dirt such as No Man's Land silt, so grading treats it like any other soil. */
    static boolean isModSoil(BlockState state) {
        return isFromSupportedMod(state) && state.is(BlockTags.DIRT);
    }

    /** Huge mushroom caps from No Man's Land, which are not tagged as leaves or logs. */
    static boolean isModMushroomBlock(BlockState state) {
        return isFromSupportedMod(state)
                && BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_mushroom_block");
    }

    /** Anything another mod grows: plants, mushroom caps, trunks and leaves. Never soil or stone. */
    static boolean isModGrowth(BlockState state) {
        return isModPlant(state)
                || isModMushroomBlock(state)
                || isFromSupportedMod(state) && (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES));
    }

    /** A modded block left hanging after whatever held it was cleared or graded away. */
    static boolean isStrandedModBlock(BlockState state, LevelReader level, BlockPos pos) {
        return !state.isAir() && isFromSupportedMod(state) && !state.canSurvive(level, pos);
    }

    private static void resolveBlocks() {
        if (resolved) {
            return;
        }
        synchronized (OptionalVegetationCompat.class) {
            if (!resolved) {
                noMansLandCutVine = BuiltInRegistries.BLOCK
                        .getOptional(NO_MANS_LAND_CUT_VINE)
                        .orElse(null);
                noMansLandShelfMushroomBlock = BuiltInRegistries.BLOCK
                        .getOptional(NO_MANS_LAND_SHELF_MUSHROOM_BLOCK)
                        .orElse(null);
                wildscapesPlants = lookup(WILDSCAPES_PLANTS);
                wildscapesTreeBlocks = lookup(WILDSCAPES_TREE_BLOCKS);
                resolved = true;
            }
        }
    }

    private static Set<Block> lookup(String[] paths) {
        Set<Block> found = new HashSet<>();
        for (String path : paths) {
            BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(WILDSCAPES, path))
                    .ifPresent(found::add);
        }
        return Set.copyOf(found);
    }
}
