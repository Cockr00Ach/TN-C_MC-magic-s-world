package com.tnc.tnc.warrior;

/** Absolute server tick deadlines. A free step never creates deferred cooldown. */
public final class WarriorDodge {
    public static final int COOLDOWN=40, FREE=140, IMMUNE=8;
    private long ready, freeUntil, immuneUntil, sprintFrom=-1;
    boolean begin(long now){
        if(cooldown(now)>0)return false;
        ready=free(now)>0?0:now+COOLDOWN;
        immuneUntil=now+IMMUNE;
        sprintFrom=now;
        return true;
    }
    boolean sprint(long now){
        if(sprintFrom<0 || now-sprintFrom<7 || now-sprintFrom>24)return false;
        sprintFrom=-1;
        return true;
    }
    void reset(){ready=freeUntil=immuneUntil=0;sprintFrom=-1;}
    void reward(long now){ready=0;freeUntil=now+FREE;}
    boolean immune(long now){return now<immuneUntil;}
    int cooldown(long now){return (int)Math.max(0,ready-now);}
    int free(long now){return (int)Math.max(0,freeUntil-now);}
}
