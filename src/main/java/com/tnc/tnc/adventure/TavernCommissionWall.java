package com.tnc.tnc.adventure;

import com.tnc.tnc.alchemy.AlchemyContent;
import com.tnc.tnc.journey.CommissionBoardBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;

final class TavernCommissionWall {
    // Face the gallery. X=434 is the right edge of the wall as viewed by players.
    static final BlockPos LOCAL_CENTER = new BlockPos(436, 91, 293);
    static final BlockPos PREVIOUS_CENTER = new BlockPos(432, 91, 293);
    static final Direction FACING = Direction.NORTH;
    static final String PREVIOUS_INSTALL = "CommissionWallV3";
    static final String INSTALLED = "CommissionWallV4";

    private TavernCommissionWall() {}

    record Panel(BlockPos pos, int number) {
        BlockState state() {
            return AlchemyContent.BOARD.defaultBlockState()
                    .setValue(CommissionBoardBlock.FACING, FACING)
                    .setValue(CommissionBoardBlock.PANEL, number);
        }
    }

    static List<Panel> panels(BlockPos center) {
        var panels = new ArrayList<Panel>(12);
        var right = FACING.getCounterClockWise();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 5; column++) {
                if (row == 0 && column != 0 && column != 4) continue;
                var position = center.relative(right, column-2).offset(0, row-1, 0);
                panels.add(new Panel(position, 1+row*5+column));
            }
        }
        return panels;
    }

    static boolean place(ServerLevel level, BlockPos origin, boolean previousInstalled) {
        var panels = panels(origin.offset(LOCAL_CENTER));
        var changes = new LinkedHashMap<BlockPos, BlockState>();
        var air = Blocks.AIR.defaultBlockState();
        if (previousInstalled) {
            for (var previous : panels(origin.offset(PREVIOUS_CENTER))) {
                if (!level.hasChunkAt(previous.pos())) return false;
                if (level.getBlockState(previous.pos()) == previous.state()) {
                    changes.put(previous.pos(), air);
                }
            }
        }

        // Remove the original tabletop, its accessories, and only the former chair steps.
        var flooring = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z = 290; z <= 293; z++) {
            for (int x = 435; x <= 438; x++) {
                var seat = origin.offset(x, 89, z);
                if (!level.hasChunkAt(seat)) return false;
                var state = level.getBlockState(seat);
                boolean chair = z == 290 || z == 293 || x == 435 || x == 438;
                if (chair && state.is(Blocks.SPRUCE_STAIRS)
                        && state.getValue(StairBlock.HALF) == Half.BOTTOM && state.getFluidState().isEmpty()) {
                    changes.put(seat, flooring);
                }
                if (z != 291 && z != 292) continue;
                var table = seat.above();
                state = level.getBlockState(table);
                boolean tabletop = x == 435
                        ? state.is(Blocks.SPRUCE_SLAB) && state.getValue(SlabBlock.TYPE) == SlabType.TOP
                        : state.is(Blocks.SPRUCE_STAIRS) && state.getValue(StairBlock.HALF) == Half.TOP;
                if (tabletop && state.getFluidState().isEmpty()) changes.put(table, air);
            }
        }
        var candle = origin.offset(437, 91, 291);
        var globe = origin.offset(438, 91, 291);
        if ("supplementaries:candle_holder".equals(blockId(level, candle))) changes.put(candle, air);
        if ("supplementaries:globe_sepia".equals(blockId(level, globe))) changes.put(globe, air);

        for (var panel : panels) {
            var pos = panel.pos();
            var access = pos.relative(FACING);
            if (!level.hasChunkAt(pos) || !level.hasChunkAt(access)) return false;
            var existing = changes.getOrDefault(pos, level.getBlockState(pos));
            if ((!existing.isAir() && existing != panel.state()) || !existing.getFluidState().isEmpty()) return false;
            if (panel.number() <= 5) {
                var floor = pos.below();
                var support = changes.getOrDefault(floor, level.getBlockState(floor));
                if (!support.isFaceSturdy(level, floor, Direction.UP)) return false;
            }
            var passage = changes.getOrDefault(access, level.getBlockState(access));
            if (!passage.getCollisionShape(level, access).isEmpty()) return false;
        }
        for (var panel : panels) changes.put(panel.pos(), panel.state());
        changes.forEach((pos, state) -> level.setBlock(pos, state, 3));
        return true;
    }

    private static String blockId(ServerLevel level, BlockPos pos) {
        return String.valueOf(ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock()));
    }
}
