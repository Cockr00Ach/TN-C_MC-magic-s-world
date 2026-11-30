package com.tnc.tnc.warrior.forge;

/** Material strength and operation tolerance are independent from earned craft quality. */
public enum ForgeMaterial {
    BASE("基础铁坯", 0, 1, 9, 4, 12),
    SPIRIT("灵纹铁", .12, 1.20, 13, 3, 8),
    RADIANT("曜纹复合坯", .25, 1.40, 16, 2, 6);

    public final String title;
    public final double attack, durability;
    public final int heavyTicks, rhythmTolerance, quenchTolerance;

    ForgeMaterial(String title, double attack, double durability, int heavyTicks, int rhythmTolerance, int quenchTolerance) {
        this.title = title; this.attack = attack; this.durability = durability;
        this.heavyTicks = heavyTicks; this.rhythmTolerance = rhythmTolerance; this.quenchTolerance = quenchTolerance;
    }

    /** Missing, old or unrecognised material data always means the unchanged base tier. */
    public static ForgeMaterial load(String name) {
        try { return valueOf(name); } catch (IllegalArgumentException | NullPointerException ignored) { return BASE; }
    }
}
