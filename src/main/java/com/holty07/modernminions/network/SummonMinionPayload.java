package com.holty07.modernminions.network;

import com.holty07.modernminions.ModernMinions;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SummonMinionPayload() implements CustomPacketPayload {

    public static final Type<SummonMinionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ModernMinions.MODID, "summon_minion")
    );

    public static final StreamCodec<ByteBuf, SummonMinionPayload> STREAM_CODEC =
            StreamCodec.unit(new SummonMinionPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
