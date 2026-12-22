package com.shopaholic;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Msg {
    private Msg() {
    }

    public static void say(PlayerEntity p, String text, Formatting color) {
        p.sendMessage(Text.literal(text).formatted(color), false);
    }

    public static void bar(PlayerEntity p, String text, Formatting color) {
        p.sendMessage(Text.literal(text).formatted(color), true);
    }

    public static void sound(PlayerEntity p, SoundEvent event, float pitch) {
        p.getWorld().playSound(null, p.getBlockPos(), event, SoundCategory.PLAYERS, 1.0F, pitch);
    }

    public static void sound(PlayerEntity p, RegistryEntry<SoundEvent> event, float pitch) {
        sound(p, event.value(), pitch);
    }

    public static void soundAt(World w, BlockPos pos, SoundEvent event, SoundCategory cat, float vol, float pitch) {
        w.playSound(null, pos, event, cat, vol, pitch);
    }

    public static void soundAt(World w, BlockPos pos, RegistryEntry<SoundEvent> event, SoundCategory cat, float vol, float pitch) {
        soundAt(w, pos, event.value(), cat, vol, pitch);
    }
}
