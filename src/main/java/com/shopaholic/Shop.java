package com.shopaholic;

/** Daily discounts for the phone's tech tab. */
public final class Shop {
    private static final int[] DISCOUNTS = {0, 0, 0, 0, 10, 20, 30, 50};

    private Shop() {
    }

    public static int discount(long day, int index) {
        long x = day * 6364136223846793005L + (index + 1) * 1442695040888963407L;
        x ^= x >>> 29;
        x *= -4658895280553007687L;
        x ^= x >>> 32;
        return DISCOUNTS[(int) Math.floorMod(x, (long) DISCOUNTS.length)];
    }

    public static int price(Gadget gadget, int discount) {
        return price(gadget.price, discount);
    }

    public static int price(int base, int discount) {
        return Math.max(10, base * (100 - discount) / 100);
    }
}
