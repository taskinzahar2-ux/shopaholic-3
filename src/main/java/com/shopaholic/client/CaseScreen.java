package com.shopaholic.client;

import com.shopaholic.CasePools;
import com.shopaholic.net.ActionPayload;
import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** CS:GO-style case opening strip. */
public class CaseScreen extends Screen {
    private static final int CARD = 40;
    private static final int PRIZE_IDX = 36;
    private static final long SPIN_MS = 5200L;

    private final int tier;
    private final BlockPos pos;
    private final List<ItemStack> strip = new ArrayList<>();
    private ItemStack prize = ItemStack.EMPTY;
    private boolean waiting;
    private boolean started;
    private long start;
    private double jitter;
    private int btnX = -1000;
    private int btnY = -1000;

    public CaseScreen(int tier, BlockPos pos) {
        super(Text.literal(CasePools.NAMES[tier]));
        this.tier = tier;
        this.pos = pos;
        fillStrip(new Random());
    }

    private void fillStrip(Random rnd) {
        this.strip.clear();
        List<ItemStack> pool = CasePools.pool(this.tier);
        for (int i = 0; i < 48; i++) {
            this.strip.add(pool.get(rnd.nextInt(pool.size())).copy());
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    public void reset() {
        this.waiting = false;
    }

    public void onResult(ResultPayload p) {
        this.prize = p.stack().copy();
        Random rnd = new Random();
        fillStrip(rnd);
        this.strip.set(PRIZE_IDX, this.prize.copy());
        this.jitter = (rnd.nextDouble() - 0.5) * 26.0;
        this.start = System.currentTimeMillis();
        this.started = true;
        this.waiting = false;
    }

    private double progress() {
        return !this.started ? 0.0 : Math.min(1.0, (System.currentTimeMillis() - this.start) / (double) SPIN_MS);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, -1342177280);
        int cx = this.width / 2;
        int cy = this.height / 2;
        int px = cx - 150;
        int py = cy - 80;
        int accent = CasePools.COLORS[this.tier];

        Ui.rrect(g, px, py, 300, 160, 10, -15000021);
        Ui.rrect(g, px, py, 300, 22, 10, accent);
        g.fill(px, py + 12, px + 300, py + 22, accent);
        Ui.scaled(g, this.textRenderer, Text.literal("Кейс: " + CasePools.NAMES[this.tier]).formatted(Formatting.BOLD), px + 10, py + 7, 1.0F, -1);

        int vx = px + 10;
        int vy = py + 34;
        int vw = 280;
        int vh = 52;
        Ui.rrect(g, vx, vy, vw, vh, 6, -15592419);

        double p = progress();
        double e = 1.0 - Math.pow(1.0 - p, 4.0);
        double finalOffset = (PRIZE_IDX * CARD + CARD / 2.0) - vw / 2.0 + this.jitter;
        double offset = this.started ? finalOffset * e : 0.0;

        g.enableScissor(vx, vy, vx + vw, vy + vh);
        for (int i = 0; i < this.strip.size(); i++) {
            int x = (int) Math.round(vx + i * CARD - offset);
            if (x + CARD >= vx && x <= vx + vw) {
                boolean center = this.started && p >= 1.0 && i == PRIZE_IDX;
                Ui.rrect(g, x + 2, vy + 3, 36, vh - 6, 5, center ? accent : -14012864);
                g.drawItem(this.strip.get(i), x + 12, vy + (vh - 16) / 2);
            }
        }
        g.disableScissor();
        g.fill(cx - 1, vy - 5, cx + 1, vy + vh + 5, -11205);

        boolean done = this.started && p >= 1.0;
        if (done) {
            String name = this.prize.getName().getString();
            String line = "Выпало: " + (this.prize.getCount() > 1 ? this.prize.getCount() + "x " : "") + name;
            Ui.centered(g, this.textRenderer, line, cx, py + 98, -11205);
            Ui.centeredScaled(g, this.textRenderer, "Предмет уже у тебя в инвентаре", cx, py + 110, 0.85F, -6642763);
            drawButton(g, cx, py + 124, "ЗАБРАТЬ", -13651132);
        } else if (this.started) {
            Ui.centered(g, this.textRenderer, "Крутим...", cx, py + 100, -6642763);
            this.btnX = -1000;
        } else {
            Ui.centeredScaled(g, this.textRenderer, "Без повторов: пока не соберёшь все товары категории", cx, py + 98, 0.85F, -6642763);
            drawButton(g, cx, py + 124, this.waiting ? "..." : "ОТКРЫТЬ", this.waiting ? -9667950 : -1013220);
        }
    }

    private void drawButton(DrawContext g, int cx, int y, String label, int color) {
        this.btnX = cx - 50;
        this.btnY = y;
        Ui.rrect(g, this.btnX, this.btnY, 100, 24, 12, color);
        Ui.centered(g, this.textRenderer, label, cx, y + 8, -1);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean onButton = mouseX >= this.btnX && mouseX < this.btnX + 100 && mouseY >= this.btnY && mouseY < this.btnY + 24;
        if (!onButton) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        boolean done = this.started && progress() >= 1.0;
        if (done) {
            this.close();
        } else if (!this.started && !this.waiting) {
            this.waiting = true;
            ClientPlayNetworking.send(new ActionPayload(Net.A_OPEN_CRATE, this.pos.getX(), this.pos.getY(), this.pos.getZ()));
        }
        return true;
    }
}
