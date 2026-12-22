package com.shopaholic;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;

import java.util.function.Function;

public final class ModBlocks {
    public static final Block SHOP = register("shop", s -> new PhoneBlock(s, 0));
    public static final Block SLOT_MACHINE = register("slot_machine", s -> new PhoneBlock(s, 4));
    public static final Block COIN_FLIP = register("coin_flip", s -> new PhoneBlock(s, 5));
    public static final Block ATM = register("atm", AtmBlock::new);
    public static final Block CASE_SMALL = register("case_small", s -> new CaseBlock(s, 0));
    public static final Block CASE_TECH = register("case_tech", s -> new CaseBlock(s, 1));
    public static final Block CASE_SWAG = register("case_swag", s -> new CaseBlock(s, 2));
    public static final Block CASE_KEYS = register("case_keys", s -> new CaseBlock(s, 3));
    public static final Block CASE_ESTATE = register("case_estate", s -> new CaseBlock(s, 4));

    private ModBlocks() {
    }

    public static Block caseBlock(int tier) {
        return switch (tier) {
            case 0 -> CASE_SMALL;
            case 1 -> CASE_TECH;
            case 2 -> CASE_SWAG;
            case 3 -> CASE_KEYS;
            default -> CASE_ESTATE;
        };
    }

    private static Block register(String name, Function<AbstractBlock.Settings, Block> factory) {
        RegistryKey<Block> blockKey = RegistryKey.of(RegistryKeys.BLOCK, ShopaholicMod.id(name));
        AbstractBlock.Settings props = AbstractBlock.Settings.create()
            .registryKey(blockKey)
            .strength(3.0F)
            .sounds(BlockSoundGroup.METAL)
            .luminance(state -> 7);
        Block block = Registry.register(Registries.BLOCK, blockKey, factory.apply(props));
        RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, ShopaholicMod.id(name));
        Registry.register(Registries.ITEM, itemKey,
            new BlockItem(block, new Item.Settings().registryKey(itemKey).useBlockPrefixedTranslationKey()));
        return block;
    }

    public static void init() {
    }
}
