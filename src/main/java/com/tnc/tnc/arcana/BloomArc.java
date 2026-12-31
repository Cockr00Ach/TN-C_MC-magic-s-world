package com.tnc.tnc.arcana;

import net.minecraft.world.phys.Vec3;

/** Both logical sides sample the same muzzle and constant-acceleration flight. */
public record BloomArc(Vec3 root,Vec3 target,boolean high) {
    public Vec3 pivot(){return root.add(0,13.5/16,0);}
    public double yaw(){Vec3 d=target.subtract(root);return Math.atan2(-d.x,-d.z);}
    public double pitch(){
        Vec3 d=target.subtract(pivot());
        return Math.atan2(d.y+d.horizontalDistance()*(high?1.65:.68),d.horizontalDistance());
    }
    public Vec3 axis(){
        double y=yaw(),a=pitch();
        return new Vec3(-Math.sin(y)*Math.cos(a),Math.sin(a),-Math.cos(y)*Math.cos(a));
    }
    public Vec3 muzzle(){return pivot().add(axis().scale(15./16));}
    public int duration(){return high?24:16;}
    public Vec3 at(double ticks){
        double u=Math.max(0,Math.min(1,ticks/duration()));
        Vec3 start=muzzle(),d=target.subtract(start);
        double lift=d.horizontalDistance()*Math.tan(pitch())-d.y;
        return start.lerp(target,u).add(0,lift*u*(1-u),0);
    }
}
