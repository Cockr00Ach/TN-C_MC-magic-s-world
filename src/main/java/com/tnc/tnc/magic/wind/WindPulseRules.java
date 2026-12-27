package com.tnc.tnc.magic.wind;

final class WindPulseRules {
    static final int ORB=160, FIELD=120, COOLDOWN=20;
    static boolean proc(float roll){return roll<.12f;}
    static boolean inside(double horizontalSquared,double height,boolean field){
        return Math.abs(height)<=(field?5:3) && horizontalSquared<=(field?64:9);
    }
    static boolean pull(double horizontalSquared){
        return horizontalSquared>.16 && horizontalSquared<=16;
    }
    static float amplify(float damage){return damage*1.30f;}
}
