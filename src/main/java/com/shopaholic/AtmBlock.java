package com.shopaholic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** ATM: ПКМ снимает наличные (до 10 000 ₽ пачками по 1 000), ПКМ с шифтом кладёт все пачки с собой на счёт. */
public class AtmBlock extends Block {
    public AtmBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient || !(player instanceof ServerPlayerEntity sp)) {
            return ActionResult.SUCCESS;
        }
        if (player.isSneaking()) {
            PlayerInventory inv = player.getInventory();
            int bundles = 0;
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (s.isOf(ModItems.extra(Extra.CASH_BUNDLE))) {
                    bundles += s.getCount();
                    inv.setStack(i, ItemStack.EMPTY);
                }
            }
            if (bundles == 0) {
                Msg.bar(player, "У тебя нет пачек наличных.", Formatting.RED);
            } else {
                Coins.add(player, bundles * 1000);
                Msg.say(player, "Внесено: " + Casino.fmt(bundles * 1000) + " ₽", Formatting.GREEN);
                Msg.sound(player, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F);
                PhoneServer.sync(sp, -1);
            }
            return ActionResult.SUCCESS;
        }
        int n = Math.min(10, Coins.balance(player) / 1000);
        if (n <= 0) {
            Msg.bar(player, "Нужно минимум 1 000 ₽ на счёте.", Formatting.RED);
            return ActionResult.SUCCESS;
        }
        Coins.spend(player, n * 1000);
        Coins.giveItem(player, new ItemStack(ModItems.extra(Extra.CASH_BUNDLE), n));
        Msg.say(player, "Выдано: " + n + " пачек (" + Casino.fmt(n * 1000) + " ₽). Шифт+ПКМ: положить обратно.", Formatting.GOLD);
        Msg.sound(player, SoundEvents.ENTITY_ITEM_PICKUP, 1.0F);
        PhoneServer.sync(sp, -1);
        return ActionResult.SUCCESS;
    }
}
