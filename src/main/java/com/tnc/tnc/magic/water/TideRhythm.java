package com.tnc.tnc.magic.water;
import static java.lang.Math.*;
public final class TideRhythm {
    public static final int VOLLEY=100, FRONT=22, RING=46, COLLISION=28;
    public static double ring(double age,double radius){
        return radius*min(1,max(0,age<18?age/18:age<28?1:(46-age)/18));
    }
    public static boolean ringHit(double age,double radius,double distance,double half){
        double x=ring(age-1,radius),y=ring(age,radius);
        return distance+half>=min(x,y)-.56 && distance-half<=max(x,y)+.16;
    }
    public static float yaw(float base,int i){
        return base+((i%10)*3%10)*36+(i/10)*13.75f;
    }
    public static float pitch(int i){
        return switch(i%20){
            case 4 -> -90; case 13,19 -> -61; case 1,7,10,16 -> -32;
            case 9,14 -> 16; default -> 0;
        };
    }
    public static double inward(double tick,double radius){
        return radius*.89*(1-min(1,max(0,(tick%32-5)/(COLLISION-5))));
    }
    private TideRhythm(){}
}
