package com.kingsandmonsters.network;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.client.GuildScreen;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** What the guild menu shows: who is in your guild and who has invited you. */
public record GuildStatePayload(String guild, List<Member> members, Optional<UUID> leader, List<UUID> invites, int color, boolean open)
        implements CustomPacketPayload {
    public record Member(UUID id, String name) {
        static final StreamCodec<RegistryFriendlyByteBuf, Member> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Member::id, ByteBufCodecs.STRING_UTF8, Member::name, Member::new);
    }

    public static final Type<GuildStatePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KingsAndMonsters.MODID, "guild_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, GuildStatePayload::guild,
            Member.STREAM_CODEC.apply(ByteBufCodecs.list()), GuildStatePayload::members,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), GuildStatePayload::leader,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), GuildStatePayload::invites,
            ByteBufCodecs.VAR_INT, GuildStatePayload::color,
            ByteBufCodecs.BOOL, GuildStatePayload::open,
            GuildStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(GuildStatePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> GuildScreen.receive(payload));
    }
}
