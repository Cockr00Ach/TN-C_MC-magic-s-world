package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorWeaponRanks.Branch;

/** Horizontal speeds are blocks per tick in the facing frame captured at takeoff. */
public enum WarriorFootwork {
    LUNGE(.94,0,0,4,0,0,0),
    PASS(.56,.30,0,5,.24,-.48,360),
    REVERSE(-.34,.21,0,6,.85,-.23,-360),
    WHIRL(.30,-.32,0,7,.36,.44,720),
    VAULT(.27,0,.76,11,.18,0,0),
    POUNCE(.39,.09,.58,9,.22,-.15,-360),
    CRUSH(.14,0,.80,12,.06,0,0),
    RAM(.67,0,0,5,.30,0,0),
    STRAFE(.12,.65,.18,5,0,0,0),
    BACKFLIP(-.33,0,.56,8,0,0,360),
    SKY_SHOT(-.08,-.15,.74,9,0,0,0);

    final double forward,side,rise,finishForward,finishSide;
    final int contact;
    public final int turn;
    WarriorFootwork(double f,double s,double y,int hit,double endF,double endS,int degrees){
        forward=f;side=s;rise=y;contact=hit;finishForward=endF;finishSide=endS;turn=degrees;
    }
    public boolean airborne(){return rise>.4;}
    public static WarriorFootwork of(Branch branch,int slot){
        if(branch==null || slot<3 || slot>6)return null;
        return switch(branch){
            case LONGSWORD -> switch(slot){case 3->WHIRL;case 4->REVERSE;case 5->POUNCE;default->PASS;};
            case GREATSWORD -> switch(slot){case 3->PASS;case 4->VAULT;case 5->RAM;default->CRUSH;};
            case HAMMER -> switch(slot){case 3->RAM;case 4->CRUSH;case 5->WHIRL;default->VAULT;};
            case SPEAR -> switch(slot){case 3,6->LUNGE;case 4->PASS;default->REVERSE;};
            case HALBERD -> switch(slot){case 3->VAULT;case 4->WHIRL;case 5->PASS;default->POUNCE;};
            case SCYTHE -> switch(slot){case 3->POUNCE;case 4->REVERSE;case 5->WHIRL;default->PASS;};
            case BOW -> switch(slot){case 3->STRAFE;case 5->SKY_SHOT;default->BACKFLIP;};
        };
    }
    public float rotation(float progress){
        float t=Math.max(0,Math.min(1,(progress-.06f)/.66f));
        return turn*t*t*(3-2*t);
    }
}
