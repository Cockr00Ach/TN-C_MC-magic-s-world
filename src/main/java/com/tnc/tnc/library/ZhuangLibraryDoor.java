package com.tnc.tnc.library;

import com.tnc.tnc.world.SkyIslandSavedData;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/** The south-facing, six-bay shelf wall in the original island library. */
public final class ZhuangLibraryDoor {
    private ZhuangLibraryDoor() {}

    public static BlockPos firstShelf(ServerLevel level) {
        BlockPos center = SkyIslandSavedData.get(level).anchorPos("CENTER");
        return center == null ? null : center.offset(124, 54, -95);
    }

    public static boolean matches(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || !level.getBlockState(pos).is(Blocks.BOOKSHELF)
                || server != SkyIslandWorlds.island(server.getServer())) return false;
        BlockPos first = firstShelf(server);
        if (first == null || pos.getZ() != first.getZ()) return false;
        int bay = pos.getX() - first.getX();
        int row = pos.getY() - first.getY();
        return bay >= 0 && bay < 6 && row >= 0 && row < 5;
    }

    public static String directions(ServerLevel level) {
        BlockPos first = firstShelf(level);
        String where = "天空岛图书馆，庄鹊让身后的书墙";
        return first == null ? where : where + "（" + (first.getX() + 2) + "，"
                + (first.getY() + 1) + "，" + first.getZ() + "）";
    }
}
