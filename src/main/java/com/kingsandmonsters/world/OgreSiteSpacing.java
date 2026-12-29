package com.kingsandmonsters.world;

import net.minecraft.core.BlockPos;
import java.util.Optional;
import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the Ogre forts, outposts and camps from crowding one another. They come from separate
 * structure sets, so their own spacing says nothing about each other. A site gives way only to one
 * ranked above it that would really be built: a placement-only check would count every candidate in
 * the ocean or on a mountain and leave hardly any sites at all.
 */
public final class OgreSiteSpacing {
    /** In chunks: between different kinds of site, between two of the same kind, and between two quarries. */
    private static final int MIN_GAP = 32;
    private static final int SAME_KIND_GAP = 64;
    private static final int QUARRY_GAP = 120;
    /** Lower ranks stand; higher ranks give way. Supply camps belong beside an outpost, so are not listed. */
    private static final Map<String, Integer> RANKS = Map.of(
            "ogre_kings_fort", 0,
            "ogre_outpost_plains", 2,
            "ogre_outpost_swamp", 2,
            "ogre_moving_camp", 3,
            "ogre_abandoned_camp", 4);

    /** Whether a site would really be built, remembered because neighbouring sites ask about the same chunks. */
    private static final Map<Site, Optional<BlockPos>> BUILDS = new ConcurrentHashMap<>();

    private record Site(ChunkGenerator generator, long seed, Structure structure, long chunk) {
    }

    private record Neighbour(Structure structure, ChunkPos candidate, int room) {
    }

    private OgreSiteSpacing() {
    }

