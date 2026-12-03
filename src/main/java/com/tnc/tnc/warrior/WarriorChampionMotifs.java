package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;

/** The synchronized strike cue, rather than a client timer, owns a master's contour. */
public final class WarriorChampionMotifs {
    private WarriorChampionMotifs() {}

    public static Motif select(WeaponChampion style, WeaponChampionCue cue) {
        return style == null ? null : select(style.branch(), style.weapon, cue);
    }

    public static Motif select(WarriorWeaponRanks.Branch branch, String weapon, WeaponChampionCue cue) {
        if (branch == null || weapon == null || cue == null || cue.strike() == null) return null;
        var strike = cue.strike();
        if (strike == WeaponChampion.Strike.SWORD_GUARD) return null;
        if (strike != WeaponChampion.Strike.COMBO_FINISH) {
            // Basic beats in a weapon chain keep only the existing blade trails.
            if (cue.animation() != null || !strike.isUltimate() && cue.wavesLeft() != 1) return null;
        }
        if ("crescent_guandao".equals(weapon)) return Motif.GUAN_YU;
        if ("red_tassel_spear".equals(weapon)) return Motif.CRANE;
        if ("dragon_sword".equals(weapon)) return Motif.DRAGON;
        return switch (branch) {
            case LONGSWORD -> Motif.CRANE;
            case GREATSWORD, SPEAR, HALBERD -> Motif.DRAGON;
            case HAMMER -> Motif.TORTOISE;
            case SCYTHE -> Motif.MANTIS;
            case BOW -> Motif.FALCON;
        };
    }

    public static boolean visible(WeaponChampionCue cue, double now, boolean alive, int pose) {
        return cue != null && cue.ticks() > 0 && alive && pose != 3
                && now >= cue.start() && now < cue.start() + cue.ticks();
    }

    public static float opacity(double progress, boolean impact) {
        if (progress < 0 || progress >= 1) return 0;
        return impact ? (float) (.72 * WarriorLineMotifs.smooth((1 - progress) / .8))
                : (float) (.52 * WarriorLineMotifs.smooth(progress / .35));
    }

    public static double motion(double progress, boolean impact) {
        return impact ? .58 + .42 * progress : .58 * progress;
    }
}
