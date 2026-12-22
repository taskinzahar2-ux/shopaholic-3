package com.shopaholic;

import net.minecraft.item.Item;

import java.util.ArrayList;
import java.util.List;

/** Everything the phone's tech tab sells: gadgets first, then the extra items. */
public final class Catalog {
    public record Entry(Item item, String ruName, String description, int price) {
    }

    private static List<Entry> entries;

    private Catalog() {
    }

    public static List<Entry> all() {
        if (entries == null) {
            List<Entry> list = new ArrayList<>();
            for (Gadget g : Gadget.values()) {
                list.add(new Entry(ModItems.gadget(g), g.ruName, g.description, g.price));
            }
            for (Extra e : Extra.values()) {
                if (e.inShop) {
                    list.add(new Entry(ModItems.extra(e), e.ruName, e.description, e.price));
                }
            }
            entries = list;
        }
        return entries;
    }
}
