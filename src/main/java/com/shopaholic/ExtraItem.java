package com.shopaholic;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

import java.util.List;

public class ExtraItem extends Item {
    private static final int FAIL = 0;
    /** Success: the item is consumed / damaged by the generic rules below. */
    private static final int OK = 1;
    /** Success: the effect already took care of the stack. */
    private static final int DONE = 2;

    private final Extra extra;

    public ExtraItem(Settings settings, Extra extra) {
        super(settings);
        this.extra = extra;
    }

    public Extra extra() {
        return this.extra;
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        if (world.isClient) {
            return ActionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayerEntity sp)) {
            return ActionResult.PASS;
        }
        ItemStack stack = player.getStackInHand(hand);
        int res = apply((ServerWorld) world, sp, stack);
        if (res == FAIL) {
            return ActionResult.FAIL;
        }
        if (this.extra.cooldown > 0) {
            player.getItemCooldownManager().set(stack, this.extra.cooldown);
        }
        if (res == OK) {
            if (this.extra.durability > 0) {
                EquipmentSlot slot = hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                stack.damage(1, player, slot);
            } else if (this.extra.cooldown == 0 || this.extra == Extra.DIAMOND_RING) {
                stack.decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }

    private static int fail(PlayerEntity p, String msg) {
        Msg.bar(p, msg, Formatting.RED);
        return FAIL;
    }

    private int apply(ServerWorld level, ServerPlayerEntity p, ItemStack stack) {
        Random rnd = level.getRandom();
        switch (this.extra) {
            case POWER_BANK: {
                PlayerInventory inv = p.getInventory();
                int fixed = 0;
                for (int i = 0; i < inv.size(); i++) {
                    ItemStack s = inv.getStack(i);
                    if (s.isDamageable() && s.isDamaged()) {
                        int heal = Math.max(1, s.getMaxDamage() / 4);
                        s.setDamage(Math.max(0, s.getDamage() - heal));
                        fixed++;
                    }
                }
                if (fixed == 0) {
                    return fail(p, "Нечего заряжать.");
                }
                Msg.say(p, "Повербанк зарядил предметов: " + fixed, Formatting.GREEN);
                Msg.sound(p, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5F);
                return OK;
            }
            case EARBUDS: {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 1200, 1));
                level.spawnParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.0, p.getZ(), 10, 0.4, 0.3, 0.4, 1.0);
                if (rnd.nextInt(6) == 0) {
                    Msg.say(p, "Один наушник выпал и потерялся навсегда...", Formatting.GRAY);
                    stack.decrement(1);
                    return DONE;
                }
                return OK;
            }
            case SNEAKERS: {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 2400, 2));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 2400, 1));
                Msg.bar(p, "Лимитка надета. Ты быстрее всех.", Formatting.GOLD);
                return DONE;
            }
            case SHAWARMA: {
                if (!p.getHungerManager().isNotFull()) {
                    return fail(p, "Ты не голоден.");
                }
                p.getHungerManager().add(12, 1.0F);
                Msg.sound(p, SoundEvents.ENTITY_GENERIC_EAT, 1.0F);
                return OK;
            }
            case BAG_OF_BAGS: {
                List<ItemStack> pool = CasePools.pool(0);
                int n = 3 + rnd.nextInt(4);
                for (int i = 0; i < n; i++) {
                    Coins.giveItem(p, pool.get(rnd.nextInt(pool.size())).copy());
                }
                if (rnd.nextInt(5) == 0) {
                    Coins.giveItem(p, new ItemStack(ModItems.extra(Extra.BAG_OF_BAGS)));
                    Msg.say(p, "В пакете лежал ещё один пакет!", Formatting.YELLOW);
                } else {
                    Msg.say(p, "Из пакета высыпалось " + n + " вещей.", Formatting.GREEN);
                }
                return OK;
            }
            case SCREEN_PROTECTOR: {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 6000, 4));
                Msg.bar(p, "Стекло наклеено. Теперь ты почти неубиваем.", Formatting.AQUA);
                return OK;
            }
            case LOTTERY_TICKET: {
                int roll = rnd.nextInt(10000);
                int prize;
                if (roll < 1) {
                    prize = 100_000;
                } else if (roll < 50) {
                    prize = 10_000;
                } else if (roll < 500) {
                    prize = 1_500;
                } else if (roll < 2000) {
                    prize = 500;
                } else {
                    prize = 0;
                }
                if (prize > 0) {
                    Coins.add(p, prize);
                    Msg.say(p, "Билет выиграл: +" + Casino.fmt(prize) + " ₽!", Formatting.GOLD);
                    Msg.sound(p, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0F);
                    PhoneServer.sync(p, -1);
                    if (prize >= 10_000) {
                        Coins.broadcast(p, Text.literal("ЛОТЕРЕЯ! ").formatted(Formatting.RED, Formatting.BOLD)
                            .append(p.getDisplayName())
                            .append(Text.literal(" стёр билет и получил " + Casino.fmt(prize) + " ₽").formatted(Formatting.YELLOW)));
                    }
                } else {
                    Msg.say(p, "Не повезло. Попробуй следующий!", Formatting.GRAY);
                }
                return OK;
            }
            case ROLEX: {
                long t = level.getTimeOfDay();
                level.setTimeOfDay(t - Math.floorMod(t, 24000L) + 24000L);
                Msg.say(p, "Время - деньги. Наступило утро.", Formatting.GOLD);
                Msg.sound(p, SoundEvents.BLOCK_NOTE_BLOCK_CHIME, 1.2F);
                return DONE;
            }
            case DIAMOND_RING: {
                List<VillagerEntity> vs = level.getEntitiesByClass(VillagerEntity.class, p.getBoundingBox().expand(6.0), e -> true);
                if (vs.isEmpty()) {
                    return fail(p, "Рядом нет жителя, которому можно сделать предложение.");
                }
                for (VillagerEntity v : vs) {
                    level.spawnParticles(ParticleTypes.HEART, v.getX(), v.getY() + 1.8, v.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
                }
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.HERO_OF_THE_VILLAGE, 36000, 0));
                Msg.say(p, "Он сказал «да»! Жители тебя обожают (Герой деревни, 30 минут).", Formatting.LIGHT_PURPLE);
                return OK;
            }
            case DESIGNER_BAG: {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 200, 0));
                level.spawnParticles(ParticleTypes.HEART, p.getX(), p.getY() + 2.0, p.getZ(), 12, 0.5, 0.3, 0.5, 0.0);
                Coins.broadcast(p, p.getDisplayName().copy()
                    .append(Text.literal(" достал брендовую сумку. Все завидуют.").formatted(Formatting.LIGHT_PURPLE)));
                return DONE;
            }
            case QUADCOPTER: {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 60, 3));
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 600, 0));
                Msg.soundAt(level, p.getBlockPos(), SoundEvents.ENTITY_BEE_LOOP_AGGRESSIVE, SoundCategory.PLAYERS, 1.0F, 1.5F);
                return OK;
            }
            case INFLATABLE_POOL: {
                BlockPos base = p.getBlockPos().offset(p.getHorizontalFacing(), 5).down();
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                        level.setBlockState(base.add(dx, 0, dz), Blocks.LIGHT_BLUE_CONCRETE.getDefaultState(), 3);
                        for (int dy = 1; dy <= 3; dy++) {
                            level.setBlockState(base.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                        }
                        level.setBlockState(base.add(dx, 1, dz),
                            edge ? Blocks.YELLOW_CONCRETE.getDefaultState() : Blocks.WATER.getDefaultState(), 3);
                    }
                }
                Msg.bar(p, "Бассейн надут. Ныряй!", Formatting.AQUA);
                return OK;
            }
            case KEYCHAIN_SLOTS: {
                Casino.pocketSlots(p);
                return DONE;
            }
            case CASH_BUNDLE: {
                int n = stack.getCount();
                Coins.add(p, n * 1000);
                stack.decrement(n);
                Msg.say(p, "Положено на счёт: " + Casino.fmt(n * 1000) + " ₽", Formatting.GREEN);
                Msg.sound(p, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F);
                PhoneServer.sync(p, -1);
                return DONE;
            }
            default:
                return FAIL;
        }
    }
}
