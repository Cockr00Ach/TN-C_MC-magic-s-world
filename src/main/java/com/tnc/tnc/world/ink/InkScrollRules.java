package com.tnc.tnc.world.ink;

import net.minecraft.world.phys.Vec3;

/** One definition for the painted warning, its safe islands and the server hit test. */
public final class InkScrollRules {
    public static final int LIMIT=100, WARNING=64, AFTER=16, FINALE=170;
    public static final double RADIUS=14, ISLAND=3.25;
    private InkScrollRules(){}
    public static int transition(int phase){return phase==3?100:72;}
    public static int stain(int old,float damage){
        return Math.min(LIMIT,old+Math.min(40,16+(int)Math.ceil(damage*.7)));
    }
    public static Vec3 island(int phase,int i){
        double a=phase*.81+i*Math.PI*2/3;
        return new Vec3(7*Math.cos(a),0,7*Math.sin(a));
    }
    public static boolean exposed(int phase,double x,double z){
        if(x*x+z*z>RADIUS*RADIUS)return false;
        for(int i=0;i<3;i++){
            Vec3 p=island(phase,i);
            if((x-p.x)*(x-p.x)+(z-p.z)*(z-p.z)<=ISLAND*ISLAND)return false;
        }
        return true;
    }
    public static float ease(double t){
        t=Math.min(1,Math.max(0,t));return (float)(t*t*(3-2*t));
    }
    public static float paper(double distance,int phase){
        float near=phase==0?.22F:.085F,far=phase==1?.52F:phase==2?.82F:1F;
        return near+(far-near)*ease((distance-7)/49);
    }
}
