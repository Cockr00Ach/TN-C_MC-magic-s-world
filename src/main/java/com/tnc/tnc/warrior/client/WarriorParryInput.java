package com.tnc.tnc.warrior.client;

/** One use-key press opens one parry, with release and focus-loss cleanup. */
public final class WarriorParryInput {
    public enum Action { NONE, RELEASE, KEEPALIVE }

    private boolean active;
    private boolean blocked;
    private long lastPulse;

    public boolean begin(long now) {
        if (active || blocked) return false;
        active = true;
        lastPulse = now;
        return true;
    }

    public boolean active() { return active; }
    public boolean blocked() { return blocked; }

    public boolean cancel(boolean down) {
        boolean wasActive = active;
        active = false;
        blocked = down;
        return wasActive;
    }

    public Action update(boolean down, boolean ready, long now) {
        if (!down) blocked = false;
        if (!active) return Action.NONE;
        if (!down || !ready) {
            cancel(down);
            return Action.RELEASE;
        }
        if (now - lastPulse >= 10) {
            lastPulse = now;
            return Action.KEEPALIVE;
        }
        return Action.NONE;
    }
}
