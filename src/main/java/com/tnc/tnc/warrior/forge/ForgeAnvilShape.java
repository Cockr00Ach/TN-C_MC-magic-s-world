package com.tnc.tnc.warrior.forge;

import java.util.EnumMap;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ForgeAnvilShape {
    private static final EnumMap<Direction,VoxelShape> BASE = new EnumMap<>(Direction.class);
    static {
        for (var facing : Direction.Plane.HORIZONTAL) {
            // Stump, waist, flat work face, heel and horn of the OBJ, measured in block units.
            BASE.put(facing, Shapes.or(
                    box(facing,.04,0,.04,.96,.353,.96),
                    box(facing,.09,.335,.15,.91,.695,.85),
                    box(facing,-.035,.655,.15,.945,ForgeBilletSection.ANVIL_FACE,.85),
                    box(facing,-.175,.693,.22,.035,ForgeBilletSection.ANVIL_FACE,.78),
                    box(facing,.90,.665,.27,1.175,.790,.73)));
        }
    }

    // A continuous side prevents the stump and waist from acting as two walkable steps.
    static final VoxelShape COLLISION = Shapes.box(.04, 0, .04, .96, ForgeBilletSection.ANVIL_FACE, .96);

    static VoxelShape base(Direction facing) { return BASE.get(facing); }

    static VoxelShape withBillet(Direction facing, ForgeSession s) {
        var shape = base(facing);
        var a = ForgeBilletSection.at(s, 0);
        for (int i = 1; i < ForgeBilletSection.stationCount(); i++) {
            var b = ForgeBilletSection.at(s, ForgeBilletSection.station(i));
            var steel = box(facing, a.ridge().x(), ForgeBilletSection.ANVIL_TOP,
                    Math.min(a.far().z(), b.far().z()), b.ridge().x(),
                    ForgeBilletSection.ANVIL_TOP + Math.max(a.ridge().y(), b.ridge().y()),
                    Math.max(a.near().z(), b.near().z()));
            shape = Shapes.joinUnoptimized(shape, steel, BooleanOp.OR);
            a = b;
        }
        return shape.optimize();
    }

    private static VoxelShape box(Direction facing, double x, double y, double z, double X, double Y, double Z) {
        return switch (facing) {
            case EAST -> Shapes.box(1-Z,y,x,1-z,Y,X);
            case SOUTH -> Shapes.box(1-X,y,1-Z,1-x,Y,1-z);
            case WEST -> Shapes.box(z,y,1-X,Z,Y,1-x);
            default -> Shapes.box(x,y,z,X,Y,Z);
        };
    }
}
