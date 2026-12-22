package com.shopaholic.client;

import com.shopaholic.Casino;
import com.shopaholic.Catalog;
import com.shopaholic.CasePools;
import com.shopaholic.Gadget;
import com.shopaholic.ModBlocks;
import com.shopaholic.ModItems;
import com.shopaholic.PhoneServer;
import com.shopaholic.Prices;
import com.shopaholic.Shop;
import com.shopaholic.net.ActionPayload;
import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The phone. Everything is drawn in a 160x280 coordinate space that is scaled to fit the window.
 * Pages: 0 catalog, 1 tech, 2 casino menu, 3 sell, 4 slots, 5 coin flip,
 * 6 plinko, 7 mines, 8 crash, 9 upgrader, 10 goal (marketplace).
 */
public class PhoneScreen extends Screen {
    private static final int W = 160;
    private static final int H = 280;
    private static final int VIEW_TOP = 100;
    private static final int VIEW_BOTTOM = 248;

    private static final int ORANGE = -1013220;
    private static final int DARK = -14736336;
    private static final int GRAY = -8748396;
    private static final int GREEN = -13651132;
    private static final int RED = -2084559;
    private static final int PILL_GRAY = -4669492;
    private static final int GOLD = -348155;

    private static final long[] SLOT_STOP = {900L, 1400L, 1900L};
    private static final long SLOT_MS = 2400L;
    private static final long FLIP_MS = 1800L;
    private static final long PLINKO_MS = 1700L;
    private static final long UPGRADE_MS = 2200L;

    private static final int PAGE_GOAL = 10;
    private static final int[] TAB_PAGES = {0, 1, 2, 3, PAGE_GOAL};
    private static final String[] TAB_NAMES = {"Каталог", "Техника", "Казино", "Продать", "Цель"};

    private int page;
    private int scroll;
    private float scale = 1.0F;
    private int ox;
    private int oy;
    private final List<Hit> hits = new ArrayList<>();

    private String armed = "";
    private long armedAt;
    private String toast = "";
    private long toastUntil;

    // slots
    private int slotBet = 0;
    private boolean slotWaiting;
    private long slotWaitStart;
    private long slotStart;
    private final int[] slotRes = new int[3];
    private int slotPayout;
    private int slotBetAmt;
    private boolean slotJackpot;

    // coin flip
    private int flipBet = 0;
    private boolean flipWaiting;
    private long flipWaitStart;
    private long flipStart;
    private int flipLanded;
    private boolean flipWin;
    private int flipPayout;
    private int flipBetAmt;

    // plinko
    private int plBet = 0;
    private boolean plWaiting;
    private long plWaitStart;
    private long plStart;
    private int plBucket;
    private int plPath;
    private int plPayout;
    private int plBetAmt;

    // mines: state 0 idle, 1 running, 2 boom, 3 cashed
    private int mnBet = 0;
    private int mnState;
    private int mnOpen;
    private int mnMines;
    private int mnSafe;
    private int mnPayoutNow;
    private int mnNext;
    private int mnBetAmt;
    private int mnLastPayout;

    // crash: state 0 idle, 1 running, 2 cashed, 3 bust
    private int crBet = 0;
    private int crState;
    private long crStartMs;
    private long crEndMs;
    private int crEndMultX100;
    private int crPayout;
    private int crBetAmt;
    private int crCrashX100;
    private boolean crWaiting;
    private long crWaitStart;

    // upgrader
    private int upBet = 0;
    private int upMult = 1;
    private boolean upWaiting;
    private long upWaitStart;
    private long upStart;
    private boolean upWin;
    private int upRoll;
    private int upChance;
    private int upPayout;
    private int upBetAmt;

    private ItemStack[] symbols;

    public PhoneScreen(int page) {
        super(Text.literal("ШопоМаркет"));
        this.page = page;
        enter(page);
    }

    public void setPage(int page) {
        this.page = page;
        this.scroll = 0;
        this.toast = "";
        enter(page);
    }

    private void goPage(int target) {
        this.page = target;
        this.scroll = 0;
        this.toast = "";
        enter(target);
    }

