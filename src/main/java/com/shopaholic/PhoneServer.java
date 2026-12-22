package com.shopaholic;

import com.shopaholic.net.ActionPayload;
import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;
import com.shopaholic.net.StatePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server side of the phone: every button press from the UI ends up in {@link #handle}. */
public final class PhoneServer {
    public static final int[] SLOT_BETS = {100, 250, 500, 1000, 5000};
    public static final int[] FLIP_BETS = {100, 500, 2500, 10000};
    public static final int MARKET_PRICE = 10_000_000;

    private static final int[] WEIGHTS = {5, 4, 3, 2, 1};
    // Multipliers of the bet for three equal symbols. Two equal give back 90%. Total return ~94%.
    private static final int[] PAYOUT = {4, 6, 12, 30, 100};
    /** Keys can only drop from bets at or above this (their value does not scale with the bet). */
    public static final int KEY_MIN_BET = 1000;
    private static final Map<UUID, Long> BUSY = new HashMap<>();

    private PhoneServer() {
    }

    public static void clear() {
        BUSY.clear();
    }

    public static void sync(ServerPlayerEntity p, int page) {
        ServerPlayNetworking.send(p, new StatePayload(Coins.balance(p), Coins.orders(p), Coins.collected(p), page));
    }

    public static void open(ServerPlayerEntity p, int page) {
        sync(p, page);
    }

    public static void openCase(ServerPlayerEntity p, BlockPos pos, int tier) {
        send(p, Net.R_CASE_SCREEN, List.of(tier, pos.getX(), pos.getY(), pos.getZ()));
    }

    static void send(ServerPlayerEntity p, int kind, List<Integer> data) {
        ServerPlayNetworking.send(p, new ResultPayload(kind, data, ItemStack.EMPTY));
    }

    static void reject(ServerPlayerEntity p, String text) {
        Msg.say(p, text, Formatting.RED);
        Msg.sound(p, SoundEvents.ENTITY_VILLAGER_NO, 1.0F);
        send(p, Net.R_REJECT, List.of());
        sync(p, -1);
    }

    static boolean busy(ServerPlayerEntity p) {
        MinecraftServer s = p.getServer();
        if (s == null) {
            return true;
        }
        Long until = BUSY.get(p.getUuid());
        return until != null && s.getTicks() < until;
    }

    static void setBusy(ServerPlayerEntity p, int ticks) {
        MinecraftServer s = p.getServer();
        if (s != null) {
            BUSY.put(p.getUuid(), (long) s.getTicks() + ticks);
        }
    }

    public static void handle(ServerPlayerEntity p, ActionPayload a) {
        switch (a.action()) {
            case Net.A_BUY_CASE -> buyCase(p, a.a());
            case Net.A_BUY_GADGET -> buyGadget(p, a.a());
            case Net.A_SELL -> sell(p, a.a(), a.b() == 1);
            case Net.A_SPIN -> spin(p, a.a());
            case Net.A_FLIP -> flip(p, a.a(), a.b());
            case Net.A_OPEN_CRATE -> openCrate(p, new BlockPos(a.a(), a.b(), a.c()));
            case Net.A_SYNC -> sync(p, -1);
            case Net.A_PLINKO -> Casino.plinko(p, a.a());
            case Net.A_MINES_START -> Casino.minesStart(p, a.a());
            case Net.A_MINES_PICK -> Casino.minesPick(p, a.a());
            case Net.A_MINES_CASH -> Casino.minesCash(p);
            case Net.A_MINES_RESUME -> Casino.minesResume(p);
            case Net.A_CRASH_START -> Casino.crashStart(p, a.a());
            case Net.A_CRASH_CASH -> Casino.crashCash(p);
            case Net.A_CRASH_RESUME -> Casino.crashResume(p);
            case Net.A_UPGRADE -> Casino.upgrade(p, a.a(), a.b());
            case Net.A_BUY_MARKET -> buyMarket(p);
            default -> {
            }
        }
    }

    private static void buyCase(ServerPlayerEntity p, int tier) {
        if (tier < 0 || tier > 4) {
            return;
        }
        int price = CasePools.PRICES[tier];
        if (!Coins.spend(p, price)) {
            reject(p, "Не хватает денег! Нужно " + price + " ₽.");
            return;
        }
        Coins.addOrder(p);
        CaseDrop.order(p, tier);
        Msg.say(p, "Заказ оформлен: " + CasePools.NAMES[tier] + ". Доставка с неба, бесплатно!", Formatting.GREEN);
        sync(p, -1);
    }

    private static void buyGadget(ServerPlayerEntity p, int index) {
        List<Catalog.Entry> all = Catalog.all();
        if (index < 0 || index >= all.size()) {
            return;
        }
        Catalog.Entry g = all.get(index);
        long day = p.getWorld().getTimeOfDay() / 24000L;
        int price = Shop.price(g.price(), Shop.discount(day, index));
        if (!Coins.spend(p, price)) {
            reject(p, "Не хватает денег! Нужно " + price + " ₽.");
            return;
        }
        Coins.giveItem(p, new ItemStack(g.item()));
        Coins.addOrder(p);
        Msg.say(p, "Куплено: " + g.ruName() + " за " + price + " ₽. Спасибо за покупку!", Formatting.GREEN);
        Msg.sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F);
        sync(p, -1);
    }

    private static void buyMarket(ServerPlayerEntity p) {
        if (!Coins.spend(p, MARKET_PRICE)) {
            reject(p, "Не хватает денег! Нужно " + Casino.fmt(MARKET_PRICE) + " ₽.");
            return;
        }
        Coins.addOrder(p);
        Coins.giveItem(p, new ItemStack(ModItems.KEY_MARKETPLACE));
        Msg.say(p, "Ключи от МАРКЕТПЛЕЙСА у тебя! Выбери место и используй их.", Formatting.GOLD);
        Msg.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0F);
        sync(p, -1);
    }

    private static void sell(ServerPlayerEntity p, int slot, boolean all) {
        PlayerInventory inv = p.getInventory();
        if (slot < 0 || slot >= 36) {
            return;
        }
        ItemStack s = inv.getStack(slot);
        if (s.isEmpty()) {
            return;
        }
        int n = all ? s.getCount() : 1;
        int price = Prices.total(s.copyWithCount(n));
        if (price <= 0) {
            Msg.bar(p, "Это нельзя продать.", Formatting.RED);
            return;
        }
        s.decrement(n);
        Coins.add(p, price);
        Msg.sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2F);
        sync(p, -1);
    }

    private static int pick(Random r) {
        int roll = r.nextInt(15);
        int acc = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            acc += WEIGHTS[i];
            if (roll < acc) {
                return i;
            }
        }
        return 0;
    }

    private static void spin(ServerPlayerEntity p, int betIndex) {
        if (betIndex < 0 || betIndex >= SLOT_BETS.length || busy(p)) {
            return;
        }
        int bet = SLOT_BETS[betIndex];
        if (!Coins.spend(p, bet)) {
            reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        setBusy(p, 50);
        Random r = p.getRandom();
        int a = pick(r);
        int b = pick(r);
        int c = pick(r);
        int mult = bet / 100;
        int jackpot = 0;
        int payout;
        if (a == b && b == c) {
            payout = PAYOUT[a] * mult * 100;
            if (a == 4 && bet >= KEY_MIN_BET) {
                jackpot = 1;
                ItemStack key = new ItemStack(r.nextInt(10) < 3 ? ModItems.KEY_STUDIO : ModItems.KEY_APARTMENT);
                Text keyName = key.getName();
                Coins.giveItem(p, key);
                announce(p, "777! ", " сорвал джекпот в автомате и получил: ", keyName);
            }
        } else if (a != b && b != c && a != c) {
            payout = 0;
        } else {
            payout = bet * 9 / 10;
        }
        if (bet >= KEY_MIN_BET && r.nextInt(20000) == 0) {
            jackpot = 1;
            ItemStack key = new ItemStack(ModItems.KEY_MANSION);
            Text keyName = key.getName();
            Coins.giveItem(p, key);
            announce(p, "НЕВЕРОЯТНО! ", " выиграл в автомате: ", keyName);
        }
        if (payout > 0) {
            Coins.add(p, payout);
        }
        send(p, Net.R_SLOT, List.of(a, b, c, payout, bet, jackpot));
        sync(p, -1);
    }

    private static void flip(ServerPlayerEntity p, int betIndex, int side) {
        if (betIndex < 0 || betIndex >= FLIP_BETS.length || (side != 0 && side != 1) || busy(p)) {
            return;
        }
        int bet = FLIP_BETS[betIndex];
        if (!Coins.spend(p, bet)) {
            reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        setBusy(p, 40);
        boolean win = p.getRandom().nextInt(100) < 47;
        int landed = win ? side : 1 - side;
        int payout = win ? bet * 2 : 0;
        if (payout > 0) {
            Coins.add(p, payout);
        }
        send(p, Net.R_FLIP, List.of(landed, win ? 1 : 0, bet, payout));
        sync(p, -1);
    }

    static void announce(ServerPlayerEntity p, String head, String mid, Text what) {
        MinecraftServer s = p.getServer();
        if (s == null) {
            return;
        }
        Tasks.later(s, 50, () -> Coins.broadcast(p,
            Text.literal(head).formatted(Formatting.RED, Formatting.BOLD)
                .append(p.getDisplayName())
                .append(Text.literal(mid).formatted(Formatting.YELLOW))
                .append(what)));
    }

    private static void openCrate(ServerPlayerEntity p, BlockPos pos) {
        ServerWorld level = (ServerWorld) p.getWorld();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CaseBlock cb)) {
            reject(p, "Кейса уже нет.");
            return;
        }
        if (p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 100.0) {
            reject(p, "Ты слишком далеко от кейса.");
            return;
        }
        int tier = cb.tier();
        List<ItemStack> pool = CasePools.pool(tier);
        List<Integer> col = Coins.collected(p);
        int mask = col.get(tier);
        int full = (1 << pool.size()) - 1;
        if ((mask & full) == full) {
            mask = 0;
        }
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) {
            if ((mask & (1 << i)) == 0) {
                free.add(i);
            }
        }
        int idx = free.get(p.getRandom().nextInt(free.size()));
        mask |= 1 << idx;
        col.set(tier, mask);
        Coins.setCollected(p, col);

        ItemStack prize = pool.get(idx).copy();
        Text name = prize.getName();
        int count = prize.getCount();
        boolean fat = tier >= 3;
        level.removeBlock(pos, false);
        Coins.giveItem(p, prize);
        ServerPlayNetworking.send(p, new ResultPayload(Net.R_CASE_RESULT, List.of(tier, idx), pool.get(idx).copy()));
        sync(p, -1);

        MinecraftServer s = p.getServer();
        if (s != null) {
            Tasks.later(s, 110, () -> {
                Msg.say(p, CasePools.NAMES[tier] + ": " + count + "x " + name.getString(), Formatting.AQUA);
                if (fat) {
                    Coins.broadcast(p, Text.literal("ЖИРНЫЙ ЗАКАЗ! ").formatted(Formatting.RED, Formatting.BOLD)
                        .append(p.getDisplayName())
                        .append(Text.literal(" открыл кейс «" + CasePools.NAMES[tier] + "» и получил: ").formatted(Formatting.YELLOW))
                        .append(name));
                }
            });
        }
    }
}
