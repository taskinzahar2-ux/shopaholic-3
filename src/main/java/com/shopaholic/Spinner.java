package com.shopaholic;

import net.minecraft.item.ItemStack;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class Spinner {
    private static final Map<UUID, State> STATES = new HashMap<>();

    private Spinner() {
    }

    private static boolean isSpinner(ItemStack s) {
        return s.getItem() instanceof GadgetItem g && g.gadget() == Gadget.SPINNER;
    }

    public static void press(ServerPlayerEntity p) {
        MinecraftServer server = p.getServer();
        if (server == null) {
            return;
        }
        State s = STATES.computeIfAbsent(p.getUuid(), k -> new State());
        s.lastPress = server.getTicks();
    }

    public static void forceSpin(ServerPlayerEntity p, int ticks) {
        State s = STATES.computeIfAbsent(p.getUuid(), k -> new State());
        s.forced = Math.max(s.forced, ticks);
    }

    public static void clear() {
        STATES.clear();
    }

    public static void tick(MinecraftServer server) {
        if (STATES.isEmpty()) {
            return;
        }
        long now = server.getTicks();
        Iterator<Map.Entry<UUID, State>> it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, State> entry = it.next();
            State s = entry.getValue();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(entry.getKey());
            if (p == null || !p.isAlive()) {
                it.remove();
                continue;
            }
            boolean holding = now - s.lastPress <= 5L && (isSpinner(p.getMainHandStack()) || isSpinner(p.getOffHandStack()));
            if (holding) {
                s.level++;
            } else {
                s.level = Math.max(0, s.level - 4);
            }

            double rot = 0.0;
            double dy = 0.0;
            if (s.level >= 20) {
                rot = Math.min(20.0 + (s.level - 20) * 1.2, 80.0);
                if (!s.announcedSpin) {
                    s.announcedSpin = true;
                    Msg.bar(p, "Спиннер раскрутился! Держи дальше...", Formatting.YELLOW);
                }
            }
            if (s.forced > 0) {
                s.forced--;
                rot = Math.max(rot, 45.0);
            }
            if (s.level >= 60) {
                dy = Math.min(0.06 + (s.level - 60) * 0.004, 0.35);
                s.lifted = true;
                if (!s.announcedLift) {
                    s.announcedLift = true;
                    Msg.bar(p, "ВЗЛЁТ!!!", Formatting.RED);
                }
            }
            if (dy > 0.0 && !p.getWorld().getBlockState(p.getBlockPos().up(2)).isAir()) {
                dy = 0.0;
            }
            if (rot > 0.0 || dy > 0.0) {
                p.networkHandler.requestTeleport(p.getX(), p.getY() + dy, p.getZ(), p.getYaw() + (float) rot, p.getPitch());
                p.fallDistance = 0.0F;
                if (p.getWorld() instanceof ServerWorld sl && now % 2L == 0L) {
                    sl.spawnParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.0, p.getZ(), 6, 0.5, 0.3, 0.5, 0.1);
                }
            }
            if (s.lifted && s.level < 60 && !s.slowGiven) {
                s.slowGiven = true;
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 600, 0));
            }
            if (s.level == 0 && s.forced == 0) {
                it.remove();
            }
        }
    }

    private static final class State {
        int level;
        long lastPress;
        int forced;
        boolean lifted;
        boolean slowGiven;
        boolean announcedSpin;
        boolean announcedLift;
    }
}
