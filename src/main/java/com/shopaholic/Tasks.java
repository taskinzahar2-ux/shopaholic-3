package com.shopaholic;

import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Tiny "run this later" scheduler driven by the server tick. */
public final class Tasks {
    private static final List<Task> TASKS = new ArrayList<>();

    private Tasks() {
    }

    public static void later(MinecraftServer server, int ticks, Runnable run) {
        TASKS.add(new Task((long) server.getTicks() + ticks, run));
    }

    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) {
            return;
        }
        long now = server.getTicks();
        List<Task> due = new ArrayList<>();
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            if (t.at() <= now) {
                due.add(t);
                it.remove();
            }
        }
        for (Task t : due) {
            try {
                t.run().run();
            } catch (Exception e) {
                ShopaholicMod.LOGGER.error("Shopaholic task failed", e);
            }
        }
    }

    public static void clear() {
        TASKS.clear();
    }

    private record Task(long at, Runnable run) {
    }
}
