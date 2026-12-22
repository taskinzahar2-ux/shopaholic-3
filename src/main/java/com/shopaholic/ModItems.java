package com.shopaholic;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Rarity;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

public final class ModItems {
    public static final Item PHONE = register("phone", Rarity.RARE, 1, PhoneItem::new);
    public static final Item KEY_APARTMENT = register("key_apartment", Rarity.RARE, 16, s -> new HouseKeyItem(s, HouseBuilder.Type.APARTMENT));
    public static final Item KEY_STUDIO = register("key_studio", Rarity.EPIC, 16, s -> new HouseKeyItem(s, HouseBuilder.Type.STUDIO));
    public static final Item KEY_MANSION = register("key_mansion", Rarity.EPIC, 16, s -> new HouseKeyItem(s, HouseBuilder.Type.MANSION));
    public static final Item KEY_MARKETPLACE = register("key_marketplace", Rarity.EPIC, 1, s -> new HouseKeyItem(s, HouseBuilder.Type.MARKETPLACE));

    public static final Map<Gadget, Item> GADGETS = new EnumMap<>(Gadget.class);
    public static final Map<Extra, Item> EXTRAS = new EnumMap<>(Extra.class);

    static {
        for (Gadget g : Gadget.values()) {
            RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, ShopaholicMod.id(g.id));
            Item.Settings props = new Item.Settings().registryKey(key).rarity(Rarity.UNCOMMON);
            props = g.durability > 0 ? props.maxDamage(g.durability) : props.maxCount(1);
            Item item = new GadgetItem(props, g);
            GADGETS.put(g, Registry.register(Registries.ITEM, key, item));
        }
        for (Extra e : Extra.values()) {
            RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, ShopaholicMod.id(e.id));
            Item.Settings props = new Item.Settings().registryKey(key).rarity(e.rarity());
            props = e.durability > 0 ? props.maxDamage(e.durability) : props.maxCount(e.maxCount);
            EXTRAS.put(e, Registry.register(Registries.ITEM, key, new ExtraItem(props, e)));
        }
    }

    private ModItems() {
    }

    public static Item gadget(Gadget g) {
        return GADGETS.get(g);
    }

    public static Item extra(Extra e) {
        return EXTRAS.get(e);
    }

    private static Item register(String name, Rarity rarity, int stackSize, Function<Item.Settings, Item> factory) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, ShopaholicMod.id(name));
        Item item = factory.apply(new Item.Settings().registryKey(key).rarity(rarity).maxCount(stackSize));
        return Registry.register(Registries.ITEM, key, item);
    }

    public static void init() {
    }
}
