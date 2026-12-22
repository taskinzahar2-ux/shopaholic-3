package com.shopaholic.net;

import com.shopaholic.ShopaholicMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

public record StatePayload(int balance, int orders, List<Integer> collected, int page) implements CustomPayload {
    public static final CustomPayload.Id<StatePayload> ID = new CustomPayload.Id<>(ShopaholicMod.id("state"));
    public static final PacketCodec<RegistryByteBuf, StatePayload> CODEC = PacketCodec.tuple(
        PacketCodecs.INTEGER, StatePayload::balance,
        PacketCodecs.INTEGER, StatePayload::orders,
        PacketCodecs.INTEGER.collect(PacketCodecs.toList()), StatePayload::collected,
        PacketCodecs.INTEGER, StatePayload::page,
        StatePayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
