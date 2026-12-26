package com.tnc.tnc.magic.fire;

public final class TitanTiming {
    private TitanTiming(){}
    public static final int GIANT_PULL=60, GIANT_GRAB=69, GIANT_BREATH=103, GIANT_END=165;
    public static final float SCALE=3F;
    public static final double HEIGHT=5.4*SCALE;
    public static double grip(double t){return SCALE*(1.45+3.95*lift(t));}
    private static double pulse(double t,double at,double length){
        double f=(t-at)/length;
        return f<0||f>=1?0:(1-f)*(1-f);
    }
    public static double shake(double age,double distance){
        if(age<8||age>=GIANT_GRAB||distance>=64)return 0;
        double f=(age-8)/(GIANT_GRAB-8);
        double strength=.24*Math.sin(f*Math.PI)+1.13*pulse(age,25,12)
            +1.52*pulse(age,43,13)+2.05*pulse(age,56,13);
        return strength*Math.min(1,(64-distance)/44);
    }
    public static double lift(double t){
        double f=Math.max(0,Math.min(1,(t-GIANT_GRAB)/23));
        return f*f*(3-2*f);
    }
}
