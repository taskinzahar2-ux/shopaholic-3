package com.shopaholic.client;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;

/** Small drawing helpers for the phone UI. */
public final class Ui {
    private Ui() {
    }

    public static void rrect(DrawContext g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void text(DrawContext g, TextRenderer f, String s, int x, int y, int color) {
        g.drawText(f, s, x, y, color, false);
    }

    public static void centered(DrawContext g, TextRenderer f, String s, int cx, int y, int color) {
        g.drawText(f, s, cx - f.getWidth(s) / 2, y, color, false);
    }

    public static void right(DrawContext g, TextRenderer f, String s, int rx, int y, int color) {
        g.drawText(f, s, rx - f.getWidth(s), y, color, false);
    }

    public static void scaled(DrawContext g, TextRenderer f, Text c, int x, int y, float s, int color) {
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((float) x, (float) y, 0.0F);
        pose.scale(s, s, 1.0F);
        g.drawText(f, c, 0, 0, color, false);
        pose.pop();
    }

    public static void scaledText(DrawContext g, TextRenderer f, String str, int x, int y, float s, int color) {
        scaled(g, f, Text.literal(str), x, y, s, color);
    }

    public static void centeredScaled(DrawContext g, TextRenderer f, String str, int cx, int y, float s, int color) {
        int w = (int) (f.getWidth(str) * s);
        scaled(g, f, Text.literal(str), cx - w / 2, y, s, color);
    }

    public static int pill(DrawContext g, TextRenderer f, int rightX, int y, String label, int bg, int fg) {
        int w = f.getWidth(label) + 10;
        int x = rightX - w;
        rrect(g, x, y, w, 12, 6, bg);
        g.drawText(f, label, x + 5, y + 2, fg, false);
        return x;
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

    public static String price(int v) {
        return v >= 1_000_000 && v % 1_000_000 == 0 ? v / 1_000_000 + " млн ₽" : fmt(v) + " ₽";
    }
}
