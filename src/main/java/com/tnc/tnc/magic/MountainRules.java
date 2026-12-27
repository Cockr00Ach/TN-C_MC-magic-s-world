package com.tnc.tnc.magic;

final class MountainRules {
    static float renew(float current,int armor,int soul) {
        if(soul<=0 || armor<=0)return current;
        return Math.max(current, Math.min(4f*(armor==5?8:armor),current+.5f+.5f*soul));
    }
    static float bonus(int armor,int soul,float maxHp,boolean boss) {
        float flat=1+armor+soul*.6f;
        float percent=maxHp*(armor*.003f+soul*.001f);
        return flat+Math.min(percent,boss?armor*.75f:armor*1.5f);
    }
    static float recovery(int armor,int soul) {
        return .5f+.5f*armor+.4f*soul;
    }
}
