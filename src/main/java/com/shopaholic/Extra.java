package com.shopaholic;

import net.minecraft.util.Rarity;

/** Extra items with one-shot effects. Behaviour lives in {@link ExtraItem}. */
public enum Extra {
    POWER_BANK("power_bank", "Повербанк 20 000 мАч", "Power Bank 20,000 mAh",
        "Заряжает все повреждённые вещи в инвентаре.", 1500, 0, 16, 0, true),
    EARBUDS("earbuds", "Беспроводные наушники", "Wireless Earbuds",
        "Скорость и музыка. Но один наушник может потеряться!", 2500, 12, 1, 0, true),
    SNEAKERS("sneakers", "Кроссовки-лимитка", "Limited Sneakers",
        "Бег и прыжки на 2 минуты. Перезарядка 1 минута.", 9000, 0, 1, 1200, true),
    SHAWARMA("shawarma", "Шаурма с доставкой", "Shawarma",
        "Горячая и сытная. Работает только на голодный желудок.", 400, 0, 16, 0, true),
    BAG_OF_BAGS("bag_of_bags", "Пакет с пакетами", "Bag of Bags",
        "Внутри куча мелочи. И иногда ещё один пакет.", 300, 0, 16, 0, true),
    SCREEN_PROTECTOR("screen_protector", "Защитное стекло 9H", "Screen Protector 9H",
        "9 дополнительных сердец защиты на 5 минут.", 700, 0, 16, 0, true),
    LOTTERY_TICKET("lottery_ticket", "Лотерейный билет", "Lottery Ticket",
        "Стирай и жди чуда. Приз до 100 000 ₽.", 250, 0, 16, 0, true),
    ROLEX("rolex", "Ролексы", "Rolex",
        "Время - деньги: пропускает ночь. Перезарядка 5 минут.", 45000, 0, 1, 6000, true),
    DIAMOND_RING("diamond_ring", "Кольцо с бриллиантом", "Diamond Ring",
        "Сделай предложение жителю: он тебя полюбит (Герой деревни).", 120000, 0, 1, 0, true),
    DESIGNER_BAG("designer_bag", "Брендовая сумка", "Designer Bag",
        "Просто чтобы все видели. Все завидуют.", 60000, 0, 1, 1200, true),
    QUADCOPTER("quadcopter", "Квадрокоптер", "Quadcopter",
        "Взлёт и плавное парение. 8 полётов.", 15000, 8, 1, 0, true),
    INFLATABLE_POOL("inflatable_pool", "Надувной бассейн", "Inflatable Pool",
        "Раскладывает бассейн 5x5 с водой перед тобой.", 7000, 0, 1, 0, true),
    KEYCHAIN_SLOTS("keychain_slots", "Брелок-слоты", "Keychain Slots",
        "Карманный автомат: 200 ₽ за прокрутку.", 3000, 0, 1, 20, true),
    CASH_BUNDLE("cash_bundle", "Пачка наличных", "Cash Bundle",
        "1 000 ₽. ПКМ: положить на счёт. Выдаётся банкоматом.", 1000, 0, 64, 0, false);

    public final String id;
    public final String ruName;
    public final String enName;
    public final String description;
    public final int price;
    public final int durability;
    public final int maxCount;
    public final int cooldown;
    /** Sold in the phone's tech tab. */
    public final boolean inShop;

    Extra(String id, String ruName, String enName, String description, int price, int durability, int maxCount, int cooldown, boolean inShop) {
        this.id = id;
        this.ruName = ruName;
        this.enName = enName;
        this.description = description;
        this.price = price;
        this.durability = durability;
        this.maxCount = maxCount;
        this.cooldown = cooldown;
        this.inShop = inShop;
    }

    public Rarity rarity() {
        return this.price >= 40000 ? Rarity.EPIC : (this.price >= 5000 ? Rarity.RARE : Rarity.UNCOMMON);
    }
}
