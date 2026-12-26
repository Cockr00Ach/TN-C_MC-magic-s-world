package com.tnc.tnc.warrior.client;

import static java.lang.Math.*;

/** Positions relative to the caster in blocks. Positive depth faces the player. */
record WarriorCinematicShot(double side,double height,double depth,double aimHeight,double aimDepth,
                            float roll,float fov) {
    private static double smooth(double age,double start,double end){
        double t=max(0,min(1,(age-start)/(end-start)));
        return t*t*(3-2*t);
    }
    static WarriorCinematicShot at(double age,boolean heavy) {
        double reveal=smooth(age,3,30), orbit=smooth(age,10,67), pull=smooth(age,58,88);
        double windup=smooth(age,69,81), hit=smooth(age,82,86), release=smooth(age,86,96);
        double quake=age<86?0:sin((age-86)*2.1)*exp(-(age-86)*.35);
        double angle=.16+orbit*(heavy?2.25:2.56)+.24*pull;
        double radius=1.18+3.45*reveal+2.25*pull+.9*hit;
        double height=1.12-.42*reveal+1.6*orbit+pull*(heavy?3.8:.5)+quake*.13;
        double aimHeight=1.58-.34*reveal+orbit*(heavy?1:1.88)+windup*.94-hit*(heavy?1.75:.32);
        double tilt=-11*sin(orbit*PI)+6*(windup-hit)+3.5*quake;
        return new WarriorCinematicShot(radius*sin(angle),height,radius*cos(angle),
                aimHeight,.22+orbit*3.2+pull*1.4,(float)tilt,
                (float)(39+28*reveal+4*orbit-9*windup+22*hit-14*release));
    }
}
