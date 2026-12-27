package com.tnc.tnc.magic;

final class ChargeRules {
    static boolean near(boolean original,double squaredDistance) {
        return !original && squaredDistance<=64;
    }
    static float echo(float damage) { return damage*.30f; }
}
