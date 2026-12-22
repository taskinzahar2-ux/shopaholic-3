package com.shopaholic.net;

import com.shopaholic.ShopaholicMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record ActionPayload(int action, int a, int b, int c) implements CustomPayload {
    public static final CustomPayload.Id<ActionPayload> ID = new CustomPayload.Id<>(ShopaholicMod.id("action"));
    public static final PacketCodec<RegistryByteBuf, ActionPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.INTEGER, ActionPayload::action,
        PacketCodecs.INTEGER, ActionPayload::a,
        PacketCodecs.INTEGER, ActionPayload::b,
        PacketCodecs.INTEGER, ActionPayload::c,
        ActionPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
