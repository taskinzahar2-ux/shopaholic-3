package com.shopaholic;

import com.shopaholic.net.Net;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * New casino games: Plinko, Mines, Crash and the Upgrader.
 * All maths lives here on the server; the client only animates what it is told.
 */
public final class Casino {
    public static final int[] BETS = {100, 500, 2500, 10000};

    // Plinko: 8 rows, 9 buckets, payouts in 1/100 of the bet (~97% return)
    public static final int PLINKO_ROWS = 8;
    public static final int[] PLINKO_MULT = {900, 280, 120, 75, 50, 75, 120, 280, 900};

    // Mines: 5x5 field
    public static final int MINES_TILES = 25;
    public static final int MINES_COUNT = 5;
    public static final double MINES_EDGE = 0.96;

    // Crash: multiplier = exp(RATE * ticks)
    public static final double CRASH_RATE = 0.0035;
    public static final double CRASH_EDGE = 0.96;
    public static final double CRASH_MAX = 200.0;

    // Upgrader: multipliers in 1/100, win chance = 95% / multiplier
    public static final int[] UPGRADE_MULT = {150, 200, 300, 500, 1000};

    private static final Map<UUID, MinesGame> MINES = new HashMap<>();
    private static final Map<UUID, CrashGame> CRASH = new HashMap<>();

    private Casino() {
    }

    public static void clear() {
        MINES.clear();
        CRASH.clear();
    }

