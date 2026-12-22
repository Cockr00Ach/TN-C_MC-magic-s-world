package com.tnc.tnc.mount;

import java.util.EnumSet;
import static com.tnc.tnc.mount.VoyageMotion.Pose;
import static com.tnc.tnc.mount.VoyageMotion.Pose.*;

/** Server motion, save data and the rider HUD share these limits. */
enum VoyageKind {
    PTEROSAUR("wind_pterosaur", true, 210, 0, 40, EnumSet.of(REST, WALK, RUN, TAKEOFF, FLIGHT, GLIDE,
            BANK_LEFT, BANK_RIGHT, DIVE, TUCKED, PULL_UP, LAND)),
    DOLPHIN("surf_dolphin", false, 320, 36, 34, EnumSet.range(FLOAT, BEACHED)),
    GRIFFIN("golden_griffin", true, 240, 40, 48,
            EnumSet.of(IDLE, REST, WALK, RUN, TAKEOFF, FLIGHT, BANK_LEFT, BANK_RIGHT, GLIDE, POUNCE, LAND)),
    HUMMINGBIRD("jade_hummingbird", true, 800, 40, 30,
            EnumSet.of(REST, WALK, TAKEOFF, HOVER, REVERSE, BANK_LEFT, BANK_RIGHT, GLIDE, DART, LAND)),
    WHALE("tidesong_whale", false, 3200, 160, 56,
            EnumSet.of(FLOAT, SWIM, TURN_LEFT, TURN_RIGHT, DESCEND, ASCEND, BLOW, SONG, SOUND_DIVE)),
    CRAB("reef_crab", false, 210, 0, 50,
            EnumSet.of(IDLE, WALK, SIDESTEP, ATTACH, CLIMB, CREST, RELEASE));

    final String id;
    final boolean flyer;
    final int capacity, cooldown, health;
    final EnumSet<Pose> clips;

    VoyageKind(String id, boolean flyer, int capacity, int cooldown, int health, EnumSet<Pose> clips) {
        this.id = id;
        this.flyer = flyer;
        this.capacity = capacity;
        this.cooldown = cooldown;
        this.health = health;
        this.clips = clips;
    }

    int originalCapacity() {
        return switch (this) {
            case PTEROSAUR, CRAB -> 160;
            case DOLPHIN -> 240;
            case GRIFFIN -> 180;
            case HUMMINGBIRD -> 600;
            case WHALE -> 2400;
        };
    }

    static VoyageKind of(String id) {
        for (var kind : values()) if (kind.id.equals(id)) return kind;
        throw new IllegalArgumentException(id);
    }

    // 6 pose bits, 12 reserve bits, 2 combo bits, 8 cooldown bits, 1 mode bit.
    static int pack(Pose pose, int reserve, int streak, int cooldown, boolean mode) {
        return pose.ordinal() | reserve << 6 | streak << 18 | cooldown << 20 | (mode ? 1 << 28 : 0);
    }

    static int reserve(int state) { return (state >>> 6) & 4095; }
    static int streak(int state) { return (state >>> 18) & 3; }
    static int cooldown(int state) { return (state >>> 20) & 255; }
    static boolean mode(int state) { return (state & (1 << 28)) != 0; }
    static Pose pose(int state) { return Pose.values()[state & 63]; }
}
