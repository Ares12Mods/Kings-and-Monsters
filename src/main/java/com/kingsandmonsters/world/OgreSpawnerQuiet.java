package com.kingsandmonsters.world;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.ModItems;
import com.kingsandmonsters.entity.OgreGrunt;
import com.kingsandmonsters.api.patrol.PatrolTier;
import com.kingsandmonsters.tribute.TributeManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Ogre spawners stay quiet around players the tribe is leaving alone. 1.21 does this through trial
 * spawner player detection; 1.20.1 has ordinary spawners, so the spawn itself is turned down.
 */
@Mod.EventBusSubscriber(modid = KingsAndMonsters.MODID)
public final class OgreSpawnerQuiet {
    private static final double RANGE = 24.0;

    private OgreSpawnerQuiet() {
    }

    // Late, so it also wins over the handler that lets trial captains spawn in any light.
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSpawnerCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.SPAWNER || !(event.getEntity() instanceof OgreGrunt)) {
            return;
        }
        ServerLevel level = event.getLevel().getLevel();
        boolean someoneLeftAlone = false;
        for (Player player : level.players()) {
            if (player.isCreative() || player.isSpectator()
                    || player.distanceToSqr(event.getEntity()) > RANGE * RANGE) {
                continue;
            }
            if (!leftAlone(level, player)) {
                return;
            }
            someoneLeftAlone = true;
        }
        if (someoneLeftAlone) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** At peace with the tribe, or (while the tribe is calm) paid the toll or holding out a coin. */
    public static boolean leftAlone(ServerLevel level, Player player) {
        if (TributeManager.isProvoked(level, player.getUUID())) {
            return false;
        }
        return TributeManager.isAppeased(level, player.getUUID())
                || PatrolTier.fromAnger(TributeManager.getFactionAngerLevel(level)) == PatrolTier.SMALL
                && (TributeManager.hasTollPass(level, player.getUUID())
                || player.getMainHandItem().is(ModItems.GOLD_COIN.get())
                || player.getOffhandItem().is(ModItems.GOLD_COIN.get()));
    }
}
