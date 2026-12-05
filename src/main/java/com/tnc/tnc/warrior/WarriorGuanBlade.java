package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Builder;

/** The crescent blade and long haft held by Guan Yu's moving right hand. */
final class WarriorGuanBlade {
    private static final int WOOD = 0x293C39;
    private static final int BRONZE = 0x94743C;
    private static final int GOLD = 0xCEAD69;
    private static final int STEEL = 0x849DA6;
    private static final int EDGE = 0xE5F0EE;
    private static final double OPACITY = .91;
    private static final double AXIS_X = .22;
    private static final double AXIS_Y = Math.sqrt(1 - AXIS_X * AXIS_X);

    private record P(double x, double y, double z) {}

    private WarriorGuanBlade() {}

    static void append(Builder b) {
        haft(b);
        blade(b);
        dragonCollar(b);
        tassel(b);
    }

    /** Local X spans the blade. Local Y follows the straight shaft through the fist. */
    private static P at(double x, double y, double z) {
        return new P(.95 + AXIS_Y * x + AXIS_X * y,
                2.20 - AXIS_X * x + AXIS_Y * y, .12 + z);
    }

    private static void haft(Builder b) {
        double[] stops = {-2.03, -1.86, -.82, -.22, .25, .82, 1.06};
        for (int i = 1; i < stops.length; i++) {
            cylinder(b, 0, stops[i - 1], stops[i], .043, .043, WOOD, 10);
        }
        cylinder(b, 0, -.36, .30, .049, .049, 0x344642, 10);
        cylinder(b, 0, -2.05, -1.88, .058, .052, BRONZE, 10);
        cylinder(b, 0, -2.22, -2.05, .008, .058, 0x8B9995, 10);
        for (double y : new double[]{-1.88, -.84, -.38, .31, .83}) {
            cylinder(b, 0, y, y + .035, .055, .055, BRONZE, 10);
        }
        for (int i = 0; i < 5; i++) {
            double y = -.32 + i * .12;
            line(b, .008, 0x6C7965, at(-.041, y, .023), at(.027, y + .065, .042), at(.044, y + .09, .003));
        }
        line(b, .009, 0x97A58B, at(-.035, -1.84, .026), at(-.035, -.87, .026));
        line(b, .009, GOLD, at(-.044, .86, .035), at(-.044, 1.11, .035));
    }

    private static void blade(Builder b) {
        // The back and the cutting edge are separate continuous profiles. Their
        // distance forms a broad lower belly that narrows into the rising point.
        double[] y = {1.05, 1.16, 1.29, 1.42, 1.55, 1.70, 1.85, 2.00, 2.15, 2.28, 2.39};
        double[] back = {-.045, -.075, -.105, -.108, -.085, -.042, .015, .083, .159, .235, .310};
        double[] cutting = {.105, .310, .465, .560, .610, .625, .610, .575, .520, .450, .378};
        P[][] front = new P[y.length][4];
        P[][] rear = new P[y.length][4];
        for (int i = 0; i < y.length; i++) {
            double width = cutting[i] - back[i];
            double thickness = .018 + .028 * Math.sin(Math.PI * i / y.length);
            double[] across = {back[i], back[i] + width * .40, cutting[i] - width * .20, cutting[i]};
            double[] depth = {.022, thickness, thickness * .53, .004};
            for (int strip = 0; strip < 4; strip++) {
                front[i][strip] = at(across[strip], y[i], depth[strip]);
                rear[i][strip] = at(across[strip], y[i], -depth[strip]);
            }
            if (i == 0) continue;
            for (int strip = 0; strip < 3; strip++) {
                int color = switch (strip) {
                    case 0 -> 0x425E68;
                    case 1 -> STEEL;
                    default -> 0xCFDDDC;
                };
                quad(b, color, front[i - 1][strip], front[i][strip], front[i][strip + 1], front[i - 1][strip + 1]);
                quad(b, strip == 0 ? 0x3D5660 : 0x7B959E,
                        rear[i - 1][strip + 1], rear[i][strip + 1], rear[i][strip], rear[i - 1][strip]);
            }
            quad(b, 0x304B55, front[i - 1][0], rear[i - 1][0], rear[i][0], front[i][0]);
        }
        P tip = at(.375, 2.49, 0);
        int last = y.length - 1;
        for (int strip = 0; strip < 3; strip++) {
            tri(b, strip == 2 ? EDGE : STEEL, front[last][strip], tip, front[last][strip + 1]);
            tri(b, 0x7D969E, rear[last][strip + 1], tip, rear[last][strip]);
        }
        tri(b, 0x3D5660, front[last][0], rear[last][0], tip);
        P[] keen = new P[y.length + 1];
        P[] spine = new P[y.length + 1];
        for (int i = 0; i < y.length; i++) {
            keen[i] = front[i][3];
            spine[i] = front[i][0];
        }
        keen[y.length] = tip;
        spine[y.length] = tip;
        line(b, .010, EDGE, keen);
        line(b, .008, 0x6F8A8D, spine);

        // The reverse hook is small and integral to the spine, below the broad belly.
        P hookRoot = at(-.095, 1.39, .018);
        P hookTip = at(-.295, 1.50, .009);
        P hookHeel = at(-.20, 1.29, .012);
        tri(b, 0x768F98, hookRoot, hookTip, hookHeel);
        tri(b, 0x4A636B, at(-.095, 1.39, -.018), at(-.20, 1.29, -.012), at(-.295, 1.50, -.009));
        line(b, .009, 0xB7C8C6, hookRoot, hookTip, hookHeel);
        // Sparse inlaid dragon scrolls sit within the blade's dark inner third.
        curve(b, .009, 0xC0AA71, at(.07, 1.38, .050), at(.02, 1.58, .054),
                at(.16, 1.72, .053), at(.32, 1.75, .043), at(.33, 1.88, .039));
        curve(b, .008, 0x9C905F, at(.13, 1.48, .050), at(.24, 1.56, .048),
                at(.15, 1.64, .052), at(.07, 1.59, .055));
        line(b, .009, GOLD, at(.31, 1.86, .043), at(.25, 1.92, .040), at(.29, 1.99, .038));
        line(b, .008, 0xA28D59, at(.30, 1.88, .045), at(.38, 1.95, .034));
    }

