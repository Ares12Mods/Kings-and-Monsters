package com.kingsandmonsters.client;

import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Lets the reader hear the guidebook open. Patchouli plays its opening sound from the server in a way that
 * reaches everyone nearby except the person holding the book, so it is played for them here.
 */
public final class CompendiumOpenSound {
    private static final ResourceLocation BOOK_COMPONENT = ResourceLocation.fromNamespaceAndPath("patchouli", "book");
    private static final ResourceLocation COMPENDIUM =
            ResourceLocation.fromNamespaceAndPath(KingsAndMonsters.MODID, "compendium");
    private static final SoundEvent OPEN =
            SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("patchouli", "book_open"));

    private CompendiumOpenSound() {}

    public static void play(Player player) {
        // The same slight variation in pitch Patchouli gives it.
        player.playSound(OPEN, 1.0F, 0.7F + player.getRandom().nextFloat() * 0.4F);
    }

    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getLevel().isClientSide()) return;
        DataComponentType<?> book = BuiltInRegistries.DATA_COMPONENT_TYPE.get(BOOK_COMPONENT);
        if (book != null && COMPENDIUM.equals(event.getItemStack().get(book))) {
            play(event.getEntity());
        }
    }
}
