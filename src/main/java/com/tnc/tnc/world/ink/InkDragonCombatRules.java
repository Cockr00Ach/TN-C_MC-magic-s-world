package com.tnc.tnc.world.ink;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
public final class InkDragonCombatRules {
    public static final float BODY_SCALE=6;
    private InkDragonCombatRules(){}
    public static double segmentDistanceSquared(Vec3 point,Vec3 start,Vec3 end){Vec3 d=end.subtract(start);double t=d.lengthSqr()<1e-9?0:Math.max(0,Math.min(1,point.subtract(start).dot(d)/d.lengthSqr()));return point.distanceToSqr(start.add(d.scale(t)));}
    /** Long combat volume for the authored head-to-tail mesh, independent of culling. */
    public static AABB hitBounds(Vec3 origin,float yaw,boolean grounded){
        AABB body=grounded?InkDragonFlightRules.restingBounds(origin,yaw):InkDragonFlightRules.bounds(origin,yaw);
        return body.inflate(2.25,1.5,2.25);
    }
}
