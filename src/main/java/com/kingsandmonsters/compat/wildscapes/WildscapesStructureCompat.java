package com.kingsandmonsters.compat.wildscapes;

import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Optional structure spacing shared with Wildscapes. No Wildscapes classes are linked. Its swamp
 * villages are spaced so densely (one start per 16 chunks) that keeping our structures away from
 * every possible village would leave almost none of ours, so the village or witch camp steps aside
 * where one of ours is really going to stand.
 */
public final class WildscapesStructureCompat {
    private static final String WILDSCAPES = "wildscapes";
    /** In chunks. Their villages reach 128 blocks from the centre and witch camps 80. */
    private static final int VILLAGE_GAP = 11;
    private static final int CAMP_GAP = 8;
    private static final String NO_MANS_LAND = "nomansland";
    /** No Man's Land's ruins, wells and monuments are small. */
    private static final int RUIN_GAP = 6;
    private static final ResourceLocation KINGS_FORT =
            new ResourceLocation(KingsAndMonsters.MODID, "ogre_kings_fort");
    private static final int SURFACE_Y = 64;
    private static final ResourceLocation SWAMP_VILLAGE =
            new ResourceLocation("wildscapes", "swamp_village");
    private static final ResourceLocation WITCH_CAMP =
            new ResourceLocation("wildscapes", "witch_camp");

    private WildscapesStructureCompat() {
    }

    /** True when this Wildscapes or No Man's Land structure would be built into, or right against, one of ours. */
    public static boolean shouldYield(ChunkGenerator generator, ChunkGeneratorStructureState state,
                                      RegistryAccess registryAccess, StructureTemplateManager templates,
                                      LevelHeightAccessor height, Holder<Structure> structure, ChunkPos pos) {
        Ground ground = new Ground(generator, registryAccess, templates, height);
        ResourceLocation id = structure.unwrapKey().map(key -> key.location()).orElse(null);
        if (id == null) {
            return false;
        }
        int village;
        if (id.getNamespace().equals(WILDSCAPES)) {
            village = id.getPath().startsWith("swamp_village") ? VILLAGE_GAP : CAMP_GAP;
        } else if (id.getNamespace().equals(NO_MANS_LAND)
                && structure.value().step() == GenerationStep.Decoration.SURFACE_STRUCTURES) {
            village = RUIN_GAP;
        } else {
            return false;
        }
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement placement)) {
                continue;
            }
            for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                Holder<Structure> ours = entry.structure();
                if (ours.unwrapKey().map(key -> key.location().getNamespace().equals(KingsAndMonsters.MODID))
                        .orElse(false)
                        && standsWithin(state, ground, placement, ours, pos, ours.is(KINGS_FORT) ? village + 3 : village)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** What is needed to ask a structure whether the ground at a chunk would take it. */
    private record Ground(ChunkGenerator generator, RegistryAccess registryAccess,
                          StructureTemplateManager templates, LevelHeightAccessor height) {
    }

    /**
     * Looks only at the spread's own candidate chunks. A site counts only when it would really be built:
     * the biome, then the placement rules, then the ground itself.
     */
    private static boolean standsWithin(ChunkGeneratorStructureState state, Ground ground,
                                        RandomSpreadStructurePlacement placement,
                                        Holder<Structure> ours, ChunkPos pos, int radius) {
        int spacing = placement.spacing();
        for (int x = Math.floorDiv(pos.x - radius, spacing); x <= Math.floorDiv(pos.x + radius, spacing); x++) {
            for (int z = Math.floorDiv(pos.z - radius, spacing); z <= Math.floorDiv(pos.z + radius, spacing); z++) {
                ChunkPos candidate = placement.getPotentialStructureChunk(
                        state.getLevelSeed(), x * spacing, z * spacing);
                if (Math.abs(candidate.x - pos.x) <= radius && Math.abs(candidate.z - pos.z) <= radius
                        && ours.value().biomes().contains(state.biomeSource.getNoiseBiome(
                                QuartPos.fromBlock(candidate.getMiddleBlockX()),
                                QuartPos.fromBlock(SURFACE_Y),
                                QuartPos.fromBlock(candidate.getMiddleBlockZ()),
                                state.randomState().sampler()))
                        && placement.isStructureChunk(state, candidate.x, candidate.z)
                        && ours.value().findValidGenerationPoint(new Structure.GenerationContext(
                                ground.registryAccess(), ground.generator(), ground.generator().getBiomeSource(),
                                state.randomState(), ground.templates(), state.getLevelSeed(), candidate,
                                ground.height(), ours.value().biomes()::contains)).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }
}
