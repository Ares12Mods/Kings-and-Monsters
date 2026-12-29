package com.kingsandmonsters.tribute;

import com.aresguilds.GuildData;
import com.aresguilds.Guilds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * When a guild member takes a quest, the others nearby may take it too with one click. Each gets their own
 * progress and reward. Invites are not saved: they only last a minute.
 */
public final class QuestInvites {
    private static final long LASTS_TICKS = 20L * 60;
    private static final Map<UUID, Invite> WAITING = new HashMap<>();

    private record Invite(UUID host, int quest, long expires) {}

    private QuestInvites() {}

    /** Offers the quest this player just took to the guild members around them who are free to take it. */
    public static void offer(ServerPlayer host, OgreQuest quest) {
        long now = host.server.overworld().getGameTime();
        for (ServerPlayer member : Guilds.nearby(host)) {
            if (!free(member, quest)) {
                continue;
            }
            WAITING.put(member.getUUID(), new Invite(host.getUUID(), quest.ordinal(), now + LASTS_TICKS));
            member.sendSystemMessage(Component.translatable("message.kingsandmonsters.guild.quest_invite",
                            host.getDisplayName(), title(quest))
                    .append(" ")
                    .append(Component.translatable("message.kingsandmonsters.guild.quest_join")
                            .withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
                                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                            "/guild joinquest")))));
        }
    }

    /** Takes up the waiting invite, if it still stands. */
    public static int accept(ServerPlayer member) {
        Invite invite = WAITING.remove(member.getUUID());
        OgreQuest quest = invite == null ? null : OgreQuest.byOrdinal(invite.quest());
        if (quest == null || invite.expires() < member.server.overworld().getGameTime()
                || !GuildData.get(member.server).together(invite.host(), member.getUUID()) || !free(member, quest)) {
            member.sendSystemMessage(Component.translatable("message.kingsandmonsters.guild.quest_gone")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        TributeSavedData data = TributeManager.playerData(member.serverLevel());
        TributeSavedData.QuestRecord record = data.getQuest(member.getUUID());
        data.setQuest(member.getUUID(), new TributeSavedData.QuestRecord(
                quest.ordinal(), 0, record.cooldownUntil(), record.completed()));
        member.sendSystemMessage(Component.translatable("message.kingsandmonsters.guild.quest_joined", title(quest))
                .withStyle(ChatFormatting.GOLD));
        ServerPlayer host = member.server.getPlayerList().getPlayer(invite.host());
        if (host != null) {
            host.sendSystemMessage(Component.translatable("message.kingsandmonsters.guild.quest_joined_by",
                    member.getDisplayName()).withStyle(ChatFormatting.GOLD));
        }
        return 1;
    }

    /** No quest in hand, not resting from the last one, and not one they finished just now. */
    private static boolean free(ServerPlayer player, OgreQuest quest) {
        TributeSavedData data = TributeManager.playerData(player.serverLevel());
        TributeSavedData.QuestRecord record = data.getQuest(player.getUUID());
        long now = player.serverLevel().getGameTime();
        return OgreQuest.byOrdinal(record.quest()) == null && now >= record.cooldownUntil()
                && data.questLockedUntil(player.getUUID(), quest.ordinal()) <= now
                // An invite is no way round the wait between big errands.
                && (!quest.isBigQuest() || data.questLockedUntil(player.getUUID(), QuestManager.BIG_SLOT) <= now);
    }

    private static Component title(OgreQuest quest) {
        return Component.translatable("quest.kingsandmonsters." + quest.id() + ".name");
    }
}
