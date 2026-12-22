package com.shopaholic.net;

import com.shopaholic.ShopaholicMod;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

public record ResultPayload(int kind, List<Integer> data, ItemStack stack) implements CustomPayload {
    public static final CustomPayload.Id<ResultPayload> ID = new CustomPayload.Id<>(ShopaholicMod.id("result"));
    public static final PacketCodec<RegistryByteBuf, ResultPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.INTEGER, ResultPayload::kind,
        PacketCodecs.INTEGER.collect(PacketCodecs.toList()), ResultPayload::data,
        ItemStack.OPTIONAL_PACKET_CODEC, ResultPayload::stack,
        ResultPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
