package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WarriorSpiritFlight {
    private WarriorSpiritFlight() {}

    static final int COOLDOWN_TICKS = 10 * 20;
    private static final String READY_AT = "TncComboSpiritReadyAt";

    static boolean ready(net.minecraft.nbt.CompoundTag data, long now) {
        return now >= data.getLong(READY_AT);
    }

    static void started(net.minecraft.nbt.CompoundTag data, long now) {
        data.putLong(READY_AT, now + COOLDOWN_TICKS);
    }

    static final int WINDUP = 16, LIFE = 36;

    // Map the physical flight to the original pose keys, including the release and fade.
    public static double poseTime(double age) {
        return age <= WINDUP ? age * 12 / WINDUP : 12 + (age-WINDUP)*13/(LIFE-WINDUP);
    }

    static Vec3 path(Motif kind, Vec3 aim, double age) {
        Vec3 flat = aim.multiply(1,0,1).normalize();
        if (flat.lengthSqr() < .01) flat = new Vec3(0,0,1);
        Vec3 side = new Vec3(flat.z,0,-flat.x);
        if (age < WINDUP) {
            double t = age / WINDUP;
            if(t>.75){
                double last=(t-.75)*4;
                t=.75+.25*(last+last*last*(1-last));
            }
            if (kind == Motif.DRAGON) {
                double a = 2*Math.PI*t;
                return flat.scale(1.65*Math.cos(a)).add(side.scale(1.65*Math.sin(a)))
                        .add(0,.44*Math.sin(a),0);
            }
            double rise = Math.sin(Math.PI*t);
            return flat.scale(.65).add(side.scale(rise * (kind == Motif.FOX ? -1.8 : 1.1)))
                    .add(0,rise*(kind == Motif.CRANE || kind == Motif.LUNA ? 1.25 : .34),0);
        }
        double u = (age-WINDUP)/(LIFE-WINDUP);
        // Gather momentum on release, coast through the target, then ease out.
        u -= .115*Math.sin(2*Math.PI*u);
        double range = switch(kind) {
            case DRAGON -> 15;
            case TORTOISE -> 7;
            default -> 11;
        };
        double arc = Math.sin(Math.PI*u);
        double sway = switch (kind) {
            case FOX, LUNA -> 1.34*Math.sin(2*Math.PI*u);
            case MANTIS -> -.95*arc;
            default -> 0;
        };
        double hop = switch (kind) {
            case STAG, TIGER -> .97*arc;
            case CRANE, LUNA -> .62*arc;
            default -> 0;
        };
        return path(kind, aim, 0).add(aim.scale(range*u)).add(side.scale(sway)).add(0,hop,0);
    }

    static boolean intersects(AABB box, Vec3 a, Vec3 b) {
        return box.contains(a) || box.contains(b) || box.clip(a,b).isPresent();
    }
}
