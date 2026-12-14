package com.tnc.tnc.magic.water;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** All landings use the field clock, with a ten-tick offset from ordinary hail. */
public final class GlacierFall {
    public static final int PERIOD=40, CONTACT=30, COUNT=5;
    public static Vec3 site(int wave,int i,double field){
        double phase=wave*2.399963,angle=phase+i*PI*.5;
        double distance=field*(i==0?0:.55+.11*sin(wave*1.43+i));
        return new Vec3(cos(angle)*distance,0,sin(angle)*distance);
    }
    public static double size(int i){return i==0?4.25:2.85;}
    public static double reach(int i){return size(i)*1.57;}
    public static double fall(double tick){double u=max(0,min(1,(tick-5)/(CONTACT-5.)));return u*u;}
    private GlacierFall(){}
}
