package com.tnc.tnc.boss.fire;

import com.tnc.tnc.magic.fire.TitanTiming;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** One timeline in server ticks, points in the spell rig's local coordinates (+Z forward). */
public final class FlameTitanMotion {
    private FlameTitanMotion() {}
    public static final int REST=0, RISE=1, GRAB=2, THROW=3, SLAM=4, VENTS=5;
    public static final int RELEASE=36, IMPACT=32, WARNING=26, SPACING=16;
    public static final int CATCH=28, BURN=CATCH+TitanTiming.GIANT_BREATH-TitanTiming.GIANT_GRAB;
    public static final double OFFSET=3.4, VENT_RADIUS=3.25, WAVE_HEIGHT=1.0;
    public static int duration(int move) {
        return switch(move) {
            case RISE -> 70;
            case GRAB -> 110;
            case THROW -> 54;
            case SLAM -> 80;
            case VENTS -> 77;
            default -> 0;
        };
    }
    public static double smooth(double t,double start,double length) {
        double f=max(0,min(1,(t-start)/length));
        return f*f*(3-2*f);
    }
    public static double pose(int move,double t) {
        if(move==RISE)return min(t,69);
        if(move!=GRAB)return 69;
        // Stop the jet before the hand opens again. Recovery is a separate blend.
        return max(60,TitanTiming.GIANT_GRAB+t-CATCH);
    }
    public static double lift(int move,double t) {
        return switch(move) {
            case THROW -> smooth(t,0,24)*(1-smooth(t,26,11));
            case SLAM -> smooth(t,0,24)*(1-smooth(t,24,8));
            case VENTS -> smooth(t,0,19)*(1-smooth(t,53,22));
            default -> 0;
        };
    }
    public static Vec3 hand(int move,double t,int side) {
        Vec3 planted=new Vec3(side*4.4,.66,1);
        if(move==RISE)return planted;
        if(move==GRAB && side<0) {
            double f=smooth(t,5,16)*(1-smooth(t,91,18));
            return planted.lerp(new Vec3(0,TitanTiming.grip(pose(move,t))/TitanTiming.SCALE-.43,-.51),f);
        }
        if(move==THROW && side>0) {
            Vec3 raised=planted.lerp(new Vec3(4.85,7.6,-3.8),smooth(t,0,25));
            return raised.lerp(new Vec3(2.6,4.9,2.8),smooth(t,26,10)).lerp(planted,smooth(t,36,17));
        }
        if(move==SLAM)return planted.lerp(new Vec3(side*3,7.8,-.7),lift(move,t));
        if(move==VENTS)return planted.lerp(new Vec3(side*5.1,4.15,-1.2),lift(move,t));
        return planted;
    }
    public static Vec3 world(Vec3 base,float yaw,Vec3 p) {
        return base.add(p.add(0,0,OFFSET).scale(TitanTiming.SCALE).yRot((float)-toRadians(yaw)));
    }
    public static Vec3 orb(double t) {
        return hand(THROW,t,1).add(0,.82,.38);
    }
    public static double radius(double t) { return 3+(t-IMPACT)*1.22; }
    public static boolean waveHits(double t,double distance,double feet) {
        return t>=IMPACT && t<duration(SLAM) && abs(distance-radius(t))<=1.1 && feet>=-1 && feet<WAVE_HEIGHT;
    }
    public static boolean ventHits(int age,double dx,double dy,double dz) {
        return age==WARNING && dx*dx+dz*dz<=VENT_RADIUS*VENT_RADIUS && dy>=-1 && dy<=13;
    }
}