    /** Called whenever a page becomes visible: games with server-side state ask for a resume. */
    private void enter(int p) {
        if (p == 7 && this.mnState == 0) {
            send(Net.A_MINES_RESUME, 0, 0, 0);
        } else if (p == 8 && this.crState == 0) {
            send(Net.A_CRASH_RESUME, 0, 0, 0);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private ItemStack[] symbols() {
        if (this.symbols == null) {
            this.symbols = new ItemStack[]{
                new ItemStack(Items.SWEET_BERRIES),
                new ItemStack(Items.GLOW_BERRIES),
                new ItemStack(Items.BELL),
                new ItemStack(Items.DIAMOND),
                new ItemStack(Items.NETHER_STAR)
            };
        }
        return this.symbols;
    }

    // ------------------------------------------------------------- results

    public void onResult(ResultPayload p) {
        List<Integer> d = p.data();
        long now = System.currentTimeMillis();
        switch (p.kind()) {
            case Net.R_SLOT -> {
                if (d.size() >= 6) {
                    this.slotRes[0] = d.get(0);
                    this.slotRes[1] = d.get(1);
                    this.slotRes[2] = d.get(2);
                    this.slotPayout = d.get(3);
                    this.slotBetAmt = d.get(4);
                    this.slotJackpot = d.get(5) == 1;
                    this.slotWaiting = false;
                    this.slotStart = now;
                    PhoneClient.hold(SLOT_MS);
                }
            }
            case Net.R_FLIP -> {
                if (d.size() >= 4) {
                    this.flipLanded = d.get(0);
                    this.flipWin = d.get(1) == 1;
                    this.flipBetAmt = d.get(2);
                    this.flipPayout = d.get(3);
                    this.flipWaiting = false;
                    this.flipStart = now;
                    PhoneClient.hold(FLIP_MS);
                }
            }
            case Net.R_PLINKO -> {
                if (d.size() >= 4) {
                    this.plBucket = d.get(0);
                    this.plPath = d.get(1);
                    this.plPayout = d.get(2);
                    this.plBetAmt = d.get(3);
                    this.plWaiting = false;
                    this.plStart = now;
                    PhoneClient.hold(PLINKO_MS);
                }
            }
            case Net.R_MINES -> onMines(d);
            case Net.R_CRASH -> onCrash(d, now);
            case Net.R_UPGRADE -> {
                if (d.size() >= 6) {
                    this.upWin = d.get(0) == 1;
                    this.upRoll = d.get(1);
                    this.upChance = d.get(2);
                    this.upPayout = d.get(3);
                    this.upBetAmt = d.get(4);
                    this.upWaiting = false;
                    this.upStart = now;
                    PhoneClient.hold(UPGRADE_MS);
                }
            }
            case Net.R_REJECT -> {
                this.slotWaiting = false;
                this.flipWaiting = false;
                this.plWaiting = false;
                this.crWaiting = false;
                this.upWaiting = false;
                toast("Не хватает денег!");
            }
            default -> {
            }
        }
    }

    private void onMines(List<Integer> d) {
        if (d.size() < 8) {
            return;
        }
        int state = d.get(0);
        this.mnSafe = d.get(2);
        this.mnPayoutNow = d.get(3);
        this.mnBetAmt = d.get(4);
        this.mnOpen = d.get(6);
        this.mnNext = d.get(7);
        if (state == 0) {
            this.mnOpen = 0;
            this.mnMines = 0;
            this.mnState = 1;
        } else if (state == 1) {
            this.mnState = 1;
        } else {
            this.mnMines = d.get(5);
            this.mnState = state;
            this.mnLastPayout = state == 3 ? this.mnPayoutNow : 0;
        }
    }

    private void onCrash(List<Integer> d, long now) {
        if (d.size() < 6) {
            return;
        }
        int state = d.get(0);
        this.crBetAmt = d.get(3);
        this.crWaiting = false;
        if (state == 0) {
            this.crState = 1;
            this.crStartMs = now - d.get(5) * 50L;
        } else {
            this.crEndMultX100 = d.get(1);
            this.crPayout = d.get(2);
            this.crCrashX100 = d.get(4);
            this.crEndMs = now;
            this.crState = state == 1 ? 2 : 3;
            PhoneClient.hold(0);
        }
    }

    private void toast(String s) {
        this.toast = s;
        this.toastUntil = System.currentTimeMillis() + 2200L;
    }

    private void send(int action, int a, int b, int c) {
        ClientPlayNetworking.send(new ActionPayload(action, a, b, c));
    }

    private boolean isArmed(String key) {
        return this.armed.equals(key) && System.currentTimeMillis() - this.armedAt < 2500L;
    }

    /** Two-step purchase: first tap arms the button ("Купить?"), second tap confirms. */
    private void arm(String key, boolean affordable, Runnable action) {
        if (!affordable) {
            toast("Не хватает денег!");
            return;
        }
        if (isArmed(key)) {
            this.armed = "";
            action.run();
        } else {
            this.armed = key;
            this.armedAt = System.currentTimeMillis();
        }
    }

    // -------------------------------------------------------------- frame

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, -1728053248);
        this.scale = Math.min(1.6F, (this.height - 8) / (float) H);
        this.ox = Math.round((this.width - W * this.scale) / 2.0F);
        this.oy = Math.round((this.height - H * this.scale) / 2.0F);
        this.hits.clear();
        double lx = (mouseX - this.ox) / this.scale;
        double ly = (mouseY - this.oy) / this.scale;
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((float) this.ox, (float) this.oy, 0.0F);
        pose.scale(this.scale, this.scale, 1.0F);
        drawPhone(g, lx, ly);
        pose.pop();
    }

    private void hit(int x, int y, int w, int h, Runnable left, Runnable right) {
        this.hits.add(new Hit(x, y, w, h, left, right));
    }

    private void drawPhone(DrawContext g, double mx, double my) {
        Ui.rrect(g, 0, 0, W, H, 16, -15197402);
        Ui.rrect(g, 4, 4, 152, 272, 12, -1117706);
        Ui.rrect(g, 4, 4, 152, 74, 12, ORANGE);
        g.fill(4, 40, 156, 78, ORANGE);
        Ui.rrect(g, 52, 8, 56, 11, 5, -16052973);
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Ui.text(g, this.textRenderer, time, 14, 10, -1);
        Ui.rrect(g, 130, 10, 18, 8, 2, -1);
        g.fill(132, 12, 144, 16, GREEN);
        Ui.scaled(g, this.textRenderer, Text.literal("ШопоМаркет").formatted(Formatting.BOLD), 12, 24, 1.5F, -1);
        Ui.text(g, this.textRenderer, "Баланс:", 12, 44, -5712);
        Ui.scaled(g, this.textRenderer, Text.literal(Ui.fmt(PhoneClient.shownBalance()) + " ₽").formatted(Formatting.BOLD), 12, 55, 1.3F, -1);
        Ui.right(g, this.textRenderer, "заказов: " + PhoneClient.orders, 148, 62, -5712);

        switch (this.page) {
            case 1 -> drawTech(g, mx, my);
            case 2 -> drawCasino(g, mx, my);
            case 3 -> drawSell(g, mx, my);
            case 4 -> drawSlot(g, mx, my);
            case 5 -> drawFlip(g, mx, my);
            case 6 -> drawPlinko(g, mx, my);
            case 7 -> drawMines(g, mx, my);
            case 8 -> drawCrash(g, mx, my);
            case 9 -> drawUpgrader(g, mx, my);
            case PAGE_GOAL -> drawGoal(g, mx, my);
            default -> drawCatalog(g, mx, my);
        }

        if (!this.toast.isEmpty() && System.currentTimeMillis() < this.toastUntil) {
            Ui.rrect(g, 20, 226, 120, 16, 8, RED);
            Ui.centered(g, this.textRenderer, this.toast, 80, 230, -1);
        }
        drawTabs(g, mx, my);
    }

