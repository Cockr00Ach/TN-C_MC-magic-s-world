package com.tnc.tnc.adventure;

import com.tnc.tnc.alchemy.AlchemyContent;
import com.tnc.tnc.journey.CommissionBoardBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

final class TavernCommissionWall {
    // The gallery across from Eileen. The papers face the open side of the room.
    static final BlockPos LOCAL_CENTER = new BlockPos(432, 91, 293);
    static final Direction FACING = Direction.NORTH;
    static final String INSTALLED = "CommissionWallV3";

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

    static boolean place(ServerLevel level, BlockPos center) {
        var panels = panels(center);
        for (var panel : panels) {
            var pos = panel.pos();
            if (!level.hasChunkAt(pos) || !level.hasChunkAt(pos.relative(FACING))) return false;
            var existing = level.getBlockState(pos);
            if ((!existing.isAir() && existing != panel.state()) || !level.getFluidState(pos).isEmpty()) return false;
            if (panel.number() <= 5) {
                var floor = pos.below();
                if (!level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)) return false;
            }
            var access = pos.relative(FACING);
            if (!level.getBlockState(access).getCollisionShape(level, access).isEmpty()) return false;
        }
        for (var panel : panels) {
            if (level.getBlockState(panel.pos()) != panel.state()
                    && !level.setBlock(panel.pos(), panel.state(), 3)) return false;
        }
        return true;
    }
}
