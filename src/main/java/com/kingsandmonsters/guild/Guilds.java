package com.kingsandmonsters.guild;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.network.GuildStatePayload;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Optional;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import java.util.ArrayList;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.arguments.ColorArgument;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.AreaEffectCloud;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Player guilds: members cannot hurt each other, and share the kills of a hunting quest when they are
 * near one another.
 */
@EventBusSubscriber(modid = KingsAndMonsters.MODID)
public final class Guilds {
    public static final double SHARE_RANGE = 64.0;
    private static final long INVITE_TICKS = 20L * 60;

    private static final String HIT_TAG = "KingsAndMonstersHitBy";
    // Guest to each host who invited them and when that invite runs out.
    private static final Map<UUID, Map<UUID, Long>> INVITES = new HashMap<>();

    private Guilds() {}

    /** The other members close enough to share in what this player does. */
    public static List<ServerPlayer> nearby(ServerPlayer player) {
        List<ServerPlayer> nearby = new ArrayList<>();
        for (UUID id : GuildData.get(player.server).members(player.getUUID())) {
            ServerPlayer member = player.server.getPlayerList().getPlayer(id);
            if (member != null && member != player && member.level() == player.level() && member.isAlive()
                    && !member.isSpectator() && member.distanceToSqr(player) <= SHARE_RANGE * SHARE_RANGE) {
                nearby.add(member);
            }
        }
        return nearby;
    }

    /** Remembers which players actually wounded a mob, so idle members earn no quest credit. */
    /** Who raised this crown-army ogre, so its blows count as theirs. */
    private static UUID summonerOf(Entity attacker) {
        return attacker instanceof com.kingsandmonsters.entity.OgreGrunt ogre ? ogre.getArmyOwnerId() : null;
    }

    /** Who a tamed animal answers to: whoever is riding a boar, else its owner. */
    private static UUID masterOf(Entity attacker) {
        if (attacker instanceof com.kingsandmonsters.entity.MudsnoutBoar boar) {
            return boar.getControllingPassenger() instanceof Player rider ? rider.getUUID() : boar.getTamerId();
        }
        return attacker instanceof net.minecraft.world.entity.OwnableEntity pet ? pet.getOwnerUUID() : null;
    }

