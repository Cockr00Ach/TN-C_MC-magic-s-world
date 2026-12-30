package com.tnc.tnc.warrior.client;

/** Latch only the physical combo bindings, across a camera/weapon change or a sub-tick tap. */
final class WarriorComboGuard {
    private int held, queued;

    int event(boolean left, boolean right, boolean press, boolean release, boolean reserved) {
        int mask=(left?1:0)|(right?2:0);
        if(press) held=(held & ~mask) | (reserved ? mask : 0);
        int owned=mask & (reserved ? 3 : held);
        queued |= owned;
        if(release) held &= ~mask;
        return owned;
    }

    int beforeVanilla(boolean reserved) {
        int mask=reserved ? 3 : held | queued;
        queued=0;
        return mask;
    }

    void clear() { held=queued=0; }
}
