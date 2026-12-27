package com.tnc.tnc.magic;

final class MaulRules {
    static int step(int previous,long elapsed) {
        return elapsed>20 || previous<1 || previous>=3 ? 1 : previous+1;
    }
    static int delay(int step) {return step==3?16:step==2?11:10;}
    static float damage(int tier,int step) {
        return (4+2*tier)*(step==3?1.85f:step==2?1.25f:1f);
    }
}
