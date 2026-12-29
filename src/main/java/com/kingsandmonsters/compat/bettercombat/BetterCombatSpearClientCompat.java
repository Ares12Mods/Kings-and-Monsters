package com.kingsandmonsters.compat.bettercombat;

import com.kingsandmonsters.item.SpearStab;
import com.kingsandmonsters.network.SpearStabPayload;
import net.bettercombat.api.client.BetterCombatClientEvents;
import com.kingsandmonsters.network.ModNetwork;

/** When Better Combat starts an attack that should Lunge, tells the server. */
public final class BetterCombatSpearClientCompat {
    private BetterCombatSpearClientCompat() {
    }

    public static void register() {
        BetterCombatClientEvents.ATTACK_START.register((player, hand) -> {
            if (hand.isOffHand() || !SpearStab.lungesWithBetterCombat(player, player.getMainHandItem())) {
                return;
            }
            ModNetwork.sendToServer(new SpearStabPayload());
        });
    }
}
