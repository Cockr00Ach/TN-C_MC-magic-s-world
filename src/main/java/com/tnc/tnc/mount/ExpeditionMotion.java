package com.tnc.tnc.mount;

import static com.tnc.tnc.mount.VoyageKind.*;

/** Per-tick decisions independent of the world. The controller supplies only checked terrain. */
final class ExpeditionMotion extends VoyageMotion {
    static final int DART_TICKS = 8;
    private static final double DART_DISTANCE = 7.0;
    final VoyageKind kind;
    int windup, burst, hold, diveTicks, arcTick, arcDuration;
    boolean precise, latched, submerged, sounded, exhaled, onArc, spent, supported;
    double lateral, dartForward, dartSide, dartUp;

    ExpeditionMotion(VoyageKind kind) {
        super(kind.flyer);
        this.kind = kind;
        reserve = kind.capacity;
        pose = kind == CRAB ? Pose.IDLE : pose;
    }

    boolean pressed(int keys) { return held(keys, ABILITY) && !held(previousKeys, ABILITY); }
    private void finish(int keys) { previousKeys = keys; }
    private static int axis(int keys, int pos, int neg) {
        return (held(keys, pos) ? 1 : 0) - (held(keys, neg) ? 1 : 0);
    }
    private void recover(int amount) { reserve = Math.min(kind.capacity, reserve + amount); }
    private void spend(int amount) { reserve = Math.max(0, reserve - amount); }

    @Override void clearPilot() {
        super.clearPilot();
        arcTick = arcDuration = windup = hold = burst = diveTicks = transition = 0;
        precise = latched = submerged = onArc = sounded = exhaled = supported = false;
        lateral = speed = 0;
        vertical = Math.min(vertical, 0);
        // In flight the empty mount descends. Re-boarding cannot refresh its resource.
    }
    @Override void collision(boolean wall, boolean ceiling) {
        super.collision(wall, ceiling);
        if (wall || ceiling) {
            burst = 0;
            if (onArc || pose == Pose.DART) speed = lateral = vertical = 0;
            onArc = false;
            if (wall) lateral = 0;
        }
    }

    static int arcTicks(double distance) { return Math.min(24, 16 + (int)Math.round(.8 * distance)); }
    static double arcHeight(double rise, double t) {
        // The feet clear the near lip before the body passes over a raised ledge.
        return t * rise + 4 * t * (1 - t) * (1.18 + .38 * Math.abs(rise));
    }
    boolean canPounce(int keys) {
        return kind == GRIFFIN && pressed(keys) && reserve >= 30 && cooldown == 0 && !onArc;
    }
    void pounce(int duration) {
        spend(30);
        cooldown = kind.cooldown;
        arcTick = transition = windup = 0;
        arcDuration = duration;
        onArc = flying = true;
        speed = lateral = vertical = 0;
    }
    void griffin(int keys, boolean grounded, boolean pilot, boolean managed, boolean space, int bank) {
        finish(keys);
        if (onArc) {
            if (managed && pilot && arcTick < arcDuration) {
                arcTick++;
                pose = Pose.POUNCE;
                return;
            }
            onArc = false;
        }
        if (grounded && flying && vertical <= 0) {
            flying = false;
            transition = 14;
            vertical = 0;
        }
        boolean climb = held(keys, UP) && !held(keys, DOWN);
        int drive = pilot ? axis(keys, FORWARD, BACK) : 0;
        boolean forward = drive > 0;
        if (!flying) {
            if (grounded) recover(4);
            speed = approach(speed, forward ? .55 : drive < 0 ? -.23 : 0, .075);
            vertical = grounded ? -.08 : Math.max(-1.3, vertical - .08);
            windup = grounded && managed && pilot && climb && space && reserve >= 12 ? windup + 1 : 0;
            if (windup == 0) {
                pose = transition > 0 ? Pose.LAND : speed > .32 ? Pose.RUN :
                        Math.abs(speed) > .01 ? Pose.WALK : pilot ? Pose.IDLE : Pose.REST;
                if (transition > 0) transition--;
                return;
            }
            pose = Pose.TAKEOFF;
            if (windup <= 4) return;
            windup = 0;
            flying = true;
            transition = 8;
            vertical = .40;
        }
        if (!managed || !pilot || reserve == 0) {
            speed = approach(speed, pilot && forward ? .28 : 0, .065);
            vertical = approach(Math.min(0, vertical), -.22, .06);
            transition = 0;
            pose = Pose.GLIDE;
            return;
        }
        boolean rising = climb && reserve >= 2;
        spend(rising ? 2 : 1);
        speed = approach(speed, forward ? .70 : drive < 0 ? -.28 : 0, .08);
        vertical = approach(vertical, rising ? .5 : held(keys, DOWN) ? -.36 : 0, .10);
        pose = transition > 0 ? Pose.TAKEOFF : bank < 0 ? Pose.BANK_LEFT :
                bank > 0 ? Pose.BANK_RIGHT : Pose.FLIGHT;
        if (transition > 0) transition--;
    }