    private static void dragonCollar(Builder b) {
        cylinder(b, 0, .89, 1.13, .062, .080, BRONZE, 10);
        cylinder(b, 0, .87, .91, .077, .077, GOLD, 10);
        // Front and back cheeks enclose the base of the steel blade.
        for (int side : new int[]{-1, 1}) {
            double z = side * .082;
            P crown = at(-.025, 1.14, z), brow = at(.13, 1.17, z * 1.12);
            P snout = at(.20, 1.05, z * .83), jaw = at(.13, .97, z * .94);
            P throat = at(-.09, 1.015, z * .76);
            tri(b, 0xA08548, crown, brow, throat);
            tri(b, BRONZE, brow, snout, throat);
            tri(b, 0x685B35, snout, jaw, throat);
            line(b, .010, GOLD, crown, brow, snout);
            line(b, .008, 0x293E35, at(.09, 1.105, z * 1.16), at(.137, 1.10, z * 1.08));
            curve(b, .009, GOLD, jaw, at(.18, .985, z * .98), at(.23, 1.015, z * .82));
        }
        tri(b, GOLD, at(-.06, 1.11, -.04), at(-.16, 1.235, 0), at(-.075, 1.16, .04));
        line(b, .010, GOLD, at(-.05, 1.09, -.07), at(-.17, 1.18, -.10), at(-.19, 1.29, -.08));
    }

    private static void tassel(Builder b) {
        P knot = at(.05, .91, -.04);
        tri(b, 0x8E302C, knot, at(.18, .69, -.07), at(.28, .47, -.03));
        tri(b, 0xB34637, knot, at(.31, .66, -.08), at(.48, .56, -.10));
        curve(b, .010, 0xC95D48, knot, at(.18, .77, -.04), at(.35, .66, -.06), at(.48, .56, -.10));
    }

    private static void cylinder(Builder b, double x, double low, double high,
                                 double lowerRadius, double upperRadius, int color, int sides) {
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides, c = 2 * Math.PI * (i + 1) / sides;
            quad(b, color, at(x + lowerRadius * Math.cos(a), low, lowerRadius * Math.sin(a)),
                    at(x + upperRadius * Math.cos(a), high, upperRadius * Math.sin(a)),
                    at(x + upperRadius * Math.cos(c), high, upperRadius * Math.sin(c)),
                    at(x + lowerRadius * Math.cos(c), low, lowerRadius * Math.sin(c)));
        }
    }

    private static void tri(Builder b, int color, P a, P c, P d) {
        b.plate(1, color, OPACITY, a.x, a.y, a.z, c.x, c.y, c.z, d.x, d.y, d.z);
    }

    private static void quad(Builder b, int color, P a, P c, P d, P e) {
        b.plate(1, color, OPACITY, a.x, a.y, a.z, c.x, c.y, c.z, d.x, d.y, d.z, e.x, e.y, e.z);
    }

    private static double[] coordinates(P[] points) {
        double[] values = new double[points.length * 3];
        for (int i = 0; i < points.length; i++) {
            values[3 * i] = points[i].x;
            values[3 * i + 1] = points[i].y;
            values[3 * i + 2] = points[i].z;
        }
        return values;
    }

    private static void line(Builder b, double width, int color, P... points) {
        b.path(1, width, color, coordinates(points));
    }

    private static void curve(Builder b, double width, int color, P... points) {
        b.curve(1, width, color, coordinates(points));
    }
}
