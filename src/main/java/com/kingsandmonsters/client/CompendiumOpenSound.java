package com.kingsandmonsters.client;

import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Lets the reader hear the guidebook open. Patchouli plays its opening sound from the server in a way that
 * reaches everyone nearby except the person holding the book, so it is played for them here.
 */
public final class CompendiumOpenSound {
    private static final ResourceLocation COMPENDIUM =
            new ResourceLocation(KingsAndMonsters.MODID, "compendium");
    private static final SoundEvent OPEN =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("patchouli", "book_open"));

    private CompendiumOpenSound() {}

    public static void play(Player player) {
        // The same slight variation in pitch Patchouli gives it.
        player.playSound(OPEN, 1.0F, 0.7F + player.getRandom().nextFloat() * 0.4F);
    }

    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide()) return;
        var tag = event.getItemStack().getTag();
        if (tag != null && COMPENDIUM.toString().equals(tag.getString("patchouli:book"))) {
            play(event.getEntity());
        }
    }
}
