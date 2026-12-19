package com.tnc.tnc.mount;

/** The server owns the clock. Only time remaining and the brake are sent to observers. */
public enum TrailAbility {
    RAINBOW("rainbow_unicorn", 32, 120),
    CRAG("mountain_goat", 44, 100),
    FROST("snow_wolf", 60, 140);

    public final String species;
    public final int duration;
    public final int cooldown;

    TrailAbility(String species, int duration, int cooldown) {
        this.species = species;
        this.duration = duration;
        this.cooldown = cooldown;
    }

    public boolean active(int remaining) {
        return remaining > cooldown - duration && remaining <= cooldown;
    }

    public int restore(int remaining) {
        // Relogging cannot start a boost without satisfying its terrain check.
        return Math.min(cooldown - duration, Math.max(0, remaining));
    }

    public float meter(int remaining) {
        return active(remaining) ? (remaining - cooldown + duration) / (float) duration
                : 1 - remaining / (float) (cooldown - duration);
    }

    boolean available(boolean grounded, boolean immersed, boolean running, boolean icy) {
        return grounded && !immersed && switch (this) {
            case RAINBOW -> running;
            case CRAG -> true;
            case FROST -> icy;
        };
    }

    float movement(int remaining, int runTicks, boolean icy, boolean braking) {
        float speed = switch (this) {
            case RAINBOW -> MountMotion.unicornSpeedMultiplier(active(remaining) && runTicks > 0 ? 60 : runTicks);
            case CRAG -> 1.5f;
            case FROST -> active(remaining) && icy ? 2.04f : 1.7f;
        };
        return braking ? speed * .42f : speed;
    }

    float jump(int remaining, boolean clear) {
        return this == CRAG && active(remaining) && clear ? 1.18f : 1;
    }

    static final class Input {
        private int keys;
        private int timeout;
        private boolean pressed;

        void receive(int mask) {
            boolean down = (mask & VoyageMotion.ABILITY) != 0;
            if (down && (keys & VoyageMotion.ABILITY) == 0) pressed = true;
            keys = mask;
            timeout = 8;
        }

        boolean consumePress() {
            boolean result = pressed;
            pressed = false;
            return result;
        }

        boolean brake() {
            return (keys & VoyageMotion.DOWN) != 0;
        }

        void tick() {
            if (timeout > 0 && --timeout == 0) clear();
        }

        void clear() {
            keys = timeout = 0;
            pressed = false;
        }
    }
}
