package com.kingsandmonsters.world;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.ModItems;
import com.kingsandmonsters.api.patrol.PatrolTier;
import com.kingsandmonsters.tribute.TributeManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.PlayerDetector;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Lets tower Archer trials detect players through the tower floor. Vanilla's
 * first trial-spawner scan requires line of sight, which prevents a player
 * walking directly below a rooftop spawner from activating it.
 */
public final class ArcherTrialSpawnerActivation {
    private static final int ARCHER_TOWER_ACTIVATION_RANGE = 24;
    private static final int LEGACY_ARCHER_TOWER_ACTIVATION_RANGE = 48;
    private static final double TOWER_HORIZONTAL_RADIUS = 12.0;
    private static final double NORMAL_ACTIVATION_RANGE = 14.0;
    private static final PlayerDetector THROUGH_TOWER_DETECTOR =
            (level, selector, pos, maxDistance, requireLineOfSight) ->
                    selector.getPlayers(level, player ->
                                    isInActivationArea(player, pos, maxDistance)
                                            && !leftAlone(level, player)
                                            && !player.isCreative()
                                            && !player.isSpectator())
                            .stream()
                            .map(Entity::getUUID)
                            .toList();

    /** A player the tribe is at peace with (appeased, and not just provoked) does not set off its lookouts. */
    public static boolean isFriendOfTribe(ServerLevel level, Player player) {
        return TributeManager.isAppeased(level, player.getUUID())
                && !TributeManager.isProvoked(level, player.getUUID());
    }

    /**
     * Whether ogre spawners stay quiet for this player: the tribe is at peace with them, or (while the
     * tribe is calm) they have paid the toll or are holding out a coin. Never while provoked.
     */
    public static boolean leftAlone(ServerLevel level, Player player) {
        if (isFriendOfTribe(level, player)) {
            return true;
        }
        return !TributeManager.isProvoked(level, player.getUUID())
                && PatrolTier.fromAnger(TributeManager.getFactionAngerLevel(level)) == PatrolTier.SMALL
                && (TributeManager.hasTollPass(level, player.getUUID())
                        || player.getMainHandItem().is(ModItems.GOLD_COIN.get())
                        || player.getOffhandItem().is(ModItems.GOLD_COIN.get()));
    }

    /** Ogre spawners are told apart by the reward table they eject. */
    private static boolean isOgreSpawner(TrialSpawner spawner) {
        return spawner.getConfig().lootTablesToEject().unwrap().stream()
                .map(entry -> entry.data().location())
                .anyMatch(table -> table.getNamespace().equals(KingsAndMonsters.MODID)
                        && table.getPath().startsWith("spawners/ogre_"));
    }

    private static final PlayerDetector ROYAL_HUT_DETECTOR =
            (level, selector, pos, range, lineOfSight) ->
                    PlayerDetector.NO_CREATIVE_PLAYERS.detect(level,
                            PlayerDetector.EntitySelector.onlySelectPlayers(
                                    selector.getPlayers(level, player -> !leftAlone(level, player))
                                            .stream().map(Player.class::cast).toList()),
                            pos, range, lineOfSight);

    // setPlayerDetector is marked for removal; there is no other way to swap a trial spawner's detector.
    @SuppressWarnings("removal")
    public static void protectRoyalTrial(TrialSpawner spawner) {
        int range = spawner.getRequiredPlayerRange();
        spawner.setPlayerDetector(range == ARCHER_TOWER_ACTIVATION_RANGE
                || range == LEGACY_ARCHER_TOWER_ACTIVATION_RANGE ? THROUGH_TOWER_DETECTOR : ROYAL_HUT_DETECTOR);
    }

    private ArcherTrialSpawnerActivation() {
    }

    private static boolean isInActivationArea(Player player, BlockPos spawnerPos,
                                              double maxDistance) {
        if (player.blockPosition().closerThan(spawnerPos, NORMAL_ACTIVATION_RANGE)) {
            return true;
        }

        double dx = player.getX() - (spawnerPos.getX() + 0.5);
        double dz = player.getZ() - (spawnerPos.getZ() + 0.5);
        double downwardDistance = spawnerPos.getY() + 0.5 - player.getEyeY();
        return downwardDistance >= 0.0
                && downwardDistance <= Math.min(maxDistance, ARCHER_TOWER_ACTIVATION_RANGE)
                && dx * dx + dz * dz <= TOWER_HORIZONTAL_RADIUS * TOWER_HORIZONTAL_RADIUS;
    }

    @SuppressWarnings("removal")
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel)
                || !(event.getChunk() instanceof LevelChunk levelChunk)) {
            return;
        }

        for (BlockEntity blockEntity : levelChunk.getBlockEntities().values()) {
            if (!(blockEntity instanceof TrialSpawnerBlockEntity trialSpawnerBlockEntity)) {
                continue;
            }

            TrialSpawner trialSpawner = trialSpawnerBlockEntity.getTrialSpawner();
            int requiredRange = trialSpawner.getRequiredPlayerRange();
            if (requiredRange == ARCHER_TOWER_ACTIVATION_RANGE
                    || requiredRange == LEGACY_ARCHER_TOWER_ACTIVATION_RANGE) {
                trialSpawner.setPlayerDetector(THROUGH_TOWER_DETECTOR);
            } else if (isOgreSpawner(trialSpawner)) {
                trialSpawner.setPlayerDetector(ROYAL_HUT_DETECTOR);
            }
        }
    }
}
