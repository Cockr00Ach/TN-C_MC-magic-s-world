package com.tnc.tnc.world.yan;

public final class DuelRules {
    static final int[] RAYS={1,2,3,5};
    public static final int INTRO=80;
    public static final int SUMMON_START=8, SUMMON_INTERVAL=22, ORBIT_START=120, CONVERGE_START=200;
    public static final int MERGE_HIT=247, DROP=283, LAND=314, MERGE_DONE=338, VANISH=276, HOLD=12, RELEASE=132, BREAK=216, SHATTER=248, DEFEAT=321, CHANT=26, FIRE=46, TRAIL=15;
    public static final double HEIGHT=32;
    public static double elevation(double tick){
        double f=Math.max(0,Math.min(1,(tick-DROP)/(LAND-DROP)));
        return HEIGHT*(1-f*f);
    }
    static double pace(int beat){
        if(beat<=49)return 0;
        double t=Math.min(1,Math.min(beat-49,172-beat)/20.);
        return .057*t*t*(3-2*t);
    }
    static final int INITIAL_HP=120;
    static final int FUSION_HP=40;
    public static int summonTick(int index){
        return SUMMON_START+SUMMON_INTERVAL*index;
    }
    static final float DAMAGE_PER_CAST=10f;
    private static final int[] FLOORS={32,24,12,1};

    static float allowedDamage(float incoming,float budget){
        return incoming>0 ? Math.min(incoming,budget) : 0;
    }
    static int floor(int stage){return FLOORS[stage-2];}
    static float impact(int stage,float hp){return Math.max(floor(stage),hp-6);}
}
