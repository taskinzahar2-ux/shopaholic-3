package com.shopaholic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A block that opens the phone UI on a given page (shop register, slot machine, coin flip table). */
public class PhoneBlock extends Block {
    private final int page;

    public PhoneBlock(Settings settings, int page) {
        super(settings);
        this.page = page;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && player instanceof ServerPlayerEntity sp) {
            PhoneServer.open(sp, this.page);
        }
        return ActionResult.SUCCESS;
    }
}
