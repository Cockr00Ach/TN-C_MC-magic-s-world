package com.tnc.tnc.warrior;

import static java.lang.Math.*;

/** Flight in caster-local coordinates. Range is the travel budget, including a return leg.
 * Both sides sample the same curve. The core RGB's spare byte is zero on legacy waves. */
public enum WarriorQiFlight {
    WAVE(0,0), JIAN(1,0),
    SPLIT_LEFT(2,-1), SPLIT_RIGHT(3,1),
    RETURN_LEFT(4,-1), RETURN_RIGHT(5,1),
    PIN_LEFT(6,-1), PIN_RIGHT(7,1),
    CROSS_LEFT(8,-1), CROSS_RIGHT(9,1),
    FEATHER_LEFT(10,-1), FEATHER_RIGHT(11,1);

    public record Offset(double side,double up,double forward) {}
    private static final WarriorQiFlight[] IDS = new WarriorQiFlight[256];
    private final int code;
    public final int hand;
    WarriorQiFlight(int code,int hand) { this.code=code; this.hand=hand; }
    static {
        for(var flight:values()) IDS[flight.code]=flight;
    }
    public int pack(int core) { return (code << 24) | (core & 0xffffff); }
    public static WarriorQiFlight unpack(int core) {
        var result=IDS[core >>> 24];
        return result==null?WAVE:result;
    }
    public boolean feather(){return this==FEATHER_LEFT || this==FEATHER_RIGHT;}
    public boolean returning(){return this==RETURN_LEFT || this==RETURN_RIGHT;}
    public Offset at(double travel,double range) {
        double d=max(0,min(travel,range)), t=d/range;
        double bloom=min(1,d/5);
        bloom=bloom*bloom*(3-2*bloom);
        return switch(this){
            case WAVE,JIAN -> new Offset(0,0,d);
            case SPLIT_LEFT,SPLIT_RIGHT -> {
                // Leave the central blade together, then unfold into opposing banks.
                double open=max(0,min(1,(d-1.1)/5));
                open=open*open*(3-2*open);
                yield new Offset(hand*open*(1.85+.65*t),open*(.4+hand*.32*cos(d*.42)),d);
            }
            case RETURN_LEFT,RETURN_RIGHT -> {
                // Two lobes, with the turnaround taking place away from the center line.
                double angle=PI*t;
                yield new Offset(hand*2.65*sin(angle)*(1-.68*cos(angle)),.68*sin(angle),
                        range*.5*(1-abs(2*t-1))*(1-.04*pow(sin(angle),12)));
            }
            case PIN_LEFT,PIN_RIGHT -> new Offset(hand*(.15+1.01*bloom),.28*bloom,d);
            case CROSS_LEFT,CROSS_RIGHT -> {
                double s=hand*sin(min(1,d/10)*1.5*PI);
                yield new Offset(1.92*s,.42*s,d);
            }
            case FEATHER_LEFT,FEATHER_RIGHT -> {
                double flare=min(1,range/10)*sin(PI*t);
                yield new Offset(hand*2.5*flare,1.47*flare,d);
            }
        };
    }
}
