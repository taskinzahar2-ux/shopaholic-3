package com.shopaholic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class CaseBlock extends Block {
    private final int tier;

    public CaseBlock(Settings settings, int tier) {
        super(settings);
        this.tier = tier;
    }

    public int tier() {
        return this.tier;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient && player instanceof ServerPlayerEntity sp) {
            PhoneServer.openCase(sp, pos, this.tier);
        }
        return ActionResult.SUCCESS;
    }
}
