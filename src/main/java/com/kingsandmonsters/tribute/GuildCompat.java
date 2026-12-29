package com.kingsandmonsters.tribute;

import com.aresguilds.Guilds;
import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.entity.MudsnoutBoar;
import com.kingsandmonsters.entity.OgreGrunt;
import net.minecraft.commands.Commands;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.RegisterCommandsEvent;

/** Tells Ares Guilds about this mod's fighters, and adds shared quests to its command. */
@EventBusSubscriber(modid = KingsAndMonsters.MODID)
public final class GuildCompat {
    private GuildCompat() {}

    public static void register() {
        // Summoned ogres fight for whoever raised them; a tame boar answers to its tamer.
        Guilds.registerSummoner(entity -> entity instanceof OgreGrunt ogre ? ogre.getArmyOwnerId() : null);
        Guilds.registerPet(entity -> entity instanceof MudsnoutBoar boar ? boar.getTamerId() : null);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("guild")
                .then(Commands.literal("joinquest")
                        .executes(context -> QuestInvites.accept(context.getSource().getPlayerOrException()))));
    }
}
