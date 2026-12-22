package com.shopaholic;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.List;

public final class CasePools {
    public static final String[] NAMES = {"Мелочь", "Техника", "Понты", "Ключи и транспорт", "Недвижимость"};
    public static final int[] PRICES = {750, 7000, 50000, 400000, 3000000};
    public static final int[] COLORS = {-15357249, -12533673, -14513178, -6539595, -348155};

    private CasePools() {
    }

    private static ItemStack st(net.minecraft.item.Item item, int count) {
        return new ItemStack(item, count);
    }

    private static ItemStack g(Gadget gadget) {
        return new ItemStack(ModItems.gadget(gadget));
    }

    public static List<ItemStack> pool(int tier) {
        return switch (tier) {
            case 0 -> List.of(
                st(Items.BREAD, 8),
                st(Items.APPLE, 6),
                st(Items.COAL, 16),
                st(Items.TORCH, 32),
                st(Items.IRON_INGOT, 8),
                st(Items.GOLD_INGOT, 4),
                st(Items.EMERALD, 3),
                st(Items.COOKED_BEEF, 8),
                st(Items.ENDER_PEARL, 2)
            );
            case 1 -> List.of(
                g(Gadget.AIR_CONDITIONER),
                g(Gadget.SPINNER),
                g(Gadget.VACUUM),
                g(Gadget.MICROWAVE),
                g(Gadget.HAIRDRYER),
                g(Gadget.FAN),
                g(Gadget.IRON),
                g(Gadget.FRIDGE),
                g(Gadget.COFFEE)
            );
            case 2 -> List.of(
                g(Gadget.LAMP),
                g(Gadget.HUMIDIFIER),
                g(Gadget.SPEAKER),
                g(Gadget.TV),
                g(Gadget.CONSOLE),
                g(Gadget.DRONE),
                g(Gadget.WASHER),
                st(Items.TOTEM_OF_UNDYING, 1),
                st(Items.ENCHANTED_GOLDEN_APPLE, 1),
                st(Items.NETHERITE_SCRAP, 2),
                new ItemStack(ModItems.extra(Extra.ROLEX)),
                new ItemStack(ModItems.extra(Extra.DIAMOND_RING)),
                new ItemStack(ModItems.extra(Extra.DESIGNER_BAG))
            );
            case 3 -> List.of(
                st(Items.SADDLE, 1),
                st(Items.DIAMOND_HORSE_ARMOR, 1),
                st(Items.GOLDEN_HORSE_ARMOR, 1),
                st(Items.OAK_BOAT, 1),
                st(Items.MINECART, 1),
                st(Items.ELYTRA, 1),
                st(Items.NETHER_STAR, 1),
                st(Items.BEACON, 1),
                st(Items.NETHERITE_INGOT, 2)
            );
            default -> List.of(
                st(ModItems.KEY_APARTMENT, 1),
                st(ModItems.KEY_STUDIO, 1),
                st(ModItems.KEY_MANSION, 1)
            );
        };
    }

    public static int size(int tier) {
        return pool(tier).size();
    }
}
