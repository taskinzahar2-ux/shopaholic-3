package com.shopaholic;

import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Delivers a case block "from the sky" as a glowing falling block. */
public final class CaseDrop {
    private CaseDrop() {
    }

    public static void order(ServerPlayerEntity player, int tier) {
        ServerWorld level = (ServerWorld) player.getWorld();
        MinecraftServer server = level.getServer();
        Vec3d look = player.getRotationVector();
        double fx = look.x;
        double fz = look.z;
        double len = Math.sqrt(fx * fx + fz * fz);
        if (len < 0.01) {
            fx = 0.0;
            fz = 1.0;
            len = 1.0;
        }
        fx /= len;
        fz /= len;
        int x = (int) Math.floor(player.getX() + fx * 7.0);
        int z = (int) Math.floor(player.getZ() + fz * 7.0);
        int y = Math.min(player.getBlockY() + 40, 300);
        FallingBlockEntity fb = FallingBlockEntity.spawnFromBlock(level, new BlockPos(x, y, z), ModBlocks.caseBlock(tier).getDefaultState());
        fb.setGlowing(true);
        Msg.bar(player, "Смотри вперёд и вверх: кейс уже летит!", Formatting.AQUA);
        Msg.soundAt(level, player.getBlockPos(), SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1.5F, 0.8F);
        trail(level, server, fb, 0);
    }

    private static void trail(ServerWorld level, MinecraftServer server, FallingBlockEntity fb, int guard) {
        Tasks.later(server, 1, () -> {
            if (!fb.isRemoved() && guard <= 400) {
                level.spawnParticles(ParticleTypes.CLOUD, fb.getX(), fb.getY() + 1.0, fb.getZ(), 6, 0.2, 0.5, 0.2, 0.01);
                level.spawnParticles(ParticleTypes.FLAME, fb.getX(), fb.getY() + 1.0, fb.getZ(), 3, 0.1, 0.3, 0.1, 0.02);
                trail(level, server, fb, guard + 1);
            } else {
                level.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, fb.getX(), fb.getY() + 0.5, fb.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                level.spawnParticles(ParticleTypes.CLOUD, fb.getX(), fb.getY() + 0.5, fb.getZ(), 40, 1.0, 0.5, 1.0, 0.1);
                Msg.soundAt(level, BlockPos.ofFloored(fb.getPos()), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 1.0F, 0.9F);
            }
        });
    }
}
