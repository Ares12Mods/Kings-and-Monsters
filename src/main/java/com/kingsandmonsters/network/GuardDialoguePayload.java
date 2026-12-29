package com.kingsandmonsters.network;

import net.minecraft.network.FriendlyByteBuf;
import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.client.GuardDialogueScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

public record GuardDialoguePayload(int guardId, boolean paid, boolean trusted, int boss)
        implements CustomPacketPayload {
    public static final Type<GuardDialoguePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(KingsAndMonsters.MODID, "guard_dialogue"));
    public static final StreamCodec<FriendlyByteBuf, GuardDialoguePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, GuardDialoguePayload::guardId,
                    ByteBufCodecs.BOOL, GuardDialoguePayload::paid,
                    ByteBufCodecs.BOOL, GuardDialoguePayload::trusted,
                    ByteBufCodecs.VAR_INT, GuardDialoguePayload::boss, GuardDialoguePayload::new);

    /** Who the speaker sends the player to for work: the King, the camp's captain, or himself. */
    public static final int KING = 0;
    public static final int CAPTAIN = 1;
    public static final int SPEAKER = 2;

    @Override
    public Type<GuardDialoguePayload> type() {
        return TYPE;
    }

    public static void handle(GuardDialoguePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                GuardDialogueScreen.open(payload);
            }
        });
    }
}
