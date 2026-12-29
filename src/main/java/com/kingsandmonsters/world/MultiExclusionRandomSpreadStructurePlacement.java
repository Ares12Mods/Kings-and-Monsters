package com.kingsandmonsters.world;

import com.kingsandmonsters.compat.wildscapes.WildscapesStructureCompat;
import com.mojang.serialization.Codec;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.List;
import java.util.Optional;

/**
 * Random-spread placement with more than vanilla's single exclusion zone.
 *
 * This checks other sets' deterministic candidate chunks only. It does not
 * load terrain, generate starts, or inspect blocks, so locate remains cheap.
 */
@SuppressWarnings("deprecation")
public final class MultiExclusionRandomSpreadStructurePlacement extends RandomSpreadStructurePlacement {
    public static final Codec<MultiExclusionRandomSpreadStructurePlacement> CODEC =
            RecordCodecBuilder.<MultiExclusionRandomSpreadStructurePlacement>mapCodec(instance ->
                    placementCodec(instance)
                            .and(instance.group(
                                    Codec.mapPair(
                                                    Codec.intRange(1, 4096).fieldOf("spacing"),
                                                    Codec.intRange(0, 4095).fieldOf("separation"))
                                            .forGetter(p -> Pair.of(p.spacing(), p.separation())),
                                    Codec.mapPair(
                                                    StructurePlacement.ExclusionZone.CODEC.listOf()
                                                            .optionalFieldOf("exclusion_zones", List.of()),
                                                    StructurePlacement.ExclusionZone.CODEC.listOf()
                                                            .optionalFieldOf("required_nearby", List.of()))
                                            .forGetter(p -> Pair.of(p.exclusionZones(), p.requiredNearby())),
                                    Codec.intRange(0, 4096).optionalFieldOf("min_spawn_chunks", 0)
                                            .forGetter(p -> p.minSpawnChunks)
                            ))
                            .apply(instance, (offset, method, frequency, salt, zone, spread, zones, minSpawn) ->
                                    new MultiExclusionRandomSpreadStructurePlacement(offset, method, frequency, salt,
                                            zone, spread.getFirst(), spread.getSecond(), zones.getFirst(),
                                            zones.getSecond(), minSpawn)))
                    .flatXmap(placement -> placement.spacing() <= placement.separation()
                            ? DataResult.error(() -> "Spacing has to be larger than separation")
                            : DataResult.success(placement), DataResult::success).codec();

    private final List<StructurePlacement.ExclusionZone> exclusionZones;
    private final List<StructurePlacement.ExclusionZone> requiredNearby;
    private final int minSpawnChunks;

    public MultiExclusionRandomSpreadStructurePlacement(
            Vec3i locateOffset,
            FrequencyReductionMethod frequencyReductionMethod,
            float frequency,
            int salt,
            Optional<ExclusionZone> exclusionZone,
            int spacing,
            int separation,
            List<ExclusionZone> exclusionZones,
            List<ExclusionZone> requiredNearby,
            int minSpawnChunks) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone,
                spacing, separation, RandomSpreadType.LINEAR);
        this.exclusionZones = List.copyOf(exclusionZones);
        this.requiredNearby = List.copyOf(requiredNearby);
        this.minSpawnChunks = minSpawnChunks;
    }

    /** When not empty, at least one of these sets must have a start within its chunk range. */
    public List<ExclusionZone> requiredNearby() {
        return requiredNearby;
    }

    public List<ExclusionZone> exclusionZones() {
        return exclusionZones;
    }

    /** Nothing generates within {@code min_spawn_chunks} of the world's centre. */
    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        if ((long) chunkX * chunkX + (long) chunkZ * chunkZ < (long) minSpawnChunks * minSpawnChunks) {
            return false;
        }
        return super.isPlacementChunk(state, chunkX, chunkZ);
    }

    @Override
    public boolean isStructureChunk(
            ChunkGeneratorStructureState structureState,
            int chunkX,
            int chunkZ) {
        if (!super.isStructureChunk(structureState, chunkX, chunkZ)) {
            return false;
        }
        for (ExclusionZone zone : exclusionZones) {
            if (structureState.hasStructureChunkInRange(
                    zone.otherSet(), chunkX, chunkZ, zone.chunkCount())) {
                return false;
            }
        }
        if (!requiredNearby.isEmpty() && requiredNearby.stream().noneMatch(zone ->
                structureState.hasStructureChunkInRange(zone.otherSet(), chunkX, chunkZ, zone.chunkCount()))) {
            return false;
        }
        return true;
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModStructures.MULTI_EXCLUSION_RANDOM_SPREAD.get();
    }
}
