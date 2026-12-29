package com.kingsandmonsters.client;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

/** 1.20.1 has no size attribute, so the Brute Heart's extra size is drawn rather than real. */
@Mod.EventBusSubscriber(modid = KingsAndMonsters.MODID, value = Dist.CLIENT)
public final class BruteHeartScale {
    private static final float SCALE = 1.05F;
    private static boolean pushed;

    private BruteHeartScale() {
    }

    // Last, so a render another mod cancels never leaves the pose pushed.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderPlayerEvent.Pre event) {
        if (wearsHeart(event.getEntity())) {
            event.getPoseStack().pushPose();
            event.getPoseStack().scale(SCALE, SCALE, SCALE);
            pushed = true;
        }
    }

    @SubscribeEvent
    public static void after(RenderPlayerEvent.Post event) {
        if (pushed) {
            event.getPoseStack().popPose();
            pushed = false;
        }
    }

    private static boolean wearsHeart(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .map(inventory -> inventory.findFirstCurio(ModItems.BRUTE_HEART.get()).isPresent())
                .orElse(false);
    }
}