    public static boolean shouldYield(ChunkGenerator generator, ChunkGeneratorStructureState state,
                                      RegistryAccess registryAccess, RandomState random,
                                      StructureTemplateManager templates, long seed, LevelHeightAccessor height,
                                      Holder<Structure> structure, ChunkPos pos) {
        String mine = ourPath(structure);
        if (mine.equals("mud_wallow")) {
            return crowdsASite(generator, state, registryAccess, random, templates, seed, height, structure.value(), pos);
        }
        // Quarries give way to the other sites and are pushed out by none of them: swamp is scarce, and a
        // quarry holding it would leave no room for the swamp outpost. Supply camps only keep away from
        // each other and the quarry. The Fort keeps its place.
        boolean quarry = mine.equals("ogre_kings_quarry");
        boolean supply = mine.equals("ogre_supply_camp");
        int rank = RANKS.getOrDefault(mine, 0);
        if (rank == 0 && !quarry && !supply) {
            return false;
        }
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement placement)) {
                continue;
            }
            for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                Holder<Structure> other = entry.structure();
                String theirs = ourPath(other);
                Integer otherRank = RANKS.get(theirs);
                boolean sameKind = !theirs.isEmpty() && kind(theirs).equals(kind(mine));
                boolean counts = quarry ? sameKind || otherRank != null
                        : supply ? sameKind || theirs.equals("ogre_kings_quarry")
                        : otherRank != null && otherRank <= rank;
                if (!counts) {
                    continue;
                }
                int gap = !sameKind ? MIN_GAP : quarry ? QUARRY_GAP : SAME_KIND_GAP;
                // Sites that could each push the other out need a fixed order between them.
                boolean ordered = sameKind || !quarry && !supply && otherRank == rank;
                int spacing = placement.spacing();
                for (int x = Math.floorDiv(pos.x - gap, spacing); x <= Math.floorDiv(pos.x + gap, spacing); x++) {
                    for (int z = Math.floorDiv(pos.z - gap, spacing); z <= Math.floorDiv(pos.z + gap, spacing); z++) {
                        ChunkPos candidate = placement.getPotentialStructureChunk(seed, x * spacing, z * spacing);
                        int dx = candidate.x - pos.x, dz = candidate.z - pos.z;
                        if (dx * dx + dz * dz >= gap * gap
                                || ordered && !precedes(theirs, candidate, mine, pos)) {
                            continue;
                        }
                        // The placement rules, then the ground. The structure tests its own biome, which for camps
                        // and outposts may be at a spot away from the candidate chunk.
                        if (placement.isStructureChunk(state, candidate.x, candidate.z)
                                && builds(generator, registryAccess, random, templates, seed, height,
                                        other.value(), candidate)
                                // A quarry that gives way itself doesn't push this one out too.
                                && !(mine.equals("ogre_kings_quarry") && shouldYield(generator, state,
                                        registryAccess, random, templates, seed, height, other, candidate))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * A wallow may sit near anything, only not on top of it, and keeps well apart from other wallows. It measures between where the two would
     * really build, so a placement candidate that comes to nothing never keeps a wallow away.
     */
    private static boolean crowdsASite(ChunkGenerator generator, ChunkGeneratorStructureState state,
                                       RegistryAccess registryAccess, RandomState random,
                                       StructureTemplateManager templates, long seed, LevelHeightAccessor height,
                                       Structure wallow, ChunkPos pos) {
        Optional<BlockPos> here = spot(generator, registryAccess, random, templates, seed, height, wallow, pos);
        if (here.isEmpty()) {
            return false;
        }
        // Which neighbours need looking at is cheap to list; working out where each would build is not, so
        // that part is spread over every core. Locate walks many crowded candidates and stalled without it.
        List<Neighbour> neighbours = new ArrayList<>();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!(set.value().placement() instanceof RandomSpreadStructurePlacement placement)) {
                continue;
            }
            for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                String theirs = ourPath(entry.structure());
                if (theirs.isEmpty()) {
                    continue;
                }
                // The Fort and quarry are far bigger and reach well out from their start.
                boolean wallows = theirs.equals("mud_wallow");
                int room = wallows ? 640 : theirs.equals("ogre_kings_fort") ? 144 : theirs.equals("ogre_kings_quarry") ? 112 : 64;
                int reach = room / 16 + 4;
                int spacing = placement.spacing();
                for (int x = Math.floorDiv(pos.x - reach, spacing); x <= Math.floorDiv(pos.x + reach, spacing); x++) {
                    for (int z = Math.floorDiv(pos.z - reach, spacing); z <= Math.floorDiv(pos.z + reach, spacing); z++) {
                        ChunkPos candidate = placement.getPotentialStructureChunk(seed, x * spacing, z * spacing);
                        if (Math.abs(candidate.x - pos.x) > reach || Math.abs(candidate.z - pos.z) > reach
                                || !placement.isStructureChunk(state, candidate.x, candidate.z)
                                || wallows && !precedes(theirs, candidate, "mud_wallow", pos)) {
                            continue;
                        }
                        neighbours.add(new Neighbour(entry.structure().value(), candidate, room));
                    }
                }
            }
        }
        return neighbours.parallelStream().anyMatch(neighbour -> {
            Optional<BlockPos> there = spot(generator, registryAccess, random, templates, seed, height,
                    neighbour.structure(), neighbour.candidate());
            return there.isPresent() && Math.hypot(there.get().getX() - here.get().getX(),
                    there.get().getZ() - here.get().getZ()) < neighbour.room();
        });
    }

    private static boolean builds(ChunkGenerator generator, RegistryAccess registryAccess, RandomState random,
                                  StructureTemplateManager templates, long seed, LevelHeightAccessor height,
                                  Structure structure, ChunkPos pos) {
        return spot(generator, registryAccess, random, templates, seed, height, structure, pos).isPresent();
    }

    private static Optional<BlockPos> spot(ChunkGenerator generator, RegistryAccess registryAccess,
                                           RandomState random, StructureTemplateManager templates, long seed,
                                           LevelHeightAccessor height, Structure structure, ChunkPos pos) {
        Site site = new Site(generator, seed, structure, pos.toLong());
        Optional<BlockPos> known = BUILDS.get(site);
        if (known == null) {
            known = structure.findValidGenerationPoint(new Structure.GenerationContext(
                    registryAccess, generator, generator.getBiomeSource(), random, templates, seed,
                    pos, height, structure.biomes()::contains)).map(Structure.GenerationStub::position);
            if (BUILDS.size() > 20000) {
                BUILDS.clear();
            }
            BUILDS.put(site, known);
        }
        return known;
    }

    /** Plains and swamp outposts count as the same kind of site. */
    private static String kind(String path) {
        return path.startsWith("ogre_outpost") ? "ogre_outpost" : path;
    }

    /** A fixed order between two sites of the same rank, so exactly one of them gives way. */
    private static boolean precedes(String theirs, ChunkPos their, String mine, ChunkPos my) {
        int byName = theirs.compareTo(mine);
        if (byName != 0) {
            return byName > 0;
        }
        return their.x != my.x ? their.x < my.x : their.z < my.z;
    }

    private static String ourPath(Holder<Structure> structure) {
        return structure.unwrapKey()
                .filter(key -> key.location().getNamespace().equals(KingsAndMonsters.MODID))
                .map(key -> key.location().getPath())
                .orElse("");
    }
}
