package com.shopaholic;

import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/** The ending: buying the MARKETPLACE. Titles for everyone, a money-rain of particles, fanfare. */
public final class Finale {
    private Finale() {
    }

    public static void play(ServerPlayerEntity buyer) {
        MinecraftServer server = buyer.getServer();
        if (server == null) {
            return;
        }
        Text name = buyer.getDisplayName();
        Coins.broadcast(buyer, Text.literal("★ ").formatted(Formatting.GOLD, Formatting.BOLD)
            .append(name)
            .append(Text.literal(" открыл свой МАРКЕТПЛЕЙС. Шопоголизм побеждён... или нет?").formatted(Formatting.YELLOW)));

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            p.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 80, 20));
            p.networkHandler.sendPacket(new SubtitleS2CPacket(
                Text.empty().append(name).append(Text.literal(" купил всё").formatted(Formatting.YELLOW))));
            p.networkHandler.sendPacket(new TitleS2CPacket(Text.literal("МАРКЕТПЛЕЙС").formatted(Formatting.GOLD, Formatting.BOLD)));
        }

        ServerWorld level = (ServerWorld) buyer.getWorld();
        BlockPos center = buyer.getBlockPos();
        for (int i = 0; i < 100; i++) {
            final int step = i;
            Tasks.later(server, i * 2, () -> {
                if (buyer.isRemoved()) {
                    return;
                }
                level.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, center.getX() + 0.5, center.getY() + 8.0, center.getZ() + 0.5,
                    30, 8.0, 0.5, 8.0, 0.3);
                level.spawnParticles(ParticleTypes.HAPPY_VILLAGER, center.getX() + 0.5, center.getY() + 7.0, center.getZ() + 0.5,
                    20, 8.0, 0.5, 8.0, 0.0);
                if (step % 10 == 0) {
                    Msg.soundAt(level, center, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 2.0F, 0.8F + (step % 30) * 0.02F);
                }
            });
        }
    }
}