    public static String fmt(int v) {
        String s = Integer.toString(Math.abs(v));
        StringBuilder sb = new StringBuilder();
        int cnt = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            sb.append(s.charAt(i));
            if (++cnt % 3 == 0 && i > 0) {
                sb.append(' ');
            }
        }
        String res = sb.reverse().toString();
        return v < 0 ? "-" + res : res;
    }

    private static boolean badBet(int idx) {
        return idx < 0 || idx >= BETS.length;
    }

    private static int toInt(long v) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, v));
    }

    private static void bigWin(ServerPlayerEntity p, String game, int payout, int bet) {
        if (payout >= 50_000 && payout >= bet * 10L) {
            Coins.broadcast(p, Text.literal("КАЗИНО! ").formatted(Formatting.RED, Formatting.BOLD)
                .append(p.getDisplayName())
                .append(Text.literal(" сорвал " + fmt(payout) + " ₽ в игре «" + game + "»").formatted(Formatting.YELLOW)));
        }
    }

    // ---------------------------------------------------------------- Plinko

    public static void plinko(ServerPlayerEntity p, int betIdx) {
        if (badBet(betIdx) || PhoneServer.busy(p)) {
            return;
        }
        int bet = BETS[betIdx];
        if (!Coins.spend(p, bet)) {
            PhoneServer.reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        PhoneServer.setBusy(p, 40);
        Random r = p.getRandom();
        int path = 0;
        int bucket = 0;
        for (int i = 0; i < PLINKO_ROWS; i++) {
            if (r.nextBoolean()) {
                path |= 1 << i;
                bucket++;
            }
        }
        int payout = toInt((long) bet * PLINKO_MULT[bucket] / 100L);
        Coins.add(p, payout);
        PhoneServer.send(p, Net.R_PLINKO, List.of(bucket, path, payout, bet));
        PhoneServer.sync(p, -1);
        bigWin(p, "Плинко", payout, bet);
    }

    // ----------------------------------------------------------------- Mines

    private static final class MinesGame {
        final int bet;
        final int mines;
        int open;
        int safe;

        MinesGame(int bet, int mines) {
            this.bet = bet;
            this.mines = mines;
        }
    }

    public static double minesMult(int safe) {
        double m = 1.0;
        for (int i = 0; i < safe; i++) {
            m *= (double) (MINES_TILES - i) / (double) (MINES_TILES - MINES_COUNT - i);
        }
        return m * MINES_EDGE;
    }

    public static int minesPayout(int bet, int safe) {
        return toInt((long) Math.floor(bet * minesMult(safe)));
    }

    /** data: state(0 start,1 safe,2 boom,3 cashed), tile, safe, payoutNow, bet, minesMask, openMask, nextPayout */
    private static void minesSend(ServerPlayerEntity p, int state, int tile, MinesGame g, boolean reveal) {
        int payoutNow = g.safe > 0 ? minesPayout(g.bet, g.safe) : 0;
        int next = g.safe < MINES_TILES - MINES_COUNT ? minesPayout(g.bet, g.safe + 1) : 0;
        PhoneServer.send(p, Net.R_MINES, List.of(state, tile, g.safe, payoutNow, g.bet, reveal ? g.mines : 0, g.open, next));
    }

    public static void minesStart(ServerPlayerEntity p, int betIdx) {
        if (badBet(betIdx)) {
            return;
        }
        MinesGame existing = MINES.get(p.getUuid());
        if (existing != null) {
            minesSend(p, 1, -1, existing, false);
            return;
        }
        int bet = BETS[betIdx];
        if (!Coins.spend(p, bet)) {
            PhoneServer.reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        Random r = p.getRandom();
        int mask = 0;
        int placed = 0;
        while (placed < MINES_COUNT) {
            int t = r.nextInt(MINES_TILES);
            if ((mask & (1 << t)) == 0) {
                mask |= 1 << t;
                placed++;
            }
        }
        MinesGame g = new MinesGame(bet, mask);
        MINES.put(p.getUuid(), g);
        minesSend(p, 0, -1, g, false);
        PhoneServer.sync(p, -1);
    }

    public static void minesPick(ServerPlayerEntity p, int tile) {
        MinesGame g = MINES.get(p.getUuid());
        if (g == null || tile < 0 || tile >= MINES_TILES || (g.open & (1 << tile)) != 0) {
            return;
        }
        if ((g.mines & (1 << tile)) != 0) {
            g.open |= 1 << tile;
            MINES.remove(p.getUuid());
            minesSend(p, 2, tile, g, true);
            Msg.sound(p, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0F);
            PhoneServer.sync(p, -1);
            return;
        }
        g.open |= 1 << tile;
        g.safe++;
        Msg.sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F + g.safe * 0.04F);
        if (g.safe >= MINES_TILES - MINES_COUNT) {
            finishMines(p, g, tile);
        } else {
            minesSend(p, 1, tile, g, false);
        }
    }

    public static void minesCash(ServerPlayerEntity p) {
        MinesGame g = MINES.get(p.getUuid());
        if (g == null || g.safe < 1) {
            return;
        }
        finishMines(p, g, -1);
    }

    private static void finishMines(ServerPlayerEntity p, MinesGame g, int tile) {
        MINES.remove(p.getUuid());
        int payout = minesPayout(g.bet, g.safe);
        Coins.add(p, payout);
        minesSend(p, 3, tile, g, true);
        Msg.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0F);
        PhoneServer.sync(p, -1);
        bigWin(p, "Сапёр", payout, g.bet);
    }

    public static void minesResume(ServerPlayerEntity p) {
        MinesGame g = MINES.get(p.getUuid());
        if (g != null) {
            minesSend(p, 1, -1, g, false);
        }
    }

    // ----------------------------------------------------------------- Crash

    private static final class CrashGame {
        final int bet;
        final long startTick;
        final double crash;

        CrashGame(int bet, long startTick, double crash) {
            this.bet = bet;
            this.startTick = startTick;
            this.crash = crash;
        }
    }

    public static double crashMult(long ticks) {
        return Math.exp(CRASH_RATE * ticks);
    }

    /** data: state(0 running,1 cashed,2 bust), multX100, payout, bet, crashX100 (or 0 while running), elapsedTicks */
    private static void crashSend(ServerPlayerEntity p, int state, double mult, int payout, int bet, double crash, long elapsed) {
        PhoneServer.send(p, Net.R_CRASH, List.of(state, (int) Math.floor(mult * 100), payout, bet,
            state == 0 ? 0 : (int) Math.floor(crash * 100), (int) elapsed));
    }

    public static void crashStart(ServerPlayerEntity p, int betIdx) {
        MinecraftServer server = p.getServer();
        if (server == null || badBet(betIdx)) {
            return;
        }
        CrashGame existing = CRASH.get(p.getUuid());
        if (existing != null) {
            crashResume(p);
            return;
        }
        int bet = BETS[betIdx];
        if (!Coins.spend(p, bet)) {
            PhoneServer.reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        double u = p.getRandom().nextDouble();
        double crash = Math.max(1.0, CRASH_EDGE / (1.0 - u));
        crash = Math.min(CRASH_MAX, Math.floor(crash * 100.0) / 100.0);
        CRASH.put(p.getUuid(), new CrashGame(bet, server.getTicks(), crash));
        crashSend(p, 0, 1.0, 0, bet, 0, 0);
        PhoneServer.sync(p, -1);
    }

    public static void crashCash(ServerPlayerEntity p) {
        MinecraftServer server = p.getServer();
        CrashGame g = CRASH.get(p.getUuid());
        if (server == null || g == null) {
            return;
        }
        long elapsed = server.getTicks() - g.startTick;
        double m = crashMult(elapsed);
        if (m >= g.crash) {
            bust(p, g, elapsed);
            return;
        }
        cashCrash(p, g, m, elapsed);
    }

    private static void cashCrash(ServerPlayerEntity p, CrashGame g, double m, long elapsed) {
        CRASH.remove(p.getUuid());
        double shown = Math.floor(m * 100.0) / 100.0;
        int payout = toInt((long) Math.floor(g.bet * shown));
        Coins.add(p, payout);
        crashSend(p, 1, shown, payout, g.bet, g.crash, elapsed);
        Msg.sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.2F);
        PhoneServer.sync(p, -1);
        bigWin(p, "Ракета-краш", payout, g.bet);
    }

    private static void bust(ServerPlayerEntity p, CrashGame g, long elapsed) {
        CRASH.remove(p.getUuid());
        crashSend(p, 2, g.crash, 0, g.bet, g.crash, elapsed);
        Msg.sound(p, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0F);
        PhoneServer.sync(p, -1);
    }

    public static void crashResume(ServerPlayerEntity p) {
        MinecraftServer server = p.getServer();
        CrashGame g = CRASH.get(p.getUuid());
        if (server != null && g != null) {
            crashSend(p, 0, 1.0, 0, g.bet, 0, server.getTicks() - g.startTick);
        }
    }

    // -------------------------------------------------------------- Upgrader

    /** data: win, roll(0..9999), chance(0..10000), payout, bet, multX100 */
    public static void upgrade(ServerPlayerEntity p, int betIdx, int multIdx) {
        if (badBet(betIdx) || multIdx < 0 || multIdx >= UPGRADE_MULT.length || PhoneServer.busy(p)) {
            return;
        }
        int bet = BETS[betIdx];
        if (!Coins.spend(p, bet)) {
            PhoneServer.reject(p, "Не хватает денег! Ставка " + bet + " ₽.");
            return;
        }
        PhoneServer.setBusy(p, 50);
        int mult = UPGRADE_MULT[multIdx];
        int chance = 950_000 / mult;
        int roll = p.getRandom().nextInt(10_000);
        boolean win = roll < chance;
        int payout = win ? toInt((long) bet * mult / 100L) : 0;
        Coins.add(p, payout);
        PhoneServer.send(p, Net.R_UPGRADE, List.of(win ? 1 : 0, roll, chance, payout, bet, mult));
        PhoneServer.sync(p, -1);
        if (win) {
            bigWin(p, "Апгрейдер", payout, bet);
        }
    }

    // ---------------------------------------------------------- pocket slots

    private static final String[] POCKET_NAMES = {"ВИШНЯ", "ЯГОДА", "КОЛОКОЛ", "АЛМАЗ", "СЕМЁРКА"};
    private static final int[] POCKET_WEIGHTS = {5, 4, 3, 2, 1};
    private static final int[] POCKET_MULT = {5, 8, 15, 40, 150};

    private static int pocketPick(Random r) {
        int roll = r.nextInt(15);
        int acc = 0;
        for (int i = 0; i < POCKET_WEIGHTS.length; i++) {
            acc += POCKET_WEIGHTS[i];
            if (roll < acc) {
                return i;
            }
        }
        return 0;
    }

    /** The keychain: 200 rubles per spin, ~89% return. */
    public static void pocketSlots(ServerPlayerEntity p) {
        int bet = 200;
        if (!Coins.spend(p, bet)) {
            Msg.bar(p, "Не хватает денег: ставка 200 ₽", Formatting.RED);
            return;
        }
        Random r = p.getRandom();
        int a = pocketPick(r);
        int b = pocketPick(r);
        int c = pocketPick(r);
        int payout;
        if (a == b && b == c) {
            payout = bet * POCKET_MULT[a];
        } else if (a != b && b != c && a != c) {
            payout = 0;
        } else {
            payout = bet * 55 / 100;
        }
        Coins.add(p, payout);
        Formatting color = payout > bet ? Formatting.GOLD : (payout > 0 ? Formatting.YELLOW : Formatting.GRAY);
        Msg.say(p, "[" + POCKET_NAMES[a] + "] [" + POCKET_NAMES[b] + "] [" + POCKET_NAMES[c] + "]  "
            + (payout > bet ? "+" + fmt(payout - bet) + " ₽" : (payout > 0 ? "возврат " + fmt(payout) + " ₽" : "мимо")), color);
        PhoneServer.sync(p, -1);
        bigWin(p, "Брелок-слоты", payout, bet);
    }

    // ------------------------------------------------------------- lifecycle

    public static void tick(MinecraftServer server) {
        if (CRASH.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, CrashGame>> it = CRASH.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, CrashGame> e = it.next();
            CrashGame g = e.getValue();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(e.getKey());
            if (p == null) {
                it.remove();
                continue;
            }
            long elapsed = server.getTicks() - g.startTick;
            if (crashMult(elapsed) >= g.crash) {
                it.remove();
                crashSend(p, 2, g.crash, 0, g.bet, g.crash, elapsed);
                Msg.sound(p, SoundEvents.ENTITY_GENERIC_EXPLODE, 1.0F);
                PhoneServer.sync(p, -1);
            }
        }
    }

    /** A player who leaves mid-game does not lose the bet: cash out what is on the table. */
    public static void onDisconnect(ServerPlayerEntity p) {
        MinecraftServer server = p.getServer();
        MinesGame m = MINES.remove(p.getUuid());
        if (m != null) {
            Coins.add(p, m.safe > 0 ? minesPayout(m.bet, m.safe) : m.bet);
        }
        CrashGame c = CRASH.remove(p.getUuid());
        if (c != null && server != null) {
            double mult = crashMult(server.getTicks() - c.startTick);
            if (mult < c.crash) {
                Coins.add(p, toInt((long) Math.floor(c.bet * (Math.floor(mult * 100.0) / 100.0))));
            }
        }
    }
}
