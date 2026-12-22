package com.shopaholic.net;

import com.shopaholic.PhoneServer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class Net {
    // client -> server actions
    public static final int A_BUY_CASE = 1;
    public static final int A_BUY_GADGET = 2;
    public static final int A_SELL = 3;
    public static final int A_SPIN = 4;
    public static final int A_FLIP = 5;
    public static final int A_OPEN_CRATE = 6;
    public static final int A_SYNC = 7;
    public static final int A_PLINKO = 8;
    public static final int A_MINES_START = 9;
    public static final int A_MINES_PICK = 10;
    public static final int A_MINES_CASH = 11;
    public static final int A_CRASH_START = 12;
    public static final int A_CRASH_CASH = 13;
    public static final int A_UPGRADE = 14;
    public static final int A_BUY_MARKET = 15;
    public static final int A_MINES_RESUME = 16;
    public static final int A_CRASH_RESUME = 17;

    // server -> client result kinds
    public static final int R_CASE_SCREEN = 0;
    public static final int R_SLOT = 1;
    public static final int R_FLIP = 2;
    public static final int R_CASE_RESULT = 3;
    public static final int R_REJECT = 4;
    public static final int R_PLINKO = 5;
    public static final int R_MINES = 6;
    public static final int R_CRASH = 7;
    public static final int R_UPGRADE = 8;

    private Net() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(ActionPayload.ID, ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(StatePayload.ID, StatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ResultPayload.ID, ResultPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID, (payload, context) -> PhoneServer.handle(context.player(), payload));
    }
}
