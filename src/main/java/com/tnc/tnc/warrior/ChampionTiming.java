package com.tnc.tnc.warrior;

/** Shared server-tick timing for duel tells and reactions. */
public final class ChampionTiming {
    private ChampionTiming(){}
    public static final int KNEEL=12, TAUNT=22;
    static final int BRACE_GAP=26, TAUNT_GAP=90;

    private static float ease(double x){
        x=Math.max(0,Math.min(1,x));
        return (float)(x*x*(3-2*x));
    }

    public static float flash(double remaining){
        return ease((10-remaining)/3)*ease(remaining/6);
    }

    public static float kneel(double age){
        return ease(age/2.5)*ease((KNEEL-age)/5);
    }

    public static float taunt(double age){
        return ease((age-3)/5)*ease((TAUNT-age)/5);
    }

    /** Return to the original grip before the strike. Keep the turns unwrapped. */
    public static float flourish(WarriorWeaponRanks.Branch branch,int wave,double progress){
        float t=ease((progress-.03)/.68);
        float hand=(wave&1)==0?-1:1;
        return switch(branch){
            case LONGSWORD -> 360*hand*(ease(2*t)-ease(2*t-1));
            case SPEAR -> 360*hand*t;
            case SCYTHE -> -360*t;
            case HALBERD -> 360*t;
            case BOW -> (float)(-38*Math.sin(Math.PI*t));
            case HAMMER -> (float)(52*hand*Math.sin(Math.PI*t));
            case GREATSWORD -> (float)(-68*hand*Math.sin(Math.PI*t));
        };
    }
}
