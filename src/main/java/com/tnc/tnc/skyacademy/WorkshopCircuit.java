package com.tnc.tnc.skyacademy;

import com.tnc.tnc.life.routes.RouteKind;
import com.tnc.tnc.life.routes.RouteConnections;
import com.tnc.tnc.life.routes.RouteNodeBlock;
import com.tnc.tnc.life.routes.RouteNodeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Coordinates shared by the installed circuit and the diagnostic effect. */
public final class WorkshopCircuit {
    static final String BUILT = "AcademyLampRow";
    private static final List<Integer> BRANCHES = List.of(4,6,8);

    private WorkshopCircuit() {}

    public record Cell(BlockPos offset, RouteKind kind) {}
    private static final List<Cell> CELLS = layout();

    private static List<Cell> layout() {
        var cells = new ArrayList<Cell>();
        cells.add(new Cell(BlockPos.ZERO,RouteKind.POOL));
        for (int x=1;x<=8;x++) cells.add(new Cell(new BlockPos(x,0,0),BRANCHES.contains(x)?RouteKind.VALVE:RouteKind.WIRE));
        for (int x : BRANCHES) {
            cells.add(new Cell(new BlockPos(x,0,1),RouteKind.WIRE));
            cells.add(new Cell(new BlockPos(x,0,2),RouteKind.LAMP));
        }
        return List.copyOf(cells);
    }

    public static List<Cell> cells() { return CELLS; }

    public static int gap(ServerPlayer player) {
        return 2 + (player.getUUID().hashCode() & 1);
    }

    public static Vec3 lampRow(BlockPos base) {
        return Vec3.atCenterOf(base.offset(6,0,2));
    }

    static boolean contains(BlockPos base, BlockPos pos) {
        return CELLS.stream().anyMatch(cell -> base.offset(cell.offset()).equals(pos));
    }

    static boolean built(ServerPlayer p, BlockPos base) {
        return p.serverLevel().getBlockEntity(base) instanceof RouteNodeEntity source
                && p.getUUID().equals(source.owner) && source.getPersistentData().getBoolean(BUILT);
    }

    static int lit(ServerPlayer p, BlockPos base) {
        return Integer.bitCount(litMask(p,base));
    }

    static int litMask(ServerPlayer p, BlockPos base) {
        return lampMask(p,base,n -> n.getBlockState().getValue(RouteNodeBlock.LIT));
    }

    static int receivingMask(ServerPlayer player, BlockPos base) {
        return lampMask(player,base,n -> n.inRate>0);
    }

    private static int lampMask(ServerPlayer p, BlockPos base, java.util.function.Predicate<RouteNodeEntity> include) {
        var level=p.serverLevel();
        int mask=0;
        for (int index=0;index<BRANCHES.size();index++) {
            var pos=base.offset(BRANCHES.get(index),0,2);
            if (level.getBlockEntity(pos) instanceof RouteNodeEntity n && n.kind()==RouteKind.LAMP
                    && p.getUUID().equals(n.owner) && include.test(n)) mask|=1<<index;
        }
        return mask;
    }

    static boolean connected(ServerPlayer player, BlockPos base) {
        var level=player.serverLevel();
        if (!repaired(player,base)) return false;
        for (int x=0;x<8;x++) if (!RouteConnections.connects(level,base.east(x),base.east(x+1))) return false;
        for (int x:BRANCHES) {
            if (!RouteConnections.connects(level,base.offset(x,0,0),base.offset(x,0,1))
                    || !RouteConnections.connects(level,base.offset(x,0,1),base.offset(x,0,2))) return false;
        }
        return true;
    }

    static boolean repaired(ServerPlayer player, BlockPos base) {
        return player.serverLevel().getBlockEntity(base.east(gap(player))) instanceof RouteNodeEntity wire
                && wire.kind()==RouteKind.WIRE && player.getUUID().equals(wire.owner);
    }
}
