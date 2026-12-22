package com.shopaholic;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class Coins {
    public static final int START_BALANCE = 3000;

    public static final AttachmentType<Integer> BALANCE = AttachmentRegistry.<Integer>builder()
        .persistent(Codec.INT)
        .copyOnDeath()
        .initializer(() -> START_BALANCE)
        .buildAndRegister(ShopaholicMod.id("balance"));

    public static final AttachmentType<Integer> ORDERS = AttachmentRegistry.<Integer>builder()
        .persistent(Codec.INT)
        .copyOnDeath()
        .initializer(() -> 0)
        .buildAndRegister(ShopaholicMod.id("orders"));

    public static final AttachmentType<List<Integer>> COLLECTED = AttachmentRegistry.<List<Integer>>builder()
        .persistent(Codec.INT.listOf())
        .copyOnDeath()
        .initializer(() -> List.of(0, 0, 0, 0, 0))
        .buildAndRegister(ShopaholicMod.id("collected"));

    public static final AttachmentType<Boolean> GOT_PHONE = AttachmentRegistry.<Boolean>builder()
        .persistent(Codec.BOOL)
        .copyOnDeath()
        .initializer(() -> false)
        .buildAndRegister(ShopaholicMod.id("got_phone"));

    private Coins() {
    }

    public static void init() {
    }

    public static int balance(PlayerEntity player) {
        return player.getAttachedOrCreate(BALANCE);
    }

    public static void add(PlayerEntity player, int amount) {
        long v = (long) balance(player) + amount;
        player.setAttached(BALANCE, (int) Math.min(Integer.MAX_VALUE, Math.max(0L, v)));
    }

    public static boolean spend(PlayerEntity player, int amount) {
        int b = balance(player);
        if (amount < 0 || b < amount) {
            return false;
        }
        player.setAttached(BALANCE, b - amount);
        return true;
    }

    public static int orders(PlayerEntity player) {
        return player.getAttachedOrCreate(ORDERS);
    }

    public static void addOrder(PlayerEntity player) {
        player.setAttached(ORDERS, orders(player) + 1);
    }

    public static List<Integer> collected(PlayerEntity player) {
        List<Integer> list = player.getAttachedOrCreate(COLLECTED);
        List<Integer> out = new ArrayList<>(list);
        while (out.size() < 5) {
            out.add(0);
        }
        return out;
    }

    public static void setCollected(PlayerEntity player, List<Integer> list) {
        player.setAttached(COLLECTED, List.copyOf(list));
    }

    public static void giveItem(PlayerEntity player, ItemStack stack) {
        player.getInventory().insertStack(stack);
        if (!stack.isEmpty()) {
            player.dropItem(stack, false);
        }
    }

    public static void broadcast(ServerPlayerEntity from, Text message) {
        MinecraftServer server = from.getServer();
        if (server != null) {
            server.getPlayerManager().broadcast(message, false);
        }
    }
}
