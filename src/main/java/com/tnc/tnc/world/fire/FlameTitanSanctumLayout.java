package com.tnc.tnc.world.fire;

import net.minecraft.core.BlockPos;

/** 火焰巨人独立竞技场的稳定坐标。 */
public final class FlameTitanSanctumLayout {
    public static final int FLOOR = 64;
    public static final BlockPos ARRIVAL = new BlockPos(0, FLOOR + 1, 30);
    public static final BlockPos BOSS = new BlockPos(0, FLOOR + 1, 0);
    public static final BlockPos ALTAR = new BlockPos(0, FLOOR + 1, 26);
    private FlameTitanSanctumLayout() {}
}
