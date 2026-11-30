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
    public static final int HALF_X = 5, HALF_Z = 4, HEIGHT = 6;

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
                boolean hotBay = x <= -2 && z <= 0;
                Block pavement = rim || hotBay ? Blocks.POLISHED_DEEPSLATE : Blocks.STONE_BRICKS;
                if (z >= 2 && x >= -1 && x <= 1) pavement = Blocks.POLISHED_ANDESITE;
                put(x, 0, z, pavement);
            }
        }
    }

    private void buildShelter() {
        for (int x = -HALF_X; x <= HALF_X; x++) {
            for (int y = 1; y <= 3; y++) {
                boolean flue = x >= -4 && x <= -2;
                boolean window = x >= 0 && x <= 2 && y == 2;
                Block wall = window ? Blocks.IRON_BARS : flue ? Blocks.DEEPSLATE_BRICKS : Blocks.STONE_BRICKS;
                put(x, y, -4, wall);
            }
        }

        BlockState post = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        BlockState crossbeam = post.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        BlockState sideBeam = post.setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        for (int x : new int[]{-HALF_X, HALF_X}) {
            for (int z : new int[]{-4, 2}) {
                put(x, 1, z, Blocks.POLISHED_DEEPSLATE);
                put(x, 2, z, post);
                put(x, 3, z, post);
            }
            for (int z = -4; z <= 2; z++) put(x, 4, z, sideBeam);
        }
        for (int x = -HALF_X; x <= HALF_X; x++) {
            put(x, 4, -4, crossbeam);
            put(x, 4, 2, crossbeam);
            // Three slate courses step up to the ridge. The chimney projects through the west slope.
            int distance = Math.abs(x);
            int roofY = distance <= 1 ? 6 : 5;
            BlockState slate = Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(
                    BlockStateProperties.SLAB_TYPE, distance == 2 || distance == 3 ? SlabType.TOP : SlabType.BOTTOM);
            for (int z = -4; z <= 2; z++) put(x, roofY, z, slate);
            if (distance <= 1) {
                put(x, 5, -4, Blocks.DARK_OAK_PLANKS);
                put(x, 5, 2, Blocks.DARK_OAK_PLANKS);
            }
        }

        // A recessed campfire vents smoke through an open chimney. The fire is above the work area.
        for (int y = 1; y <= 4; y++) put(-3, y, -3, Blocks.DEEPSLATE_BRICKS);
        put(-3, 5, -3, Blocks.CAMPFIRE.defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            put(-3 + side.getStepX(), 5, -3 + side.getStepZ(), Blocks.POLISHED_DEEPSLATE);
            put(-3 + side.getStepX(), 6, -3 + side.getStepZ(), Blocks.DEEPSLATE_BRICK_SLAB);
        }
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
        put(-4, 3, 2, lamp);
        put(4, 3, 2, lamp);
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
        sign(4, 2, -3, "锻造锤", "□　铁　铁", "□　棍　铁", "□　棍　□");
        sign(0, 4, 3, "卡瓦的工坊", "左炉　中砧　右槽", "持锤或坯问卡瓦", "");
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

    private void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(floor.offset(x, y, z), state, Block.UPDATE_CLIENTS);
    }
}
