package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import java.util.Locale;

/** All authored offsets use the horizontal origin of the settlement in Blockbench. */
public enum Tribe {
    WINDSTEP("逐风人马", -35, -30, 59, 19, 61, -9, -16),
    TIDEGLASS("潮汐人鱼", -29, -25, 59, 18, 48, 0, -11),
    HEARTWOOD("木精灵", -30, -24, 61, 29, 46, 0, -24);

    public final String id = name().toLowerCase(Locale.ROOT);
    public final String name;
    final int x0, z0, width, height, depth, entryX, entryZ;

    Tribe(String name, int x, int z, int width, int height, int depth, int ex, int ez) {
        this.name=name; x0=x; z0=z; this.width=width; this.height=height; this.depth=depth;
        entryX=ex; entryZ=ez;
    }

    BlockPos entrance(BlockPos c) { return c.offset(entryX, this==TIDEGLASS?2:1, entryZ); }
    public static Tribe parse(String id) {
        for (Tribe t : values()) if (t.id.equals(id)) return t;
        return null;
    }
}
