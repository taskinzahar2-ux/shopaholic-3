package com.shopaholic;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class HouseKeyItem extends Item {
    private final HouseBuilder.Type type;

    public HouseKeyItem(Settings settings, HouseBuilder.Type type) {
        super(settings);
        this.type = type;
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        HouseBuilder.build(this.type, world, player);
        if (!player.getAbilities().creativeMode) {
            stack.decrement(1);
        }
        String what = switch (this.type) {
            case APARTMENT -> "однушка";
            case STUDIO -> "студия";
            case MANSION -> "особняк";
            case MARKETPLACE -> "МАРКЕТПЛЕЙС";
        };
        player.sendMessage(Text.literal("Поздравляем с покупкой! Ваш новый дом: " + what + ".").formatted(Formatting.GREEN), false);
        Msg.soundAt(world, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
        if (this.type == HouseBuilder.Type.MARKETPLACE && player instanceof ServerPlayerEntity sp) {
            Finale.play(sp);
        }
        return ActionResult.SUCCESS;
    }
}
