package com.shopaholic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.SheepEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.List;
import java.util.Map;

public class GadgetItem extends Item {
    private static final int FAIL = 0;
    private static final int OK = 1;
    private static final int OK_FREE = 2;

    private static final Map<Item, Item> COOKING = Map.of(
        Items.BEEF, Items.COOKED_BEEF,
        Items.PORKCHOP, Items.COOKED_PORKCHOP,
        Items.CHICKEN, Items.COOKED_CHICKEN,
        Items.MUTTON, Items.COOKED_MUTTON,
        Items.RABBIT, Items.COOKED_RABBIT,
        Items.COD, Items.COOKED_COD,
        Items.SALMON, Items.COOKED_SALMON,
        Items.POTATO, Items.BAKED_POTATO,
        Items.KELP, Items.DRIED_KELP
    );

    private final Gadget gadget;

    public GadgetItem(Settings settings, Gadget gadget) {
        super(settings);
        this.gadget = gadget;
    }

    public Gadget gadget() {
        return this.gadget;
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
        int res = this.apply((ServerWorld) world, sp, hand);
        if (res == FAIL) {
            return ActionResult.FAIL;
        }
        if (this.gadget != Gadget.SPINNER) {
            Msg.soundAt(world, player.getBlockPos(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0F, 1.2F);
            Msg.bar(player, this.gadget.ruName + ": готово!", Formatting.GREEN);
        }
        if (res == OK && stack.isDamageable()) {
            EquipmentSlot slot = hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            stack.damage(1, player, slot);
        }
        return ActionResult.SUCCESS;
    }

    private static int fail(PlayerEntity player, String message) {
        Msg.bar(player, message, Formatting.RED);
        return FAIL;
    }

    private static void particles(ServerWorld level, net.minecraft.particle.ParticleEffect type, ServerPlayerEntity p,
                                  double yOff, int count, double dx, double dy, double dz, double speed) {
        level.spawnParticles(type, p.getX(), p.getY() + yOff, p.getZ(), count, dx, dy, dz, speed);
    }

    private int apply(ServerWorld level, ServerPlayerEntity player, Hand hand) {
        Hand other = hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND;
        MinecraftServer server = level.getServer();
        Random rnd = level.getRandom();

        switch (this.gadget) {
            case AIR_CONDITIONER: {
                BlockPos c = player.getBlockPos();
                int radius = 9;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (dx * dx + dz * dz > radius * radius) {
                            continue;
                        }
                        int x = c.getX() + dx;
                        int z = c.getZ() + dz;
                        int y = level.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
                        BlockPos top = new BlockPos(x, y, z);
                        BlockPos below = top.down();
                        BlockState bs = level.getBlockState(below);
                        if (bs.isOf(Blocks.WATER)) {
                            level.setBlockState(below, Blocks.ICE.getDefaultState(), 3);
                        } else if (level.getBlockState(top).isAir() && bs.isSideSolidFullSquare(level, below, Direction.UP)) {
                            level.setBlockState(top, Blocks.SNOW.getDefaultState(), 3);
                        }
                    }
                }
                for (LivingEntity e : level.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(radius), ex -> ex != player)) {
                    e.setFrozenTicks(300);
                }
                particles(level, ParticleTypes.SNOWFLAKE, player, 1.5, 300, 5.0, 2.0, 5.0, 0.05);
                Msg.soundAt(level, player.getBlockPos(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 2.0F, 0.6F);
                ItemStack ice = new ItemStack(Items.ICE);
                ice.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Ледышка (бывший кондиционер)").formatted(Formatting.AQUA));
                player.setStackInHand(hand, ice);
                Msg.bar(player, "Кондиционер переморозил всё и сам превратился в лёд!", Formatting.AQUA);
                return OK_FREE;
            }
            case SPINNER: {
                Spinner.press(player);
                return OK_FREE;
            }
            case VACUUM: {
                List<ItemEntity> items = level.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(15.0), e -> true);
                List<LivingEntity> mobs = level.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(15.0),
                    e -> e != player && !(e instanceof PlayerEntity));
                if (items.isEmpty() && mobs.isEmpty()) {
                    return fail(player, "Поблизости нечего засасывать.");
                }
                for (ItemEntity it : items) {
                    it.setPosition(player.getX(), player.getY(), player.getZ());
                }
                int n = 0;
                for (LivingEntity e : mobs) {
                    if (n++ >= 40) {
                        break;
                    }
                    e.setPosition(player.getX() + (rnd.nextDouble() - 0.5) * 3.0, player.getY(), player.getZ() + (rnd.nextDouble() - 0.5) * 3.0);
                    e.velocityModified = true;
                }
                particles(level, ParticleTypes.SMOKE, player, 1.0, 80, 2.0, 1.0, 2.0, 0.2);
                Msg.soundAt(level, player.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.5F, 0.5F);
                return OK;
            }
            case MICROWAVE: {
                ItemStack food = player.getStackInHand(other);
                Item cooked = COOKING.get(food.getItem());
                if (cooked == null) {
                    return fail(player, "Возьми сырую еду в другую руку.");
                }
                int count = Math.min(food.getCount() * 2, cooked.getMaxCount());
                player.setStackInHand(other, new ItemStack(cooked, count));
                return OK;
            }
            case HAIRDRYER: {
                BlockPos c = player.getBlockPos();
                int removed = 0;
                int r = 6;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dy = -r; dy <= r; dy++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (dx * dx + dy * dy + dz * dz > r * r) {
                                continue;
                            }
                            BlockPos p = c.add(dx, dy, dz);
                            if (level.getBlockState(p).isOf(Blocks.WATER)) {
                                level.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
                                removed++;
                            }
                        }
                    }
                }
                if (removed == 0) {
                    return fail(player, "Тут и так сухо.");
                }
                particles(level, ParticleTypes.CLOUD, player, 1.0, 40, 2.0, 1.0, 2.0, 0.1);
                return OK;
            }
            case FAN: {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 80, 3));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 700, 0));
                Spinner.forceSpin(player, 80);
                return OK;
            }
            case IRON: {
                int did = 0;
                ItemStack target = player.getStackInHand(other);
                if (target.isDamageable() && target.isDamaged()) {
                    target.setDamage(0);
                    did++;
                }
                BlockPos c = player.getBlockPos();
                for (int dx = -5; dx <= 5; dx++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        for (int dy = 0; dy <= 8; dy++) {
                            BlockPos p = c.add(dx, dy, dz);
                            BlockState bs = level.getBlockState(p);
                            if (bs.isIn(BlockTags.LEAVES)
                                || bs.isOf(Blocks.SHORT_GRASS)
                                || bs.isOf(Blocks.TALL_GRASS)
                                || bs.isOf(Blocks.FERN)
                                || bs.isOf(Blocks.SNOW)) {
                                level.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
                                did++;
                            }
                        }
                    }
                }
                if (did == 0) {
                    return fail(player, "Нечего гладить.");
                }
                return OK;
            }
            case FRIDGE: {
                player.getHungerManager().add(20, 1.0F);
                int roll = rnd.nextInt(8);
                if (roll == 0) {
                    Msg.say(player, "Открыл холодильник. Внутри только лампочка и грусть.", Formatting.GRAY);
                } else {
                    ItemStack snack = switch (roll) {
                        case 1 -> new ItemStack(Items.CAKE);
                        case 2 -> new ItemStack(Items.PUMPKIN_PIE, 2);
                        case 3 -> new ItemStack(Items.COOKIE, 2);
                        case 4 -> new ItemStack(Items.SWEET_BERRIES, 8);
                        case 5 -> new ItemStack(Items.BREAD, 4);
                        case 6 -> new ItemStack(Items.GOLDEN_CARROT, 2);
                        default -> new ItemStack(Items.APPLE, 3);
                    };
                    Coins.giveItem(player, snack);
                }
                return OK;
            }
            case COFFEE: {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 1));
                for (int i = 0; i < 12; i++) {
                    Tasks.later(server, i * 3, () -> {
                        if (!player.isRemoved() && player.isAlive()) {
                            Vec3d look = player.getRotationVector();
                            player.setVelocity(look.x * 0.9, player.getVelocity().y, look.z * 0.9);
                            player.velocityModified = true;
                            particles(level, ParticleTypes.CLOUD, player, 0.2, 4, 0.2, 0.1, 0.2, 0.02);
                        }
                    });
                }
                return OK;
            }
            case LAMP: {
                for (LivingEntity e : level.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(16.0),
                    ex -> ex != player && !(ex instanceof PlayerEntity))) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 200, 0));
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 6000, 0));
                particles(level, ParticleTypes.END_ROD, player, 1.5, 60, 1.5, 1.0, 1.5, 0.05);
                return OK;
            }
            case HUMIDIFIER: {
                level.setWeather(0, 6000, true, false);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 3600, 0));
                particles(level, ParticleTypes.RAIN, player, 2.0, 80, 2.0, 1.0, 2.0, 0.1);
                return OK;
            }
            case SPEAKER: {
                for (int beat = 0; beat < 8; beat++) {
                    Tasks.later(server, beat * 5, () -> {
                        for (LivingEntity e : level.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(9.0), ex -> ex != player)) {
                            e.addVelocity(0.0, 0.9, 0.0);
                            e.velocityModified = true;
                        }
                        particles(level, ParticleTypes.NOTE, player, 2.0, 12, 3.0, 1.0, 3.0, 1.0);
                        Msg.soundAt(level, player.getBlockPos(), SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM, SoundCategory.PLAYERS, 2.0F, 0.5F);
                    });
                }
                return OK;
            }
            case TV: {
                List<MobEntity> mobs = level.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(24.0), e -> true);
                if (mobs.isEmpty()) {
                    return fail(player, "Зрителей рядом нет.");
                }
                for (MobEntity m : mobs) {
                    m.setAiDisabled(true);
                    m.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 200, 0));
                }
                Tasks.later(server, 200, () -> {
                    for (MobEntity m : mobs) {
                        if (m.isAlive()) {
                            m.setAiDisabled(false);
                        }
                    }
                });
                return OK;
            }
            case CONSOLE: {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 4));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 2));
                particles(level, ParticleTypes.HAPPY_VILLAGER, player, 1.0, 60, 0.5, 1.0, 0.5, 0.4);
                Msg.soundAt(level, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
                return OK;
            }
            case DRONE: {
                List<ItemStack> pool = CasePools.pool(0);
                ItemStack loot = pool.get(rnd.nextInt(pool.size())).copy();
                Msg.say(player, "Дрон улетел за добычей...", Formatting.GRAY);
                Tasks.later(server, 80, () -> {
                    if (!player.isRemoved()) {
                        Text name = loot.getName();
                        int n = loot.getCount();
                        Coins.giveItem(player, loot);
                        Msg.say(player, "Дрон вернулся с доставкой: " + n + "x " + name.getString(), Formatting.GREEN);
                        Msg.sound(player, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0F);
                    }
                });
                return OK;
            }
            case WASHER: {
                player.clearStatusEffects();
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 600, 1));
                for (SheepEntity s : level.getEntitiesByClass(SheepEntity.class, player.getBoundingBox().expand(12.0), e -> true)) {
                    s.setColor(DyeColor.WHITE);
                }
                particles(level, ParticleTypes.BUBBLE_POP, player, 1.0, 60, 1.0, 1.0, 1.0, 0.1);
                return OK;
            }
            default:
                return FAIL;
        }
    }
}
