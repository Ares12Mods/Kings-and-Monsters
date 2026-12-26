package com.kingsandmonsters.guild;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Who is in which guild, saved with the world. */
public final class GuildData extends SavedData {
    public static final int MAX_MEMBERS = 5;

    private final Map<UUID, UUID> guildOf = new HashMap<>();
    private final Map<UUID, UUID> leaderOf = new HashMap<>();
    private final Map<UUID, String> nameOf = new HashMap<>();
    private final Map<UUID, ChatFormatting> colorOf = new HashMap<>();

    /** Gold unless the leader has picked another. */
    public ChatFormatting color(UUID player) {
        UUID guild = guildOf.get(player);
        return guild == null ? ChatFormatting.GOLD : colorOf.getOrDefault(guild, ChatFormatting.GOLD);
    }

    public boolean setColor(UUID leader, ChatFormatting color) {
        if (!isLeader(leader) || !PALETTE.contains(color)) {
            return false;
        }
        colorOf.put(guildOf.get(leader), color);
        setDirty();
        return true;
    }

    /** The colours a guild can pick, in the order the menu shows them; all readable on its dark panel. */
    public static final List<ChatFormatting> PALETTE = List.of(ChatFormatting.DARK_RED, ChatFormatting.GOLD,
            ChatFormatting.DARK_GREEN, ChatFormatting.DARK_PURPLE, ChatFormatting.GRAY, ChatFormatting.GREEN,
            ChatFormatting.AQUA, ChatFormatting.RED, ChatFormatting.LIGHT_PURPLE, ChatFormatting.YELLOW,
            ChatFormatting.WHITE);

    /** The colour as drawn. The deep shades are lifted from vanilla's so they can be read on the panel. */
    public static int rgb(ChatFormatting color) {
        return switch (color) {
            case DARK_RED -> 0xE0362C;
            case DARK_GREEN -> 0x35A845;
            case DARK_PURPLE -> 0xAE62E0;
            case GRAY -> 0xC0C0C0;
            case GREEN -> 0x8CF53C;
            case AQUA -> 0x4FE3E3;
            case RED -> 0xFF8078;
            case LIGHT_PURPLE -> 0xFF8FD4;
            case YELLOW -> 0xFFF060;
            case WHITE -> 0xFFFFFF;
            default -> 0xE6C24A;
        };
    }
    public static final int MIN_NAME = 3;
    public static final int MAX_NAME = 24;

    /** The name as it will be stored, or null if it is too short, too long or carries formatting codes. */
    public static String clean(String name) {
        String cleaned = name.trim().replaceAll("\\s+", " ");
        return cleaned.length() < MIN_NAME || cleaned.length() > MAX_NAME || cleaned.indexOf('\u00a7') >= 0
                ? null : cleaned;
    }

    public boolean isTaken(String name) {
        return nameOf.values().stream().anyMatch(name::equalsIgnoreCase);
    }

    /** The name of this player's guild, or empty if they are in none. */
    public String name(UUID player) {
        UUID guild = guildOf.get(player);
        return guild == null ? "" : nameOf.getOrDefault(guild, "Guild");
    }

    /** Starts a guild led by this player. */
    public boolean create(UUID player, String name) {
        String cleaned = clean(name);
        if (inGuild(player) || cleaned == null || isTaken(cleaned)) {
            return false;
        }
        UUID guild = UUID.randomUUID();
        guildOf.put(player, guild);
        leaderOf.put(guild, player);
        nameOf.put(guild, cleaned);
        setDirty();
        return true;
    }

    public static GuildData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(GuildData::new, GuildData::load, null), "kingsandmonsters_guilds");
    }

    public boolean together(UUID first, UUID second) {
        UUID guild = guildOf.get(first);
        return guild != null && !first.equals(second) && guild.equals(guildOf.get(second));
    }

    public boolean inGuild(UUID player) {
        return guildOf.containsKey(player);
    }

    /** Everyone in this player's guild, the player included; empty if they have none. */
    public List<UUID> members(UUID player) {
        UUID guild = guildOf.get(player);
        List<UUID> members = new ArrayList<>();
        if (guild != null) {
            guildOf.forEach((member, id) -> {
                if (id.equals(guild)) {
                    members.add(member);
                }
            });
        }
        return members;
    }

    public boolean isLeader(UUID player) {
        UUID guild = guildOf.get(player);
        return guild != null && player.equals(leaderOf.get(guild));
    }

    public UUID leader(UUID player) {
        UUID guild = guildOf.get(player);
        return guild == null ? null : leaderOf.get(guild);
    }

    /** Only a leader may invite, and only while there is room. */
    public boolean canInvite(UUID host) {
        return isLeader(host) && members(host).size() < MAX_MEMBERS;
    }

    /** Puts the guest in the host's guild, leaving any guild they were in. */
    public boolean join(UUID host, UUID guest) {
        if (host.equals(guest) || together(host, guest) || !canInvite(host)) {
            return false;
        }
        leave(guest);
        guildOf.put(guest, guildOf.get(host));
        setDirty();
        return true;
    }

    public void leave(UUID player) {
        List<UUID> members = members(player);
        if (members.isEmpty()) {
            return;
        }
        UUID guild = guildOf.remove(player);
        members.remove(player);
        // The last one out closes the guild and frees its name.
        if (members.isEmpty()) {
            leaderOf.remove(guild);
            nameOf.remove(guild);
            colorOf.remove(guild);
        } else if (player.equals(leaderOf.get(guild))) {
            leaderOf.put(guild, members.getFirst());
        }
        setDirty();
    }

    private static GuildData load(CompoundTag tag, HolderLookup.Provider registries) {
        GuildData data = new GuildData();
        for (Tag entry : tag.getList("Members", Tag.TAG_COMPOUND)) {
            CompoundTag member = (CompoundTag) entry;
            data.guildOf.put(member.getUUID("Player"), member.getUUID("Guild"));
            if (member.contains("Name")) {
                data.nameOf.put(member.getUUID("Guild"), member.getString("Name"));
            }
            ChatFormatting color = ChatFormatting.getByName(member.getString("Color"));
            if (color != null && PALETTE.contains(color)) {
                data.colorOf.put(member.getUUID("Guild"), color);
            }
            if (member.getBoolean("Leader")) {
                data.leaderOf.put(member.getUUID("Guild"), member.getUUID("Player"));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag members = new ListTag();
        guildOf.forEach((player, guild) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", player);
            entry.putUUID("Guild", guild);
            entry.putBoolean("Leader", player.equals(leaderOf.get(guild)));
            entry.putString("Name", nameOf.getOrDefault(guild, "Guild"));
            entry.putString("Color", colorOf.getOrDefault(guild, ChatFormatting.GOLD).getName());
            members.add(entry);
        });
        tag.put("Members", members);
        return tag;
    }
}
