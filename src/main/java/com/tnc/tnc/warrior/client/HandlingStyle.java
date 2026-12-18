package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorWeaponRanks.Branch;

/** Local palm space. Angles in degrees, positive reach extends away from the eye. */
enum HandlingStyle {
    JIAN(10, -26, 38, -18, 34, 22, -30,  8, -14),
    SABRE(11, 34, -46, 12, -28, -34, 40, 15, 18),
    RAPIER(8, -14, 15, -30, 12, 34, -14, 1, -6),
    GREAT(17, 48, 22, 26, 28, -12, -26, 18, -20),
    MAUL(16, 52, -24, 34, -12, 30, 22, 24, 12),
    LANCE(11, -38, 12, -32, 20, -8, -18, -5, -12),
    STAFF(12, 15, -54, -8, -32, 16, 48, 6, 25),
    HALBERD(14, -42, -32, 24, -38, -18, 24, 14, 20),
    HOOK(15, 25, 54, -12, 44, 14, -42, 9, -24),
    BOW(10, 18, -35, 8, -44, -16, -8, 12, 26);

    final int ticks;
    private final float drawPitch, drawRoll, showPitch, showRoll, flipPitch, flipRoll, runPitch, runRoll;

    HandlingStyle(int ticks,float dp,float dr,float sp,float sr,float fp,float fr,float rp,float rr) {
        this.ticks=ticks;
        drawPitch=dp; drawRoll=dr; showPitch=sp; showRoll=sr;
        flipPitch=fp; flipRoll=fr; runPitch=rp; runRoll=rr;
    }

    static HandlingStyle select(String id,Branch branch) {
        return switch(id) {
            case "star_rapier" -> RAPIER;
            case "ring_pommel_dao","willow_leaf_dao","frost_katana" -> SABRE;
            case "qimei_staff","monk_spade" -> STAFF;
            case "crescent_guandao" -> HALBERD;
            default -> switch(branch) {
                case LONGSWORD -> JIAN;
                case GREATSWORD -> GREAT;
                case HAMMER -> MAUL;
                case SPEAR -> LANCE;
                case HALBERD -> HALBERD;
                case SCYTHE -> HOOK;
                case BOW -> BOW;
            };
        };
    }

    record Frame(float pitch,float yaw,float roll,float lift,float reach,float inward,float brace) {
        static final Frame REST=new Frame(0,0,0,0,0,0,0);
        Frame blend(Frame b,float t) {
            return new Frame(pitch+(b.pitch-pitch)*t,yaw+(b.yaw-yaw)*t,roll+(b.roll-roll)*t,
                    lift+(b.lift-lift)*t,reach+(b.reach-reach)*t,inward+(b.inward-inward)*t,brace+(b.brace-brace)*t);
        }
    }

    private static float ease(float x) {
        x=Math.min(1,Math.max(0,x));
        return x*x*(3-2*x);
    }

    // Keep whole revolutions unwrapped until after interpolation.
    float spin(float recovery,int variant) {
        float u=ease((recovery-2)/(ticks+4));
        float direction=(variant&1)==0?1:-1;
        return switch(this) {
            case JIAN -> direction*360*(ease(u*2)-ease(2*u-1)
                    + ((variant&2)==0 ? 0 : ease((recovery-16)/8)));
            case SABRE -> -720*u-((variant&2)==0?0:360*ease((recovery-17)/8));
            case STAFF -> direction*720*u;
            case RAPIER -> direction*720*u;
            case LANCE -> direction*360*(ease((recovery-2)/13)-ease((recovery-15)/9));
            case HALBERD -> -direction*360*u;
            case GREAT, MAUL -> direction*360*ease((recovery-3)/(ticks+2));
            case HOOK -> -360*u+direction*360*ease((recovery-19)/9);
            default -> 0;
        };
    }

    Frame sample(float age,float idle,float recovery,float landing,float run,float brake,float stride,float breath) {
        float t=age/ticks;
        float draw=1-1.18f*ease(t/.64f)+.18f*ease((t-.64f)/.36f);
        float show=ease(idle/11)*(1-ease((idle-32)/11));
        float flip=show*ease((idle-15)/10);
        float face=show-flip;
        float release=recovery/(ticks*.8f);
        float settle=ease(release/.33f)*(1-ease((release-.33f)/.67f));
        float dip=ease(landing/2)*(1-ease((landing-2)/5));
        float thrust=this==LANCE || this==RAPIER ? 1:0;
        float weight=ticks/12f;
        float rock=weight*(dip+.55f*brake);
        float u=ease((recovery-2)/(ticks+4));
        float sweep=(float)Math.sin(2*Math.PI*u);
        float arc=(float)Math.sin(Math.PI*u);
        float circle=(float)Math.sin(4*Math.PI*u);
        // A short cross-body tuck, pause at the hip and return to guard.
        float tuck=this==SABRE || this==JIAN ?
                ease((recovery-ticks-4)/4)*(1-ease((recovery-ticks-11)/5)):0;
        float cut=switch(this) {
            case JIAN -> 26*circle;
            case RAPIER -> 10*sweep;
            case SABRE -> -32*sweep;
            case MAUL -> 22*arc;
            case GREAT -> -25*arc;
            case HALBERD, STAFF -> 30*sweep;
            case HOOK -> -21*arc;
            case LANCE -> 14*circle;
            case BOW -> -16*sweep;
        };
        return new Frame(.48f*cut+drawPitch*draw+showPitch*face+flipPitch*flip+runPitch*run
                        -flipPitch*.38f*settle+9*rock+1.1f*breath,
                cut-.36f*drawRoll*draw+(.45f*showRoll*face+.36f*flipRoll*flip)
                        +.28f*runRoll*settle+stride*2,
                -52*tuck+.6f*cut+drawRoll*draw+showRoll*face+flipRoll*flip+runRoll*run
                        -.32f*drawRoll*settle+stride*(2+run*4),
                -.075f*tuck+.043f*sweep-.13f*draw+.084f*show-.034f*run-.057f*rock+.008f*stride+.005f*breath+.024f*settle,
                .085f*arc-.045f*draw+.14f*thrust*face-.035f*flip+.06f*brake+.035f*settle,
                .21f*tuck+.065f*arc-.08f*draw+.12f*show+.055f*run+.012f*stride+.03f*settle,
                rock+.45f*run+.32f*settle);
    }
}
