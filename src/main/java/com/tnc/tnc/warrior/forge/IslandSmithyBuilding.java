package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/** The permanent public forge. The caller first reserves a clear plot with supported ground. */
public final class IslandSmithyBuilding {
    public static final int HALF_X = 9, HALF_Z = 7, HEIGHT = 8, VERSION = 2;
    private static final int OLD_HALF_X = 5, OLD_HALF_Z = 4;

    private final ServerLevel level;
    private final BlockPos floor;

    private IslandSmithyBuilding(ServerLevel level, BlockPos floorCenter) {
        this.level = level;
        this.floor = floorCenter;
    }

    public static void place(ServerLevel level, BlockPos floorCenter) {
        IslandSmithyBuilding shop = new IslandSmithyBuilding(level, floorCenter);
        shop.paveFloor();
        shop.buildShelter();
        shop.installStations();
    }

    private void paveFloor() {
        for (int z = -HALF_Z; z <= HALF_Z; z++) {
            for (int x = -HALF_X; x <= HALF_X; x++) {
                for (int y = 1; y <= HEIGHT; y++) {
                    BlockState plant = level.getBlockState(floor.offset(x, y, z));
                    if (plant.is(Blocks.GRASS) || plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.FERN)
                            || plant.is(Blocks.LARGE_FERN) || plant.is(BlockTags.FLOWERS) || plant.is(Blocks.SNOW)) {
                        put(x, y, z, Blocks.AIR);
                    }
                }
                boolean rim = Math.abs(x) == HALF_X || Math.abs(z) == HALF_Z;
                boolean hotBay = x <= -4 && z <= 1;
                Block pavement = rim || hotBay ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS;
                if (z >= 4 && x >= -1 && x <= 1) pavement = Blocks.POLISHED_ANDESITE;
                put(x, 0, z, pavement);
            }
        }
    }

    private void buildShelter() {
        // A broad open smithy with two side wings. The front remains open so the guild facade is visible.
        for (int x = -HALF_X; x <= HALF_X; x++) {
            for (int y = 1; y <= 3; y++) {
                boolean window = x >= -2 && x <= 2 && y == 2;
                put(x, y, -HALF_Z, window ? Blocks.IRON_BARS : Blocks.DEEPSLATE_BRICKS);
            }
        }
        for (int z = -HALF_Z; z <= HALF_Z - 2; z++) {
            for (int y = 1; y <= 2; y++) {
                if (Math.abs(z) <= 1 && y == 2) continue;
                put(-HALF_X, y, z, Blocks.STONE_BRICKS);
                put(HALF_X, y, z, Blocks.STONE_BRICKS);
            }
        }
        BlockState post = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        BlockState crossbeam = post.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        BlockState sideBeam = post.setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        for (int x : new int[]{-HALF_X, HALF_X}) {
            for (int z : new int[]{-HALF_Z, 4}) {
                put(x, 1, z, Blocks.POLISHED_DEEPSLATE);
                put(x, 2, z, post); put(x, 3, z, post); put(x, 4, z, post);
            }
            for (int z = -HALF_Z; z <= 4; z++) put(x, 5, z, sideBeam);
        }
        for (int x = -HALF_X; x <= HALF_X; x++) {
            put(x, 5, -HALF_Z, crossbeam); put(x, 5, 4, crossbeam);
            int distance = Math.abs(x);
            int roofY = distance <= 2 ? 8 : distance <= 5 ? 7 : 6;
            BlockState slate = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(
                    BlockStateProperties.SLAB_TYPE, distance == 3 || distance == 4 ? SlabType.TOP : SlabType.BOTTOM);
            for (int z = -HALF_Z; z <= 4; z++) put(x, roofY, z, slate);
            if (distance <= 2) { put(x, 6, -HALF_Z, Blocks.DARK_OAK_PLANKS); put(x, 6, 4, Blocks.DARK_OAK_PLANKS); }
        }
        for (int cx : new int[]{-6, -3}) {
            for (int y = 1; y <= 5; y++) put(cx, y, -5, Blocks.DEEPSLATE_BRICKS);
            put(cx, 6, -5, Blocks.CAMPFIRE.defaultBlockState());
            for (Direction side : Direction.Plane.HORIZONTAL) {
                put(cx + side.getStepX(), 6, -5 + side.getStepZ(), Blocks.POLISHED_DEEPSLATE);
                put(cx + side.getStepX(), 7, -5 + side.getStepZ(), Blocks.DEEPSLATE_BRICK_SLAB);
            }
        }
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
        put(-8, 4, 4, lamp); put(8, 4, 4, lamp); put(-8, 4, -2, lamp); put(8, 4, -2, lamp);
    }

    private void installStations() {
        station(-3, -1, WarriorForgeContent.HEARTH);
        station(0, 0, WarriorForgeContent.ANVIL);
        station(3, -1, WarriorForgeContent.BATH);
        if (level.getBlockEntity(floor.offset(3, 1, -1)) instanceof WarriorForgeEntity bath) {
            bath.water = 10;
            bath.changed();
        }
        put(4, 1, -3, Blocks.CRAFTING_TABLE);
        put(6, 1, -3, Blocks.CRAFTING_TABLE);
        put(-7, 1, 2, Blocks.BARREL); put(-7, 1, 3, Blocks.BARREL);
        put(7, 1, 2, Blocks.BARREL); put(7, 1, 3, Blocks.BARREL);
        sign(4, 2, -3, "锻造锤", "□　铁　铁", "□　棍　铁", "□　棍　□");
        sign(6, 2, -3, "材料库", "矮人金属", "右键协会", "");
        sign(0, 4, 6, "石砧矮人铁匠协会", "左翼　锻造　右翼", "持锤或坯问卡瓦", "晋级请找铁砧长");
    }

    private void station(int x, int z, Block station) {
        put(x, 1, z, station.defaultBlockState().setValue(WarriorForgeBlock.FACING, Direction.SOUTH));
    }

    private void sign(int x, int y, int z, String... lines) {
        BlockPos pos = floor.offset(x, y, z);
        put(x, y, z, Blocks.DARK_OAK_WALL_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            var text = sign.getFrontText().setColor(DyeColor.YELLOW);
            for (int line = 0; line < lines.length; line++) text = text.setMessage(line, Component.literal(lines[line]));
            sign.setText(text, true);
            sign.setWaxed(true);
            sign.setChanged();
            level.sendBlockUpdated(pos, sign.getBlockState(), sign.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Returns true when only the empty outer ring must be claimed for an old 11x9 shop. */
    public static boolean canExpand(ServerLevel level, BlockPos floorCenter) {
        for (int x = -HALF_X; x <= HALF_X; x++) for (int z = -HALF_Z; z <= HALF_Z; z++) {
            boolean old = Math.abs(x) <= OLD_HALF_X && Math.abs(z) <= OLD_HALF_Z;
            if (old) continue;
            for (int y = 0; y <= HEIGHT + 1; y++) {
                BlockPos pos = floorCenter.offset(x, y, z);
                if (level.getBlockEntity(pos) != null || !safeReplace(level.getBlockState(pos), y == 0)) return false;
            }
        }
        return true;
    }

    private static boolean safeReplace(BlockState state, boolean floor) {
        if (state.isAir() || state.is(Blocks.GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN) || state.is(BlockTags.FLOWERS) || state.is(Blocks.SNOW)) return true;
        return floor && (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.PODZOL) || state.is(Blocks.STONE) || state.is(Blocks.ANDESITE)
                || state.is(Blocks.DIORITE) || state.is(Blocks.GRANITE));
    }

    private void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(floor.offset(x, y, z), state, Block.UPDATE_CLIENTS);
    }
}
