package com.shopaholic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Builds a house in front of the player. Coordinates are local: x = right, y = up, z = forward. */
public class HouseBuilder {
    private static final int FLAGS = 2;

    private final World level;
    private final BlockPos base;
    private final Direction facing;
    private final int fx;
    private final int fz;
    private final int rx;
    private final int rz;

    private HouseBuilder(World level, BlockPos base, Direction facing) {
        this.level = level;
        this.base = base;
        this.facing = facing;
        this.fx = facing.getOffsetX();
        this.fz = facing.getOffsetZ();
        this.rx = -this.fz;
        this.rz = this.fx;
    }

    public static void build(Type type, World level, PlayerEntity player) {
        Direction facing = player.getHorizontalFacing();
        int ahead = type == Type.MARKETPLACE ? 4 : 3;
        BlockPos base = player.getBlockPos().offset(facing, ahead).down();
        HouseBuilder b = new HouseBuilder(level, base, facing);
        switch (type) {
            case APARTMENT -> b.apartment();
            case STUDIO -> b.studio();
            case MANSION -> b.mansion();
            case MARKETPLACE -> b.marketplace();
        }
    }

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(
            this.base.getX() + this.rx * x + this.fx * z,
            this.base.getY() + y,
            this.base.getZ() + this.rz * x + this.fz * z
        );
    }

    private void set(int x, int y, int z, BlockState state) {
        this.level.setBlockState(this.at(x, y, z), state, FLAGS);
    }

    private void set(int x, int y, int z, Block block) {
        this.set(x, y, z, block.getDefaultState());
    }

    private void setFacing(int x, int y, int z, Block block, Direction dir) {
        this.set(x, y, z, block.getDefaultState().with(Properties.HORIZONTAL_FACING, dir));
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        BlockState state = block.getDefaultState();
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                    this.set(x, y, z, state);
                }
            }
        }
    }

    private void bed(int x, int y, int z) {
        BlockState bedState = Blocks.RED_BED.getDefaultState().with(Properties.HORIZONTAL_FACING, this.facing);
        this.set(x, y, z, bedState.with(Properties.BED_PART, BedPart.FOOT));
        this.set(x, y, z + 1, bedState.with(Properties.BED_PART, BedPart.HEAD));
    }

    private void chest(int x, int y, int z, ItemStack... items) {
        this.setFacing(x, y, z, Blocks.CHEST, this.facing.getOpposite());
        if (this.level.getBlockEntity(this.at(x, y, z)) instanceof Inventory container) {
            int slot = 0;
            for (ItemStack s : items) {
                if (slot >= container.size()) {
                    break;
                }
                container.setStack(slot++, s);
            }
        }
    }

    /** Foundation, floor, walls, windows, roof and a door gap in the front wall. */
    private void shell(int hw, int d, int h, Block wall, Block floor, Block roof, Block glass,
                       int doorHalfWidth, int doorHeight, int winY1, int winY2, int winStep) {
        this.fill(-hw - 1, 1, -1, hw + 1, h + 2, d, Blocks.AIR);
        this.fill(-hw, -4, 0, hw, -1, d - 1, Blocks.COBBLESTONE);
        this.fill(-hw, 0, 0, hw, 0, d - 1, floor);
        this.fill(-hw, 1, 0, hw, h - 2, d - 1, wall);
        this.fill(-hw + 1, 1, 1, hw - 1, h - 2, d - 2, Blocks.AIR);
        this.fill(-hw, h - 1, 0, hw, h - 1, d - 1, roof);
        for (int z = 2; z <= d - 3; z += winStep) {
            for (int y = winY1; y <= winY2; y++) {
                this.set(-hw, y, z, glass);
                this.set(hw, y, z, glass);
            }
        }
        for (int x = -hw + 2; x <= hw - 2; x += winStep) {
            for (int y = winY1; y <= winY2; y++) {
                this.set(x, y, d - 1, glass);
            }
        }
        this.fill(-doorHalfWidth, 1, 0, doorHalfWidth, doorHeight, 0, Blocks.AIR);
    }

    private void apartment() {
        int hw = 3;
        int d = 8;
        int h = 5;
        this.shell(hw, d, h, Blocks.WHITE_CONCRETE, Blocks.OAK_PLANKS, Blocks.STONE_BRICKS, Blocks.GLASS, 0, 2, 2, 3, 3);
        this.fill(-1, 1, 2, 1, 1, 4, Blocks.RED_CARPET);
        this.bed(-2, 1, 5);
        this.set(2, 1, 6, Blocks.CRAFTING_TABLE);
        this.setFacing(2, 1, 5, Blocks.FURNACE, this.facing.getOpposite());
        this.chest(2, 1, 4, new ItemStack(Items.GOLD_INGOT, 6), new ItemStack(Items.BREAD, 8));
        this.set(2, 1, 3, Blocks.BOOKSHELF);
        this.set(0, 3, 4, Blocks.SEA_LANTERN);
    }

    private void studio() {
        int hw = 4;
        int d = 10;
        int h = 6;
        this.shell(hw, d, h, Blocks.QUARTZ_BLOCK, Blocks.SPRUCE_PLANKS, Blocks.STONE_BRICKS, Blocks.GLASS, 1, 3, 2, 4, 3);
        this.fill(-1, 1, 2, 1, 1, 6, Blocks.BLUE_CARPET);
        this.bed(-3, 1, 7);
        this.setFacing(3, 1, 2, Blocks.FURNACE, this.facing.getOpposite());
        this.setFacing(3, 1, 3, Blocks.SMOKER, this.facing.getOpposite());
        this.set(3, 1, 4, Blocks.CRAFTING_TABLE);
        this.chest(3, 1, 5, new ItemStack(Items.GOLD_INGOT, 12), new ItemStack(Items.GOLDEN_APPLE, 4));
        this.fill(-3, 1, 2, -3, 2, 4, Blocks.BOOKSHELF);
        this.set(0, 4, 3, Blocks.SEA_LANTERN);
        this.set(0, 4, 7, Blocks.SEA_LANTERN);
    }

    private void mansion() {
        int hw = 10;
        int d = 15;
        int h = 8;
        this.shell(hw, d, h, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.DEEPSLATE_BRICKS, Blocks.GLASS, 1, 4, 2, 5, 3);
        this.fill(-2, 1, 0, -2, 5, 0, Blocks.QUARTZ_PILLAR);
        this.fill(2, 1, 0, 2, 5, 0, Blocks.QUARTZ_PILLAR);
        int[] zs = {3, 7, 11};
        for (int z : zs) {
            this.fill(-5, 1, z, -5, h - 2, z, Blocks.QUARTZ_PILLAR);
            this.fill(5, 1, z, 5, h - 2, z, Blocks.QUARTZ_PILLAR);
            this.set(-6, h - 2, z, Blocks.SEA_LANTERN);
            this.set(0, h - 2, z, Blocks.SEA_LANTERN);
            this.set(6, h - 2, z, Blocks.SEA_LANTERN);
        }
        this.fill(-1, 1, 1, 1, 1, 10, Blocks.RED_CARPET);
        this.bed(-9, 1, 12);
        this.bed(-7, 1, 12);
        this.bed(7, 1, 12);
        this.bed(9, 1, 12);
        this.fill(-3, 1, 13, 3, 3, 13, Blocks.BOOKSHELF);
        this.fill(-9, 1, 2, -9, 3, 6, Blocks.BOOKSHELF);
        this.setFacing(9, 1, 2, Blocks.FURNACE, this.facing.getOpposite());
        this.setFacing(9, 1, 3, Blocks.SMOKER, this.facing.getOpposite());
        this.setFacing(9, 1, 4, Blocks.BLAST_FURNACE, this.facing.getOpposite());
        this.set(9, 1, 5, Blocks.CRAFTING_TABLE);
        this.chest(-2, 1, 12, new ItemStack(Items.DIAMOND, 16), new ItemStack(Items.EMERALD, 32), new ItemStack(Items.NETHERITE_INGOT, 2));
        this.chest(2, 1, 12,
            new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64),
            new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64),
            new ItemStack(Items.GOLDEN_APPLE, 8), new ItemStack(Items.TOTEM_OF_UNDYING, 1));
        this.set(0, 1, 12, Blocks.GOLD_BLOCK);
        this.set(0, 2, 12, Blocks.EMERALD_BLOCK);
    }

    /** The endgame building: a huge mall with a register, a casino floor and loot. */
    private void marketplace() {
        int hw = 15;
        int d = 25;
        int h = 9;
        this.shell(hw, d, h, Blocks.WHITE_CONCRETE, Blocks.POLISHED_DIORITE, Blocks.SEA_LANTERN, Blocks.GLASS, 2, 4, 2, 5, 3);
        // pillars and a red carpet leading to the register
        for (int z = 4; z <= d - 4; z += 5) {
            this.fill(-6, 1, z, -6, h - 2, z, Blocks.QUARTZ_PILLAR);
            this.fill(6, 1, z, 6, h - 2, z, Blocks.QUARTZ_PILLAR);
        }
        this.fill(-1, 1, 1, 1, 1, d - 4, Blocks.RED_CARPET);
        // ceiling lights
        for (int x = -12; x <= 12; x += 6) {
            for (int z = 3; z <= d - 3; z += 6) {
                this.set(x, h - 2, z, Blocks.SEA_LANTERN);
            }
        }
        // register at the end of the carpet
        this.set(0, 1, d - 3, ModBlocks.SHOP);
        // casino floor on the left
        for (int i = 0; i < 4; i++) {
            this.set(-13 + i * 2, 1, 4, ModBlocks.SLOT_MACHINE);
        }
        for (int i = 0; i < 3; i++) {
            this.set(-12 + i * 3, 1, 10, ModBlocks.COIN_FLIP);
        }
        // parcel stands on the right
        for (int t = 0; t < 5; t++) {
            this.set(8 + t * 1, 1, 4, ModBlocks.caseBlock(t));
        }
        // treasure room
        this.chest(-13, 1, d - 3,
            new ItemStack(Items.DIAMOND, 64), new ItemStack(Items.EMERALD, 64), new ItemStack(Items.NETHERITE_INGOT, 8),
            new ItemStack(Items.GOLDEN_APPLE, 16), new ItemStack(Items.TOTEM_OF_UNDYING, 2), new ItemStack(Items.ELYTRA, 1));
        this.chest(13, 1, d - 3,
            new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.GOLD_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64),
            new ItemStack(Items.NETHER_STAR, 1), new ItemStack(Items.BEACON, 1));
        this.set(-13, 1, d - 5, Blocks.GOLD_BLOCK);
        this.set(13, 1, d - 5, Blocks.GOLD_BLOCK);
    }

    public enum Type {
        APARTMENT,
        STUDIO,
        MANSION,
        MARKETPLACE
    }
}
