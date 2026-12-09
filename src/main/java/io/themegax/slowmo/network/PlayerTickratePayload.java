package io.themegax.slowmo.network;

import io.themegax.slowmo.SlowmoMain;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: how many ticks per second this client's player runs at. */
public record PlayerTickratePayload(float tickrate) implements CustomPacketPayload {
    public static final Type<PlayerTickratePayload> TYPE = new Type<>(SlowmoMain.id("player_tickrate"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerTickratePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.FLOAT, PlayerTickratePayload::tickrate, PlayerTickratePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