    void bird(int keys, boolean ground, boolean pilot, boolean allowed, boolean space) {
        int f = axis(keys, FORWARD, BACK), s = axis(keys, RIGHT, LEFT), u = axis(keys, UP, DOWN);
        if (ground && flying && vertical <= 0) {
            flying = false;
            transition = 6;
            burst = 0;
            vertical = 0;
        }
        if (!flying) {
            if (ground) recover(6);
            if (!pilot || !allowed || !space || u <= 0 || reserve < 12) {
                speed = approach(speed, .14 * f, .09);
                lateral = 0;
                vertical = ground ? -.08 : Math.max(-1.25, vertical - .08);
                pose = transition > 0 ? Pose.LAND : Math.abs(speed) > .01 ? Pose.WALK : Pose.REST;
                if (transition > 0) transition--;
                hold = 0;
                finish(keys);
                return;
            }
            flying = true;
            transition = 6;
        }
        double length = Math.sqrt(f*f + s*s + u*u);
        if (!pilot || !allowed || reserve <= 0 && burst == 0) {
            hold = burst = transition = 0;
            speed = approach(speed, .06 * f, .10);
            lateral = approach(lateral, .06 * s, .10);
            vertical = -.125;
            pose = Pose.GLIDE;
            finish(keys);
            return;
        }
        if (held(keys, ABILITY)) {
            if (hold < 7) hold++;
            if (hold == 6 && length > 0 && reserve >= 48 && cooldown == 0) {
                burst = DART_TICKS;
                cooldown = kind.cooldown;
                spend(48);
                double step = DART_DISTANCE / DART_TICKS / length;
                dartForward = step * f;
                dartSide = step * s;
                dartUp = step * u;
                transition = 0;
            }
        } else {
            if (hold > 0 && hold < 6 && burst == 0) precise = !precise;
            hold = 0;
        }
        finish(keys);
        if (burst > 0) {
            burst--;
            speed = dartForward;
            lateral = dartSide;
            vertical = dartUp;
            pose = Pose.DART;
            return;
        }
        if (pose == Pose.DART) speed = lateral = vertical = 0;
        spend(u > 0 ? 3 : length > 0 ? 2 : 1);
        double n = Math.max(1, length);
        double stop = precise ? .075 : .09;
        speed = approach(speed, f * (precise ? .15 : f > 0 ? .45 : .30) / n, stop);
        lateral = approach(lateral, s * (precise ? .15 : .35) / n, stop);
        vertical = approach(vertical, u * (precise ? .15 : .3) / n, stop);
        double magnitude = Math.sqrt(speed*speed + lateral*lateral + vertical*vertical);
        double scale = Math.max(1, magnitude / (precise ? .15 : .45));
        speed /= scale;
        vertical /= scale;
        lateral /= scale;
        pose = transition > 0 ? Pose.TAKEOFF : s < 0 ? Pose.BANK_LEFT :
                s > 0 ? Pose.BANK_RIGHT : f < 0 ? Pose.REVERSE : Pose.HOVER;
        if (transition > 0) transition--;
    }

    void whale(int keys, boolean wet, boolean vent, double depthError, boolean narrow, int bank) {
        boolean up = held(keys, UP), down = held(keys, DOWN) && !up;
        boolean forward = held(keys, FORWARD) && !held(keys, BACK);
        sounded = wet && pressed(keys) && cooldown == 0;
        exhaled = wet && vent && spent;
        finish(keys);
        if (vent) recover(20);
        else if (wet) spend(1);
        if (wet && !vent) spent = true;
        if (vent) spent = false;
        if (!wet) {
            submerged = false;
            diveTicks = timer = transition = 0;
            speed = approach(speed, 0, .07);
            vertical = Math.max(-1.2, vertical - .08);
            pose = Pose.FLOAT;
            return;
        }
        diveTicks = down ? Math.min(6, diveTicks + 1) : 0;
        if (vent && !down || up && depthError <= .04) submerged = false;
        boolean dive = !submerged && diveTicks >= 6;
        if (dive) submerged = true;
        if (sounded) {
            cooldown = kind.cooldown;
            timer = 48;
        }
        if (dive) transition = 34;
        if (exhaled) transition = 24;
        speed = approach(speed, !forward ? 0 : narrow ? .18 : submerged ? .45 : .55, .024);
        double target = submerged ? (down ? -.30 : up ? .25 : 0)
                : Math.max(-.15, Math.min(.25, depthError * .32));
        vertical = approach(vertical, target, .045);
        if (timer > 0) { pose = Pose.SONG; timer--; }
        else if (transition > 0) {
            pose = submerged ? Pose.SOUND_DIVE : Pose.BLOW;
            transition--;
        } else pose = submerged && down ? Pose.DESCEND : up && !vent ? Pose.ASCEND :
                bank < 0 ? Pose.TURN_LEFT : bank > 0 ? Pose.TURN_RIGHT :
                speed > .02 ? Pose.SWIM : Pose.FLOAT;
    }

    void crab(int keys, boolean wet, boolean floor, boolean wall, boolean canSlide, boolean canClimb) {
        boolean change = pressed(keys);
        finish(keys);
        int f = axis(keys, FORWARD, BACK), s = axis(keys, RIGHT, LEFT), u = axis(keys, UP, DOWN);
        boolean before = latched;
        latched = wet && wall && (change ? !latched : latched);
        if (latched != before) {
            transition = latched ? 10 : 12;
            pose = latched ? Pose.ATTACH : Pose.RELEASE;
        }
        supported = wet && (latched || floor);
        if (supported) recover(2);
        else if (wet) spend(1);
        if (latched) {
            speed = 0;
            lateral = canSlide ? s * .4 : 0;
            vertical = canClimb ? u * .2 : 0;
            if (transition == 0) pose = u > 0 && !canClimb ? Pose.CREST :
                    vertical != 0 ? Pose.CLIMB : lateral != 0 ? Pose.SIDESTEP : Pose.IDLE;
        } else {
            double n = f != 0 && s != 0 ? Math.sqrt(2) : 1;
            double grip = !wet ? .29 : floor ? 1 : .32;
            lateral = grip * s * .4 / n;
            speed = grip * f * .30 / n;
            vertical = floor ? -.08 : wet ? -.115 : Math.max(-1.25, vertical - .08);
            if (transition == 0) pose = s != 0 ? Pose.SIDESTEP : f != 0 ? Pose.WALK : Pose.IDLE;
        }
        if (transition > 0) transition--;
    }
}
