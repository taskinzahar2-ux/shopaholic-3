package com.shopaholic.client;

import com.shopaholic.net.Net;
import com.shopaholic.net.ResultPayload;
import com.shopaholic.net.StatePayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Client-side mirror of the player's balance plus routing of server messages to screens. */
public final class PhoneClient {
    public static int balance;
    public static int orders;
    public static int[] collected = new int[5];
    private static int shown;
    private static long holdUntil;

    private PhoneClient() {
    }

    /** Balance shown in the UI; can lag behind while a game animation is still running. */
    public static int shownBalance() {
        if (System.currentTimeMillis() >= holdUntil) {
            shown = balance;
        }
        return shown;
    }

    public static void hold(long ms) {
        shown = shownBalance();
        holdUntil = System.currentTimeMillis() + ms;
    }

    public static void onState(StatePayload p) {
        balance = p.balance();
        orders = p.orders();
        List<Integer> c = p.collected();
        for (int i = 0; i < 5; i++) {
            collected[i] = i < c.size() ? c.get(i) : 0;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (p.page() >= 0) {
            if (mc.currentScreen instanceof PhoneScreen ps) {
                ps.setPage(p.page());
            } else {
                mc.setScreen(new PhoneScreen(p.page()));
            }
        }
    }

    public static void onResult(ResultPayload p) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<Integer> d = p.data();
        switch (p.kind()) {
            case Net.R_CASE_SCREEN -> {
                if (d.size() >= 4) {
                    mc.setScreen(new CaseScreen(d.get(0), new BlockPos(d.get(1), d.get(2), d.get(3))));
                }
            }
            case Net.R_CASE_RESULT -> {
                if (mc.currentScreen instanceof CaseScreen cs) {
                    cs.onResult(p);
                }
            }
            case Net.R_REJECT -> {
                if (mc.currentScreen instanceof PhoneScreen ps) {
                    ps.onResult(p);
                }
                if (mc.currentScreen instanceof CaseScreen cs) {
                    cs.reset();
                }
            }
            default -> {
                if (mc.currentScreen instanceof PhoneScreen ps) {
                    ps.onResult(p);
                }
            }
        }
    }
}