    @SubscribeEvent
    static void onDamaged(LivingDamageEvent.Post event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker == null || event.getNewDamage() <= 0.0F || event.getEntity() instanceof Player) {
            return;
        }
        UUID summoner = summonerOf(attacker);
        UUID source = summoner != null ? summoner : attacker instanceof Player ? attacker.getUUID() : null;
        if (source != null) {
            CompoundTag data = event.getEntity().getPersistentData();
            CompoundTag hitters = data.getCompound(HIT_TAG);
            hitters.putBoolean(source.toString(), true);
            data.put(HIT_TAG, hitters);
        }
    }

    public static boolean hasHit(Entity player, Entity victim) {
        return victim.getPersistentData().getCompound(HIT_TAG).getBoolean(player.getUUID().toString());
    }

    /** True when the attacker, or whoever summoned or threw it, shares a guild with this victim. */
    public static boolean protects(Entity attacker, Entity victim) {
        if (attacker instanceof Projectile projectile) {
            attacker = projectile.getOwner();
        } else if (attacker instanceof AreaEffectCloud cloud) {
            attacker = cloud.getOwner();
        }
        if (attacker == null || !(victim instanceof ServerPlayer player)) {
            return false;
        }
        UUID summoner = summonerOf(attacker);
        UUID master = summoner != null ? summoner : masterOf(attacker);
        UUID source = master != null ? master : attacker instanceof Player ? attacker.getUUID() : null;
        return source != null && GuildData.get(player.server).together(source, player.getUUID());
    }

    @SubscribeEvent
    static void onAttack(AttackEntityEvent event) {
        if (protects(event.getEntity(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onDamage(LivingIncomingDamageEvent event) {
        if (protects(event.getSource().getEntity(), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onEffect(MobEffectEvent.Applicable event) {
        var effect = event.getEffectInstance();
        if (effect != null && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && protects(event.getEffectSource(), event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    // ---- Commands ----

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("g")
                .then(Commands.argument("message", StringArgumentType.greedyString()).executes(Guilds::chat)));
        event.getDispatcher().register(Commands.literal("guild")
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.greedyString()).executes(Guilds::create)))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", EntityArgument.player()).executes(Guilds::invite)))
                .then(Commands.literal("accept")
                        .executes(context -> accept(context, null))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> accept(context, EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile()).executes(Guilds::kick)))
                .then(Commands.literal("color")
                        .then(Commands.argument("color", ColorArgument.color()).executes(Guilds::color)))
                .then(Commands.literal("chat")
                        .then(Commands.argument("message", StringArgumentType.greedyString()).executes(Guilds::chat)))
                .then(Commands.literal("joinquest")
                        .executes(context -> com.kingsandmonsters.tribute.QuestInvites.accept(context.getSource().getPlayerOrException())))
                .then(Commands.literal("leave").executes(Guilds::leave))
                .then(Commands.literal("list").executes(Guilds::list))
                .then(Commands.literal("menu").executes(context -> {
                    send(context.getSource().getPlayerOrException(), true);
                    return 1;
                })));
    }

    private static int create(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        GuildData data = GuildData.get(player.server);
        String name = GuildData.clean(StringArgumentType.getString(context, "name"));
        if (data.inGuild(player.getUUID())) {
            return say(player, "message.kingsandmonsters.guild.leave_first");
        }
        if (name == null) {
            return say(player, "message.kingsandmonsters.guild.bad_name", GuildData.MIN_NAME, GuildData.MAX_NAME);
        }
        if (!data.create(player.getUUID(), name)) {
            return say(player, "message.kingsandmonsters.guild.name_taken", name);
        }
        send(player, false);
        return say(player, "message.kingsandmonsters.guild.created", name);
    }

    private static int color(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        GuildData data = GuildData.get(player.server);
        if (!data.isLeader(player.getUUID())) {
            return say(player, "message.kingsandmonsters.guild.not_leader");
        }
        if (!data.setColor(player.getUUID(), ColorArgument.getColor(context, "color"))) {
            return say(player, "message.kingsandmonsters.guild.bad_color");
        }
        data.members(player.getUUID()).forEach(id -> refresh(player, id));
        return 1;
    }

    private static int chat(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        GuildData data = GuildData.get(player.server);
        if (!data.inGuild(player.getUUID())) {
            return say(player, "message.kingsandmonsters.guild.none");
        }
        String text = StringArgumentType.getString(context, "message");
        int color = GuildData.rgb(data.color(player.getUUID()));
        Component line = Component.empty()
                .append(Component.literal("[" + data.name(player.getUUID()) + "] ")
                        .withStyle(style -> style.withColor(color)))
                .append(Component.literal("<" + player.getGameProfile().getName() + "> ")
                        .withStyle(style -> style.withColor(color)))
                .append(Component.literal(text).withStyle(style -> style.withColor(color)));
        for (UUID id : data.members(player.getUUID())) {
            ServerPlayer member = player.server.getPlayerList().getPlayer(id);
            if (member != null) {
                member.sendSystemMessage(line);
            }
        }
        // In the server log like any chat, so it can be moderated.
        KingsAndMonsters.LOGGER.info("[guild {}] <{}> {}", data.name(player.getUUID()),
                player.getGameProfile().getName(), text);
        return 1;
    }

    /** Whatever a guild member says in chat shows in their guild's colour. */
    @SubscribeEvent
    static void onServerChat(ServerChatEvent event) {
        GuildData data = GuildData.get(event.getPlayer().server);
        if (data.inGuild(event.getPlayer().getUUID())) {
            int color = GuildData.rgb(data.color(event.getPlayer().getUUID()));
            event.setMessage(event.getMessage().copy().withStyle(style -> style.withColor(color)));
        }
    }

    /** A member's name takes the guild colour too, wherever the server writes it. */
    @SubscribeEvent
    static void onNameFormat(PlayerEvent.NameFormat event) {
        if (event.getEntity() instanceof ServerPlayer player && player.server != null) {
            GuildData data = GuildData.get(player.server);
            if (data.inGuild(player.getUUID())) {
                int color = GuildData.rgb(data.color(player.getUUID()));
                event.setDisplayname(event.getDisplayname().copy().withStyle(style -> style.withColor(color)));
            }
        }
    }

    @SubscribeEvent
    static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player, false);
        }
    }

    private static int invite(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer host = context.getSource().getPlayerOrException();
        ServerPlayer guest = EntityArgument.getPlayer(context, "player");
        GuildData data = GuildData.get(host.server);
        if (host == guest || data.together(host.getUUID(), guest.getUUID())) {
            return say(host, "message.kingsandmonsters.guild.already", guest.getDisplayName());
        }
        if (!data.canInvite(host.getUUID())) {
            return say(host, data.isLeader(host.getUUID()) ? "message.kingsandmonsters.guild.full"
                    : "message.kingsandmonsters.guild.not_leader");
        }
        INVITES.computeIfAbsent(guest.getUUID(), id -> new LinkedHashMap<>())
                .put(host.getUUID(), host.server.overworld().getGameTime() + INVITE_TICKS);
        send(guest, false);
        say(host, "message.kingsandmonsters.guild.sent", guest.getDisplayName());
        String command = "/guild accept " + host.getGameProfile().getName();
        guest.sendSystemMessage(Component.translatable("message.kingsandmonsters.guild.invited", host.getDisplayName(),
                        data.name(host.getUUID()))
                .withStyle(ChatFormatting.GOLD)
                .append(" ")
                .append(Component.translatable("message.kingsandmonsters.guild.accept")
                        .withStyle(style -> style.withColor(ChatFormatting.GREEN).withUnderlined(true)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)))));
        return 1;
    }

    /** Who has invited this player and is still waiting, oldest first. */
    private static List<UUID> waiting(ServerPlayer player) {
        Map<UUID, Long> invites = INVITES.getOrDefault(player.getUUID(), Map.of());
        long now = player.server.overworld().getGameTime();
        return invites.entrySet().stream().filter(entry -> entry.getValue() >= now).map(Map.Entry::getKey).toList();
    }

    /** With no name given, accepting only works when there is no doubt which invite is meant. */
    private static int accept(CommandContext<CommandSourceStack> context, ServerPlayer named)
            throws CommandSyntaxException {
        ServerPlayer guest = context.getSource().getPlayerOrException();
        List<UUID> waiting = waiting(guest);
        if (named == null && waiting.size() > 1) {
            return say(guest, "message.kingsandmonsters.guild.which");
        }
        UUID host = named != null ? named.getUUID() : waiting.isEmpty() ? null : waiting.getFirst();
        if (host == null || !waiting.contains(host)) {
            return say(guest, "message.kingsandmonsters.guild.no_invite");
        }
        INVITES.get(guest.getUUID()).remove(host);
        GuildData data = GuildData.get(guest.server);
        List<UUID> former = data.members(guest.getUUID());
        if (!data.join(host, guest.getUUID())) {
            send(guest, false);
            return say(guest, "message.kingsandmonsters.guild.gone");
        }
        former.forEach(id -> refresh(guest, id));
        data.members(guest.getUUID()).forEach(id -> refresh(guest, id));
        tellGuild(guest, "message.kingsandmonsters.guild.joined", guest.getDisplayName());
        return 1;
    }

    private static int kick(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer leader = context.getSource().getPlayerOrException();
        GuildData data = GuildData.get(leader.server);
        if (!data.isLeader(leader.getUUID())) {
            return say(leader, "message.kingsandmonsters.guild.not_leader");
        }
        for (GameProfile profile : GameProfileArgument.getGameProfiles(context, "player")) {
            UUID target = profile.getId();
            if (!data.together(leader.getUUID(), target)) {
                continue;
            }
            List<UUID> former = data.members(leader.getUUID());
            tellGuild(leader, "message.kingsandmonsters.guild.kicked", profile.getName());
            data.leave(target);
            former.forEach(id -> refresh(leader, id));
        }
        return 1;
    }

    private static int leave(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        GuildData data = GuildData.get(player.server);
        if (!data.inGuild(player.getUUID())) {
            return say(player, "message.kingsandmonsters.guild.none");
        }
        List<UUID> former = data.members(player.getUUID());
        tellGuild(player, "message.kingsandmonsters.guild.left", player.getDisplayName());
        data.leave(player.getUUID());
        former.forEach(id -> refresh(player, id));
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        List<UUID> members = GuildData.get(player.server).members(player.getUUID());
        if (members.isEmpty()) {
            return say(player, "message.kingsandmonsters.guild.none");
        }
        String names = members.stream().map(id -> nameOf(player.server, id))
                .collect(java.util.stream.Collectors.joining(", "));
        return say(player, "message.kingsandmonsters.guild.members",
                GuildData.get(player.server).name(player.getUUID()), names);
    }

    private static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        var cache = server.getProfileCache();
        return cache == null ? "?" : cache.get(id).map(GameProfile::getName).orElse("?");
    }

    /** Sends a player what their guild menu shows. */
    private static void send(ServerPlayer player, boolean open) {
        GuildData data = GuildData.get(player.server);
        // The name is cached; every guild change passes through here, so this keeps its colour current.
        player.refreshDisplayName();
        List<GuildStatePayload.Member> members = data.members(player.getUUID()).stream()
                .map(id -> new GuildStatePayload.Member(id, nameOf(player.server, id))).toList();
        PacketDistributor.sendToPlayer(player, new GuildStatePayload(
                data.name(player.getUUID()), members, Optional.ofNullable(data.leader(player.getUUID())),
                waiting(player), GuildData.rgb(data.color(player.getUUID())), open));
    }

    private static void refresh(ServerPlayer from, UUID id) {
        ServerPlayer member = from.server.getPlayerList().getPlayer(id);
        if (member != null) {
            send(member, false);
        }
    }

    private static void tellGuild(ServerPlayer player, String key, Object... args) {
        for (UUID id : GuildData.get(player.server).members(player.getUUID())) {
            ServerPlayer member = player.server.getPlayerList().getPlayer(id);
            if (member != null) {
                say(member, key, args);
            }
        }
    }

    private static int say(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args).withStyle(ChatFormatting.GOLD));
        return 1;
    }
}
