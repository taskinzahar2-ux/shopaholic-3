package com.shopaholic;

import com.shopaholic.net.Net;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ShopaholicMod implements ModInitializer {
    public static final String MOD_ID = "shopaholic";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Coins.init();
        ModItems.init();
        ModBlocks.init();
        Net.registerCommon();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Tasks.tick(server);
            Spinner.tick(server);
            Casino.tick(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Tasks.clear();
            Spinner.clear();
            PhoneServer.clear();
            Casino.clear();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity p = handler.getPlayer();
            if (!p.getAttachedOrCreate(Coins.GOT_PHONE)) {
                Coins.giveItem(p, new ItemStack(ModItems.PHONE));
                p.setAttached(Coins.GOT_PHONE, true);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Casino.onDisconnect(handler.getPlayer()));

        ItemGroup tab = FabricItemGroup.builder()
            .icon(() -> new ItemStack(ModItems.PHONE))
            .displayName(Text.translatable("itemGroup.shopaholic"))
            .entries((params, output) -> {
                output.add(ModItems.PHONE);
                output.add(ModItems.KEY_APARTMENT);
                output.add(ModItems.KEY_STUDIO);
                output.add(ModItems.KEY_MANSION);
                output.add(ModItems.KEY_MARKETPLACE);
                for (Gadget g : Gadget.values()) {
                    output.add(ModItems.gadget(g));
                }
                for (Extra e : Extra.values()) {
                    output.add(ModItems.extra(e));
                }
                output.add(ModBlocks.SHOP);
                output.add(ModBlocks.ATM);
                output.add(ModBlocks.SLOT_MACHINE);
                output.add(ModBlocks.COIN_FLIP);
                for (int t = 0; t < 5; t++) {
                    output.add(ModBlocks.caseBlock(t));
                }
            })
            .build();
        Registry.register(Registries.ITEM_GROUP, RegistryKey.of(RegistryKeys.ITEM_GROUP, id("main")), tab);
    }
}