    private void subtitle(DrawContext g, String l1, String l2) {
        Ui.text(g, this.textRenderer, l1, 12, 82, GRAY);
        if (!l2.isEmpty()) {
            Ui.text(g, this.textRenderer, l2, 12, 91, GRAY);
        }
    }

    private void drawTabs(DrawContext g, double mx, double my) {
        g.fill(4, 250, 156, 251, -2762013);
        int active = 2;
        if (this.page == 0) {
            active = 0;
        } else if (this.page == 1) {
            active = 1;
        } else if (this.page == 3) {
            active = 3;
        } else if (this.page == PAGE_GOAL) {
            active = 4;
        }
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int x = 4 + i * 30;
            boolean act = i == active;
            Ui.centeredScaled(g, this.textRenderer, TAB_NAMES[i], x + 15, 258, 0.8F, act ? ORANGE : -7695450);
            if (act) {
                g.fill(x + 6, 270, x + 24, 272, ORANGE);
            }
            int target = TAB_PAGES[i];
            hit(x, 252, 30, 22, () -> goPage(target), null);
        }
    }

    private void row(DrawContext g, double mx, double my, int y, int h, int accent, ItemStack icon,
                     String title, String sub, String badge, String pill, int pillBg, Runnable click, Runnable rclick) {
        if (y + h < VIEW_TOP || y > VIEW_BOTTOM) {
            return;
        }
        int top = Math.max(y, VIEW_TOP);
        int bottom = Math.min(y + h, VIEW_BOTTOM);
        boolean hover = mx >= 8 && mx < 152 && my >= top && my < bottom;
        g.enableScissor(0, VIEW_TOP, W, VIEW_BOTTOM);
        Ui.rrect(g, 8, y, 144, h, 5, hover ? -460035 : -1);
        g.fill(8, y + 3, 11, y + h - 3, accent);
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(16.0F, y + (h - 16) / 2.0F, 0.0F);
        g.drawItem(icon, 0, 0);
        pose.pop();
        Ui.scaled(g, this.textRenderer, Text.literal(this.textRenderer.trimToWidth(title, 110)).formatted(Formatting.BOLD), 36, y + 4, 1.0F, DARK);
        Ui.scaledText(g, this.textRenderer, sub, 36, y + 16, 0.85F, GRAY);
        int pillLeft = Ui.pill(g, this.textRenderer, 148, y + h - 14, pill, pillBg, -1);
        if (badge != null) {
            Ui.pill(g, this.textRenderer, pillLeft - 3, y + h - 14, badge, RED, -1);
        }
        g.disableScissor();
        if (bottom > top) {
            hit(8, top, 144, bottom - top, click, rclick);
        }
    }

    private void clampScroll(int contentHeight) {
        int max = Math.max(0, contentHeight - (VIEW_BOTTOM - VIEW_TOP));
        this.scroll = Math.max(0, Math.min(max, this.scroll));
    }

    private void betSelector(DrawContext g, int y, String label, Runnable prev, Runnable next) {
        Ui.rrect(g, 14, y, 18, 14, 7, -1);
        Ui.centered(g, this.textRenderer, "<", 23, y + 3, DARK);
        Ui.rrect(g, 128, y, 18, 14, 7, -1);
        Ui.centered(g, this.textRenderer, ">", 137, y + 3, DARK);
        Ui.centered(g, this.textRenderer, label, 80, y + 3, DARK);
        hit(14, y, 18, 14, prev, null);
        hit(128, y, 18, 14, next, null);
    }

    private void button(DrawContext g, int x, int y, int w, int h, String label, int color, Runnable click) {
        Ui.rrect(g, x, y, w, h, h / 2, color);
        Ui.centered(g, this.textRenderer, label, x + w / 2, y + (h - 8) / 2 + 1, -1);
        hit(x, y, w, h, click, null);
    }

    private static int cycle(int v, int len, int dir) {
        return (v + len + dir) % len;
    }

    private boolean tooPoor(int bet) {
        if (PhoneClient.balance < bet) {
            toast("Не хватает денег!");
            return true;
        }
        return false;
    }

    // -------------------------------------------------------------- pages

    private void drawCatalog(DrawContext g, double mx, double my) {
        subtitle(g, "Случайный товар без повторов.", "Доставка с неба. Бесплатно.");
        int bal = PhoneClient.balance;
        for (int t = 0; t < 5; t++) {
            int tier = t;
            int y = 100 + t * 30;
            int got = Integer.bitCount(PhoneClient.collected[t]);
            boolean ok = bal >= CasePools.PRICES[t];
            String key = "case" + t;
            boolean armedNow = isArmed(key);
            String pill = armedNow ? "Купить?" : Ui.price(CasePools.PRICES[t]);
            int bg = armedNow ? ORANGE : (ok ? -15357249 : PILL_GRAY);
            ItemStack icon = new ItemStack(ModBlocks.caseBlock(t).asItem());
            row(g, mx, my, y, 28, CasePools.COLORS[t], icon, (t + 1) + ". " + CasePools.NAMES[t],
                "собрано " + got + "/" + CasePools.size(t), null, pill, bg,
                () -> arm(key, ok, () -> send(Net.A_BUY_CASE, tier, 0, 0)), null);
        }
    }

    private void drawTech(DrawContext g, double mx, double my) {
        subtitle(g, "Каждая вещь с мемной функцией.", "Акции обновляются каждый день!");
        List<Catalog.Entry> all = Catalog.all();
        int rowH = 36;
        clampScroll(all.size() * rowH);
        int bal = PhoneClient.balance;
        MinecraftClient mc = MinecraftClient.getInstance();
        long day = mc.world != null ? mc.world.getTimeOfDay() / 24000L : 0L;
        for (int i = 0; i < all.size(); i++) {
            int idx = i;
            Catalog.Entry gd = all.get(i);
            int y = 100 + i * rowH - this.scroll;
            int disc = Shop.discount(day, i);
            int price = Shop.price(gd.price(), disc);
            boolean ok = bal >= price;
            String key = "gad" + i;
            boolean armedNow = isArmed(key);
            String pill = armedNow ? "Купить?" : Ui.price(price);
            int bg = armedNow ? ORANGE : (ok ? GREEN : PILL_GRAY);
            String desc = this.textRenderer.trimToWidth(gd.description(), 150);
            row(g, mx, my, y, 34, -12533673, new ItemStack(gd.item()), gd.ruName(), desc,
                disc > 0 ? "-" + disc + "%" : null, pill, bg,
                () -> arm(key, ok, () -> send(Net.A_BUY_GADGET, idx, 0, 0)), null);
        }
    }

    private void drawCasino(DrawContext g, double mx, double my) {
        subtitle(g, "Играй осторожно!", "Мы не отвечаем за ваши потери.");
        Object[][] games = {
            {4, -6539595, new ItemStack(ModBlocks.SLOT_MACHINE.asItem()), "Игровой автомат", "777 = джекпот. Ключи от 1000 ₽"},
            {5, GOLD, new ItemStack(Items.GOLD_INGOT), "Орёл или решка", "Удвой ставку или потеряй всё"},
            {6, -12533673, new ItemStack(Items.SLIME_BALL), "Плинко", "Шарик падает. Края платят до x9"},
            {7, -2084559, new ItemStack(Items.TNT), "Сапёр", "Открывай клетки, не взорвись"},
            {8, -14513178, new ItemStack(Items.FIREWORK_ROCKET), "Ракета-краш", "Забери деньги до взрыва"},
            {9, -4005599, new ItemStack(Items.EXPERIENCE_BOTTLE), "Апгрейдер", "Выбери множитель и рискни"},
        };
        int rowH = 36;
        clampScroll(games.length * rowH);
        for (int i = 0; i < games.length; i++) {
            int target = (Integer) games[i][0];
            int y = 100 + i * rowH - this.scroll;
            row(g, mx, my, y, 34, (Integer) games[i][1], (ItemStack) games[i][2], (String) games[i][3],
                (String) games[i][4], null, "Играть", ORANGE, () -> goPage(target), null);
        }
    }

    private boolean slotBusy() {
        long now = System.currentTimeMillis();
        if (this.slotWaiting && now - this.slotWaitStart > 3500L) {
            this.slotWaiting = false;
        }
        return this.slotWaiting || (this.slotStart > 0L && now - this.slotStart < SLOT_MS);
    }

    private void drawSlot(DrawContext g, double mx, double my) {
        subtitle(g, "Игровой автомат", "Три одинаковых символа - выигрыш!");
        long now = System.currentTimeMillis();
        ItemStack[] sym = symbols();
        boolean waiting = this.slotWaiting;
        long el = now - this.slotStart;
        boolean animating = this.slotStart > 0L && el < SLOT_MS;
        for (int i = 0; i < 3; i++) {
            int x = 16 + i * 44;
            Ui.rrect(g, x, 104, 40, 44, 6, -1);
            Ui.rrect(g, x + 2, 106, 36, 40, 5, -788999);
            ItemStack show;
            if (!waiting && (!animating || el >= SLOT_STOP[i])) {
                show = this.slotStart > 0L ? sym[this.slotRes[i]] : ItemStack.EMPTY;
            } else {
                show = sym[(int) ((now / 80L + i * 3) % 5L)];
            }
            if (!show.isEmpty()) {
                MatrixStack pose = g.getMatrices();
                pose.push();
                pose.translate((float) (x + 4), 112.0F, 0.0F);
                pose.scale(2.0F, 2.0F, 1.0F);
                g.drawItem(show, 0, 0);
                pose.pop();
            } else {
                Ui.centered(g, this.textRenderer, "?", x + 20, 122, GRAY);
            }
        }
        if (this.slotStart > 0L && !animating && !waiting) {
            if (this.slotJackpot) {
                int c = now / 200L % 2L == 0L ? GOLD : RED;
                Ui.centered(g, this.textRenderer, "ДЖЕКПОТ! +" + Ui.fmt(this.slotPayout) + " ₽", 80, 156, c);
            } else if (this.slotPayout > this.slotBetAmt) {
                Ui.centered(g, this.textRenderer, "ВЫИГРЫШ +" + Ui.fmt(this.slotPayout) + " ₽", 80, 156, GREEN);
            } else if (this.slotPayout == this.slotBetAmt && this.slotPayout > 0) {
                Ui.centered(g, this.textRenderer, "Ставка возвращена", 80, 156, -5207808);
            } else {
                Ui.centered(g, this.textRenderer, "Мимо. Попробуй ещё!", 80, 156, GRAY);
            }
        }
        int[] bets = PhoneServer.SLOT_BETS;
        betSelector(g, 170, "Ставка: " + Ui.fmt(bets[this.slotBet]) + " ₽",
            () -> this.slotBet = cycle(this.slotBet, bets.length, -1),
            () -> this.slotBet = cycle(this.slotBet, bets.length, 1));
        boolean busy = slotBusy();
        button(g, 20, 192, 120, 24, "КРУТИТЬ", busy ? PILL_GRAY : ORANGE, () -> {
            if (slotBusy() || tooPoor(bets[this.slotBet])) {
                return;
            }
            this.slotWaiting = true;
            this.slotWaitStart = System.currentTimeMillis();
            send(Net.A_SPIN, this.slotBet, 0, 0);
        });
        Ui.centeredScaled(g, this.textRenderer, "Вишня x4  Ягода x6  Колокол x12", 80, 232, 0.75F, GRAY);
        Ui.centeredScaled(g, this.textRenderer, "Алмаз x30  777 x100  Пара 90%", 80, 241, 0.75F, GRAY);
    }

    private boolean flipBusy() {
        long now = System.currentTimeMillis();
        if (this.flipWaiting && now - this.flipWaitStart > 3500L) {
            this.flipWaiting = false;
        }
        return this.flipWaiting || (this.flipStart > 0L && now - this.flipStart < FLIP_MS);
    }

    private void drawFlip(DrawContext g, double mx, double my) {
        subtitle(g, "Орёл или решка", "Шанс угадать: 47%. Выигрыш x2.");
        long now = System.currentTimeMillis();
        long el = now - this.flipStart;
        boolean animating = this.flipStart > 0L && el < FLIP_MS;
        double angle;
        if (this.flipWaiting) {
            angle = now % 600L / 600.0 * Math.PI * 2.0;
        } else if (animating) {
            double p = el / (double) FLIP_MS;
            double e = 1.0 - (1.0 - p) * (1.0 - p);
            angle = e * (this.flipLanded == 0 ? 8 : 9) * Math.PI;
        } else {
            angle = this.flipStart > 0L && this.flipLanded == 1 ? Math.PI : 0.0;
        }
        double c = Math.cos(angle);
        boolean heads = c >= 0.0;
        int w = Math.max(4, (int) (46.0 * Math.abs(c)));
        int cx = 80;
        Ui.rrect(g, cx - w / 2, 106, w, 46, Math.min(23, w / 2), heads ? GOLD : PILL_GRAY);
        if (w > 22) {
            Ui.centered(g, this.textRenderer, heads ? "ОРЁЛ" : "РЕШКА", cx, 125, DARK);
        }
        if (this.flipStart > 0L && !animating && !this.flipWaiting) {
            if (this.flipWin) {
                Ui.centered(g, this.textRenderer, "Угадал! +" + Ui.fmt(this.flipPayout - this.flipBetAmt) + " ₽", 80, 156, GREEN);
            } else {
                Ui.centered(g, this.textRenderer, "Не угадал: -" + Ui.fmt(this.flipBetAmt) + " ₽", 80, 156, RED);
            }
        }
        int[] bets = PhoneServer.FLIP_BETS;
        betSelector(g, 170, "Ставка: " + Ui.fmt(bets[this.flipBet]) + " ₽",
            () -> this.flipBet = cycle(this.flipBet, bets.length, -1),
            () -> this.flipBet = cycle(this.flipBet, bets.length, 1));
        boolean busy = flipBusy();
        for (int s = 0; s < 2; s++) {
            int side = s;
            int x = 14 + s * 68;
            button(g, x, 194, 64, 24, s == 0 ? "ОРЁЛ" : "РЕШКА", busy ? PILL_GRAY : (s == 0 ? GOLD : -9667950), () -> {
                if (flipBusy() || tooPoor(bets[this.flipBet])) {
                    return;
                }
                this.flipWaiting = true;
                this.flipWaitStart = System.currentTimeMillis();
                send(Net.A_FLIP, this.flipBet, side, 0);
            });
        }
    }

    // ----------------------------------------------------------- plinko

    private boolean plinkoBusy() {
        long now = System.currentTimeMillis();
        if (this.plWaiting && now - this.plWaitStart > 3500L) {
            this.plWaiting = false;
        }
        return this.plWaiting || (this.plStart > 0L && now - this.plStart < PLINKO_MS);
    }

    private static String multLabel(int x100) {
        if (x100 % 100 == 0) {
            return Integer.toString(x100 / 100);
        }
        String s = String.format(java.util.Locale.ROOT, "%.2f", x100 / 100.0);
        s = s.replaceAll("0+$", "");
        return s.startsWith("0") ? s.substring(1) : s;
    }

    private void drawPlinko(DrawContext g, double mx, double my) {
        subtitle(g, "Плинко", "Края платят больше, центр меньше.");
        long now = System.currentTimeMillis();
        long el = now - this.plStart;
        boolean animating = this.plStart > 0L && el < PLINKO_MS;
        boolean finished = this.plStart > 0L && !animating && !this.plWaiting;

        int rows = Casino.PLINKO_ROWS;
        for (int r = 0; r < rows; r++) {
            for (int k = 0; k <= r; k++) {
                int px = (int) Math.round(80 + 14 * (k - r / 2.0));
                int py = 108 + 9 * r;
                g.fill(px - 1, py - 1, px + 1, py + 1, -5000269);
            }
        }
        for (int i = 0; i < Casino.PLINKO_MULT.length; i++) {
            int bx = 24 + 14 * i;
            int m = Casino.PLINKO_MULT[i];
            int color = m >= 800 ? GOLD : (m >= 250 ? ORANGE : (m >= 100 ? GREEN : PILL_GRAY));
            if (finished && i == this.plBucket) {
                color = RED;
            }
            Ui.rrect(g, bx - 6, 184, 12, 12, 3, color);
            Ui.centeredScaled(g, this.textRenderer, multLabel(m), bx, 188, 0.5F, -1);
        }

        double ballX = 80;
        double ballY = 100;
        boolean showBall = true;
        if (this.plWaiting) {
            ballX = 80 + Math.sin(now / 120.0) * 3;
            ballY = 101;
        } else if (animating) {
            double t = el / (double) PLINKO_MS * rows;
            int r = Math.min(rows - 1, (int) t);
            double frac = t - r;
            int b0 = Integer.bitCount(this.plPath & ((1 << r) - 1));
            int b1 = Integer.bitCount(this.plPath & ((1 << (r + 1)) - 1));
            double x0 = 80 + 7.0 * (2 * b0 - r);
            double x1 = 80 + 7.0 * (2 * b1 - (r + 1));
            double y0 = 105 + 9.0 * r;
            double y1 = 105 + 9.0 * (r + 1);
            ballX = x0 + (x1 - x0) * frac;
            ballY = y0 + (y1 - y0) * frac - Math.sin(frac * Math.PI) * 4.0;
        } else if (finished) {
            ballX = 24 + 14 * this.plBucket;
            ballY = 190;
        } else {
            showBall = this.plStart > 0L;
        }
        if (showBall) {
            Ui.rrect(g, (int) Math.round(ballX) - 3, (int) Math.round(ballY) - 3, 6, 6, 3, -2084559);
        }

        if (finished) {
            if (this.plPayout > this.plBetAmt) {
                Ui.centered(g, this.textRenderer, "+" + Ui.fmt(this.plPayout - this.plBetAmt) + " ₽", 80, 199, GREEN);
            } else {
                Ui.centered(g, this.textRenderer, "Вернулось " + Ui.fmt(this.plPayout) + " ₽", 80, 199, GRAY);
            }
        }

        int[] bets = Casino.BETS;
        betSelector(g, 211, "Ставка: " + Ui.fmt(bets[this.plBet]) + " ₽",
            () -> this.plBet = cycle(this.plBet, bets.length, -1),
            () -> this.plBet = cycle(this.plBet, bets.length, 1));
        button(g, 20, 229, 120, 17, "БРОСИТЬ ШАРИК", plinkoBusy() ? PILL_GRAY : ORANGE, () -> {
            if (plinkoBusy() || tooPoor(bets[this.plBet])) {
                return;
            }
            this.plWaiting = true;
            this.plWaitStart = System.currentTimeMillis();
            send(Net.A_PLINKO, this.plBet, 0, 0);
        });
    }

    // ------------------------------------------------------------ mines

    private void drawMines(DrawContext g, double mx, double my) {
        boolean running = this.mnState == 1;
        String l2;
        if (running) {
            l2 = "Открыто: " + this.mnSafe + "/" + (Casino.MINES_TILES - Casino.MINES_COUNT) + ". Мин: " + Casino.MINES_COUNT;
        } else if (this.mnState == 2) {
            l2 = "БАБАХ! Ставка сгорела.";
        } else if (this.mnState == 3) {
            l2 = "Забрано +" + Ui.fmt(this.mnLastPayout) + " ₽";
        } else {
            l2 = "Мин на поле: " + Casino.MINES_COUNT + " из " + Casino.MINES_TILES;
        }
        subtitle(g, "Сапёр", l2);

        for (int i = 0; i < Casino.MINES_TILES; i++) {
            int c = i % 5;
            int r = i / 5;
            int x = 24 + c * 23;
            int y = 102 + r * 23;
            boolean open = (this.mnOpen & (1 << i)) != 0;
            boolean mine = (this.mnMines & (1 << i)) != 0;
            int color = PILL_GRAY;
            String label = "";
            int labelColor = -1;
            if (this.mnState >= 2 && mine) {
                color = open ? RED : -3407872;
                label = "X";
            } else if (open) {
                color = GREEN;
                label = "$";
            }
            Ui.rrect(g, x, y, 20, 20, 4, color);
            if (!label.isEmpty()) {
                Ui.centered(g, this.textRenderer, label, x + 10, y + 6, labelColor);
            }
            if (running && !open) {
                int tile = i;
                hit(x, y, 20, 20, () -> send(Net.A_MINES_PICK, tile, 0, 0), null);
            }
        }

        if (running) {
            String info = this.mnSafe > 0
                ? "Следующая клетка: " + Ui.fmt(this.mnNext) + " ₽"
                : "Первая клетка даст " + Ui.fmt(this.mnNext) + " ₽";
            Ui.centeredScaled(g, this.textRenderer, info, 80, 218, 0.85F, GRAY);
            if (this.mnSafe > 0) {
                button(g, 20, 231, 120, 16, "ЗАБРАТЬ " + Ui.fmt(this.mnPayoutNow) + " ₽", GREEN,
                    () -> send(Net.A_MINES_CASH, 0, 0, 0));
            } else {
                button(g, 20, 231, 120, 16, "Открой клетку", PILL_GRAY, null);
            }
        } else {
            int[] bets = Casino.BETS;
            betSelector(g, 216, "Ставка: " + Ui.fmt(bets[this.mnBet]) + " ₽",
                () -> this.mnBet = cycle(this.mnBet, bets.length, -1),
                () -> this.mnBet = cycle(this.mnBet, bets.length, 1));
            button(g, 20, 231, 120, 16, "НАЧАТЬ ИГРУ", ORANGE, () -> {
                if (tooPoor(bets[this.mnBet])) {
                    return;
                }
                this.mnOpen = 0;
                this.mnMines = 0;
                send(Net.A_MINES_START, this.mnBet, 0, 0);
            });
        }
    }

    // ------------------------------------------------------------ crash

    private double crashMultNow() {
        double ticks = (System.currentTimeMillis() - this.crStartMs) / 50.0;
        return Math.exp(Casino.CRASH_RATE * Math.max(0.0, ticks));
    }

    private void drawCrash(DrawContext g, double mx, double my) {
        if (this.crWaiting && System.currentTimeMillis() - this.crWaitStart > 3500L) {
            this.crWaiting = false;
        }
        boolean running = this.crState == 1;
        String l2 = running ? "Забери деньги до взрыва!" : "Множитель растёт, пока не рванёт.";
        subtitle(g, "Ракета-краш", l2);

        Ui.rrect(g, 12, 102, 136, 70, 6, -15592419);
        double curMult;
        long endMs;
        if (running) {
            curMult = crashMultNow();
            endMs = System.currentTimeMillis();
        } else if (this.crState >= 2) {
            curMult = this.crState == 2 ? this.crEndMultX100 / 100.0 : this.crCrashX100 / 100.0;
            endMs = this.crEndMs;
        } else {
            curMult = 1.0;
            endMs = 0L;
        }
        if (running || this.crState >= 2) {
            double ticks = Math.max(1.0, (endMs - this.crStartMs) / 50.0);
            double tMax = Math.max(200.0, ticks);
            double yMax = Math.max(2.0, curMult * 1.15);
            for (int i = 0; i <= 60; i++) {
                double t = ticks * i / 60.0;
                double m = Math.exp(Casino.CRASH_RATE * t);
                int px = 14 + (int) Math.round(t / tMax * 130.0);
                int py = 168 - (int) Math.round((m - 1.0) / (yMax - 1.0) * 62.0);
                g.fill(px, py, px + 2, py + 2, this.crState == 3 ? RED : (this.crState == 2 ? GOLD : GREEN));
            }
        }
        String big = "x" + String.format(java.util.Locale.ROOT, "%.2f", curMult);
        int bigColor = this.crState == 3 ? RED : (this.crState == 2 ? GOLD : (running ? -1 : GRAY));
        Ui.centeredScaled(g, this.textRenderer, big, 80, 118, 2.2F, bigColor);
        if (this.crState == 3) {
            Ui.centered(g, this.textRenderer, "ВЗРЫВ!", 80, 150, RED);
        } else if (this.crState == 2) {
            Ui.centered(g, this.textRenderer, "Забрано +" + Ui.fmt(this.crPayout) + " ₽", 80, 150, GOLD);
        }

        if (running) {
            int now = (int) Math.floor(this.crBetAmt * Math.floor(curMult * 100.0) / 100.0);
            button(g, 20, 204, 120, 24, "ЗАБРАТЬ " + Ui.fmt(now) + " ₽", GREEN, () -> send(Net.A_CRASH_CASH, 0, 0, 0));
        } else {
            int[] bets = Casino.BETS;
            betSelector(g, 182, "Ставка: " + Ui.fmt(bets[this.crBet]) + " ₽",
                () -> this.crBet = cycle(this.crBet, bets.length, -1),
                () -> this.crBet = cycle(this.crBet, bets.length, 1));
            button(g, 20, 204, 120, 24, this.crWaiting ? "..." : "ВЗЛЁТ", this.crWaiting ? PILL_GRAY : ORANGE, () -> {
                if (this.crWaiting || tooPoor(bets[this.crBet])) {
                    return;
                }
                this.crWaiting = true;
                this.crWaitStart = System.currentTimeMillis();
                send(Net.A_CRASH_START, this.crBet, 0, 0);
            });
            Ui.centeredScaled(g, this.textRenderer, "Шанс x2: 48%  x5: 19%  x10: 9.6%", 80, 234, 0.75F, GRAY);
        }
    }

    // --------------------------------------------------------- upgrader

    private boolean upgradeBusy() {
        long now = System.currentTimeMillis();
        if (this.upWaiting && now - this.upWaitStart > 3500L) {
            this.upWaiting = false;
        }
        return this.upWaiting || (this.upStart > 0L && now - this.upStart < UPGRADE_MS);
    }

    private void drawUpgrader(DrawContext g, double mx, double my) {
        subtitle(g, "Апгрейдер", "Больше множитель - меньше шанс.");
        int mult = Casino.UPGRADE_MULT[this.upMult];
        int chance = 950_000 / mult;
        long now = System.currentTimeMillis();
        long el = now - this.upStart;
        boolean animating = this.upStart > 0L && el < UPGRADE_MS;
        boolean finished = this.upStart > 0L && !animating && !this.upWaiting;

        int bx = 14;
        int bw = 132;
        int shownChance = (finished || animating) ? this.upChance : chance;
        Ui.rrect(g, bx, 112, bw, 16, 8, RED);
        int greenW = Math.max(2, (int) Math.round(bw * shownChance / 10000.0));
        Ui.rrect(g, bx, 112, greenW, 16, 8, GREEN);

        double pointer;
        if (this.upWaiting) {
            pointer = (Math.sin(now / 140.0) * 0.5 + 0.5) * 10000.0;
        } else if (animating) {
            double p = el / (double) UPGRADE_MS;
            double e = 1.0 - Math.pow(1.0 - p, 3.0);
            pointer = this.upRoll * e + (1.0 - e) * 10000.0 * (0.5 + 0.5 * Math.sin(p * 18.0));
        } else if (finished) {
            pointer = this.upRoll;
        } else {
            pointer = -1;
        }
        if (pointer >= 0) {
            int px = bx + (int) Math.round(Math.max(0, Math.min(9999, pointer)) / 10000.0 * bw);
            g.fill(px - 1, 108, px + 1, 132, -1);
        }
        if (finished) {
            if (this.upWin) {
                Ui.centered(g, this.textRenderer, "УСПЕХ! +" + Ui.fmt(this.upPayout - this.upBetAmt) + " ₽", 80, 138, GREEN);
            } else {
                Ui.centered(g, this.textRenderer, "Не вышло: -" + Ui.fmt(this.upBetAmt) + " ₽", 80, 138, RED);
            }
        }

        betSelector(g, 152, "Множитель: x" + multLabel(mult),
            () -> this.upMult = cycle(this.upMult, Casino.UPGRADE_MULT.length, -1),
            () -> this.upMult = cycle(this.upMult, Casino.UPGRADE_MULT.length, 1));
        Ui.centered(g, this.textRenderer, "Шанс: " + String.format(java.util.Locale.ROOT, "%.1f", chance / 100.0) + "%", 80, 172, GRAY);
        int[] bets = Casino.BETS;
        betSelector(g, 186, "Ставка: " + Ui.fmt(bets[this.upBet]) + " ₽",
            () -> this.upBet = cycle(this.upBet, bets.length, -1),
            () -> this.upBet = cycle(this.upBet, bets.length, 1));
        button(g, 20, 208, 120, 22, "АПГРЕЙД", upgradeBusy() ? PILL_GRAY : ORANGE, () -> {
            if (upgradeBusy() || tooPoor(bets[this.upBet])) {
                return;
            }
            this.upWaiting = true;
            this.upWaitStart = System.currentTimeMillis();
            send(Net.A_UPGRADE, this.upBet, this.upMult, 0);
        });
    }

    // ------------------------------------------------------------- goal

    private void drawGoal(DrawContext g, double mx, double my) {
        subtitle(g, "Главная цель", "Накопи на МАРКЕТПЛЕЙС.");
        int price = PhoneServer.MARKET_PRICE;
        int bal = PhoneClient.balance;
        Ui.rrect(g, 8, 104, 144, 138, 8, -1);
        g.fill(8, 110, 12, 236, GOLD);
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(24.0F, 112.0F, 0.0F);
        pose.scale(2.0F, 2.0F, 1.0F);
        g.drawItem(new ItemStack(ModItems.KEY_MARKETPLACE), 0, 0);
        pose.pop();
        Ui.scaled(g, this.textRenderer, Text.literal("Ключи от маркетплейса").formatted(Formatting.BOLD), 64, 116, 0.85F, DARK);
        Ui.scaledText(g, this.textRenderer, "Цена: " + Ui.price(price), 64, 128, 0.85F, GRAY);

        double progress = Math.min(1.0, bal / (double) price);
        Ui.rrect(g, 16, 150, 128, 10, 5, -2762013);
        Ui.rrect(g, 16, 150, Math.max(4, (int) Math.round(128 * progress)), 10, 5, GOLD);
        Ui.centered(g, this.textRenderer, (int) Math.floor(progress * 100) + "%", 80, 163, GRAY);

        Ui.centeredScaled(g, this.textRenderer, "Внутри: касса, казино, кейсы,", 80, 178, 0.85F, GRAY);
        Ui.centeredScaled(g, this.textRenderer, "сокровищница и салют на весь сервер.", 80, 188, 0.85F, GRAY);

        boolean ok = bal >= price;
        boolean armedNow = isArmed("market");
        String label = armedNow ? "ТОЧНО КУПИТЬ?" : (ok ? "КУПИТЬ КЛЮЧИ" : "Не хватает " + Ui.price(price - bal));
        button(g, 16, 204, 128, 24, label, armedNow ? ORANGE : (ok ? GREEN : PILL_GRAY),
            () -> arm("market", ok, () -> send(Net.A_BUY_MARKET, 0, 0, 0)));
    }

    private void drawSell(DrawContext g, double mx, double my) {
        subtitle(g, "Продай что угодно за деньги.", "ЛКМ - весь стак, ПКМ - одну штуку.");
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            return;
        }
        PlayerInventory inv = mc.player.getInventory();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && Prices.total(s) > 0) {
                slots.add(i);
            }
        }
        if (slots.isEmpty()) {
            Ui.centered(g, this.textRenderer, "Нечего продавать.", 80, 150, GRAY);
            Ui.centeredScaled(g, this.textRenderer, "Добывай руду и приходи!", 80, 164, 0.85F, GRAY);
            return;
        }
        int rowH = 26;
        clampScroll(slots.size() * rowH);
        for (int k = 0; k < slots.size(); k++) {
            int slot = slots.get(k);
            ItemStack s = inv.getStack(slot);
            int y = 100 + k * rowH - this.scroll;
            int total = Prices.total(s);
            String name = s.getName().getString();
            row(g, mx, my, y, 24, GREEN, s, name, "x" + s.getCount(), null, "+" + Ui.price(total), GREEN,
                () -> send(Net.A_SELL, slot, 1, 0), () -> send(Net.A_SELL, slot, 0, 0));
        }
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double lx = (mouseX - this.ox) / this.scale;
        double ly = (mouseY - this.oy) / this.scale;
        for (int i = this.hits.size() - 1; i >= 0; i--) {
            Hit h = this.hits.get(i);
            if (lx >= h.x() && lx < h.x() + h.w() && ly >= h.y() && ly < h.y() + h.h()) {
                Runnable r = button == 1 && h.right() != null ? h.right() : h.left();
                if (r != null) {
                    MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    r.run();
                }
                return true;
            }
        }
        if (lx < 0 || ly < 0 || lx > W || ly > H) {
            this.close();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.page != 1 && this.page != 2 && this.page != 3) {
            return false;
        }
        this.scroll -= (int) (verticalAmount * 18.0);
        if (this.scroll < 0) {
            this.scroll = 0;
        }
        return true;
    }

    private record Hit(int x, int y, int w, int h, Runnable left, Runnable right) {
    }
}
