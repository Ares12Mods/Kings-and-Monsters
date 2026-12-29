package com.kingsandmonsters.network;

import net.minecraft.network.FriendlyByteBuf;
import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.item.SpearStab;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Sent when the Hunter's Spear is stabbed; the server decides if it works. */
public record SpearStabPayload() implements CustomPacketPayload {
    public static final Type<SpearStabPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KingsAndMonsters.MODID, "spear_stab"));
    public static final StreamCodec<FriendlyByteBuf, SpearStabPayload> STREAM_CODEC =
            StreamCodec.of((buffer, payload) -> {}, buffer -> new SpearStabPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(SpearStabPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SpearStab.stab(player);
            }
        });
    }
}
