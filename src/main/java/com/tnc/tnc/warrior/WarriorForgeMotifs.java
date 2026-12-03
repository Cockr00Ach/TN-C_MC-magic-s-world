package com.tnc.tnc.warrior;

/** Open spatial contours for hammer, bow and scythe finishers, facing local positive Z. */
public final class WarriorForgeMotifs {
    private static final int BRONZE = 0xD8B478;
    private static final int PALE_BRONZE = 0xFFF0C2;
    private static final int BLUE_GREY = 0x92BBD0;
    private static final int PALE_BLUE = 0xD9F1EE;
    private static final int MANTIS_JADE = 0x91C99F;
    private static final int PALE_JADE = 0xE0F2CA;

    private WarriorForgeMotifs() {}

    public static WarriorLineMotifs.Model tortoise() {
        var b = new WarriorLineMotifs.Builder();
        // Group 0 is the low, weight-bearing shell and all four feet. The rim is
        // separated vertically from the arched crown, rather than a ground decal.
        b.curve(0, .029, BRONZE,
                0, .49, 1.04, -.78, .49, .80, -1.10, .50, -.03,
                -.76, .48, -.99, 0, .47, -1.30, .76, .48, -.99,
                1.10, .50, -.03, .78, .49, .80, 0, .49, 1.04);
        b.curve(0, .023, PALE_BRONZE,
                0, .67, 1.02, -.72, .72, .76, -1.03, .72, -.07,
                -.69, .69, -.97, 0, .63, -1.24, .69, .69, -.97,
                1.03, .72, -.07, .72, .72, .76, 0, .67, 1.02);
        b.curve(0, .024, BRONZE,
                0, .65, -1.23, 0, 1.22, -.80, 0, 1.48, -.16,
                0, 1.25, .53, 0, .67, 1.03);
        for (int side : new int[]{-1, 1}) {
            b.curve(0, .020, BRONZE,
                    side * .30, .65, -1.17, side * .63, 1.10, -.70,
                    side * .76, 1.21, -.16, side * .62, 1.06, .49,
                    side * .29, .66, .97);
            b.curve(0, .013, PALE_BRONZE,
                    side * .18, .47, -1.24, side * .89, .39, -.75,
                    side * 1.09, .39, .12, side * .68, .39, .88, 0, .40, 1.03);
        }
        // Broad cross ribs show the crown's volume from side views, while the
        // central six-sided plates retain the angular forged-metal vocabulary.
        for (double[] rib : new double[][]{
                {-.78, -.85, .64, 1.17}, {-1.03, -.18, .72, 1.48}, {-.83, .54, .70, 1.24}}) {
            double x = Math.abs(rib[0]), z = rib[1], rimY = rib[2], topY = rib[3];
            b.curve(0, .016, PALE_BRONZE,
                    -x, rimY, z, -x * .59, topY - .08, z,
                    0, topY, z, x * .59, topY - .08, z, x, rimY, z);
        }
        b.path(0, .019, PALE_BRONZE,
                -.31, 1.39, -.47, -.32, 1.38, .13, 0, 1.46, .35,
                .32, 1.38, .13, .31, 1.39, -.47, 0, 1.36, -.72, -.31, 1.39, -.47);
        for (int side : new int[]{-1, 1}) {
            b.path(0, .013, BRONZE,
                    side * .32, 1.38, .13, side * .71, 1.19, .22,
                    side * .76, .99, .60, side * .43, 1.10, .76,
                    0, 1.46, .35);
            b.path(0, .013, BRONZE,
                    side * .31, 1.39, -.47, side * .66, 1.16, -.66,
                    side * .55, .97, -.94, 0, 1.36, -.72);
        }

        // The forward and rear feet support the shell at different depths.
        for (int side : new int[]{-1, 1}) {
            tortoiseFoot(b, side, .62, .85);
            tortoiseFoot(b, side, -.75, -.87);
        }
        b.curve(0, .020, BRONZE,
                -.17, .47, -1.17, -.12, .30, -1.48, 0, .17, -1.75);
        b.curve(0, .015, PALE_BRONZE,
                .17, .47, -1.17, .13, .29, -1.47, 0, .17, -1.75);

        // Group 1 includes neck and head. A nod pivots around (0, .62, 1.0).
        b.curve(1, .026, BRONZE,
                -.24, .60, .85, -.22, .81, 1.14, -.25, .87, 1.44, -.23, .75, 1.77);
        b.curve(1, .026, BRONZE,
                .24, .60, .85, .22, .81, 1.14, .25, .87, 1.44, .23, .75, 1.77);
        b.curve(1, .020, PALE_BRONZE,
                -.23, .75, 1.77, 0, .76, 1.87, .23, .75, 1.77);
        b.curve(1, .020, BRONZE,
                -.19, .51, 1.01, -.22, .48, 1.46, 0, .47, 1.80,
                .22, .48, 1.46, .19, .51, 1.01);
        b.path(1, .017, PALE_BRONZE,
                -.23, .65, 1.77, 0, .60, 1.88, .23, .65, 1.77);
        b.path(1, .013, BRONZE, 0, .76, 1.87, 0, .60, 1.88, 0, .47, 1.80);
        for (int side : new int[]{-1, 1}) {
            b.path(1, .017, PALE_BRONZE,
                    side * .23, .81, 1.40, side * .30, .77, 1.53, side * .22, .73, 1.65);
            b.path(1, .012, PALE_BRONZE,
                    side * .255, .73, 1.50, side * .26, .69, 1.55, side * .235, .70, 1.59);
        }
        return b.build();
    }

    private static void tortoiseFoot(WarriorLineMotifs.Builder b, int side, double rootZ, double footZ) {
        b.curve(0, .025, BRONZE,
                side * .75, .52, rootZ, side * 1.13, .40, footZ,
                side * 1.37, .17, footZ + .09, side * 1.38, .09, footZ + .23);
        b.curve(0, .018, BRONZE,
                side * .69, .39, rootZ + .12, side * .99, .23, footZ + .20,
                side * 1.16, .10, footZ + .26, side * 1.38, .09, footZ + .23);
        for (int toe = 0; toe < 3; toe++) {
            double x = side * (1.13 + toe * .12);
            b.path(0, .012, PALE_BRONZE,
                    x, .14, footZ + .17, x + side * .035, .08, footZ + .36,
                    x + side * .075, .12, footZ + .40);
        }
    }

    public static WarriorLineMotifs.Model falcon() {
        var b = new WarriorLineMotifs.Builder();
        // Group 1 is the left swept wing, group 2 the right. Both rotate at
        // (0, 1.40, 0); the unequal depths preserve an open, spatial silhouette.
        falconWing(b, 1, -1, .05);
        falconWing(b, 2, 1, -.11);

        // Group 0 holds the compact chest, hooked beak, tail fan and talons.
        b.curve(0, .027, BLUE_GREY,
                -.20, 1.51, .11, -.34, 1.29, .18, -.24, .89, .10,
                0, .70, -.04, .24, .89, .10, .34, 1.29, .18, .20, 1.51, .11);
        b.curve(0, .019, BLUE_GREY,
                -.19, 1.46, -.19, -.22, 1.09, -.36, 0, .75, -.28,
                .22, 1.09, -.36, .19, 1.46, -.19);
        b.curve(0, .013, PALE_BLUE,
                0, 1.51, .25, 0, 1.25, .31, 0, .99, .22, 0, .73, -.03);
        for (int side : new int[]{-1, 1}) {
            b.curve(0, .012, PALE_BLUE,
                    side * .23, 1.31, .20, side * .13, 1.18, .28, 0, 1.14, .29);
            b.curve(0, .012, BLUE_GREY,
                    side * .21, 1.08, .17, side * .12, .96, .23, 0, .92, .17);
        }
        b.curve(0, .024, BLUE_GREY,
                -.20, 1.51, .11, -.24, 1.73, .31, -.20, 1.90, .47,
                0, 1.96, .52, .20, 1.90, .47, .24, 1.73, .31, .20, 1.51, .11);
        b.curve(0, .022, PALE_BLUE,
                -.20, 1.90, .47, -.15, 1.83, .65, 0, 1.80, .70,
                .15, 1.83, .65, .20, 1.90, .47);
        b.path(0, .020, PALE_BRONZE,
                0, 1.80, .70, .09, 1.71, .81, 0, 1.56, .84,
                -.09, 1.71, .81, 0, 1.80, .70);
        b.path(0, .012, PALE_BLUE, -.09, 1.71, .81, 0, 1.66, .79, .09, 1.71, .81);
        for (int side : new int[]{-1, 1}) {
            b.path(0, .017, PALE_BLUE,
                    side * .21, 1.85, .48, side * .18, 1.79, .63, side * .06, 1.77, .70);
            b.path(0, .012, PALE_BRONZE,
                    side * .155, 1.77, .62, side * .19, 1.735, .61, side * .14, 1.72, .64);
            // A dark facial stripe is suggested by its two pale boundaries.
            b.curve(0, .012, BLUE_GREY,
                    side * .15, 1.73, .63, side * .21, 1.57, .53, side * .10, 1.48, .38);
        }
        for (int feather = -2; feather <= 2; feather++) {
            double x = feather * .14;
            b.curve(0, .014, feather % 2 == 0 ? PALE_BLUE : BLUE_GREY,
                    feather * .065, .91, -.24, x * .85, .60, -.62,
                    x, .28 + Math.abs(feather) * .045, -1.04 + Math.abs(feather) * .06,
                    x + .055, .39, -.81);
        }
        for (int side : new int[]{-1, 1}) {
            b.path(0, .016, PALE_BRONZE,
                    side * .13, .83, .05, side * .18, .46, .09, side * .16, .18, .28);
            for (int toe = -1; toe <= 1; toe++) {
                b.curve(0, .012, PALE_BRONZE,
                        side * .16, .18, .28, side * .16 + toe * .085, .13, .43,
                        side * .16 + toe * .095, .08, .51, side * .16 + toe * .085, .17, .55);
            }
        }
        return b.build();
    }

    private static void falconWing(WarriorLineMotifs.Builder b, int group, int side, double depth) {
        b.curve(group, .028, BLUE_GREY,
                side * .16, 1.40, 0, side * .69, 1.83, -.14 + depth,
                side * 1.31, 2.20, -.35 + depth, side * 1.86, 2.46, -.63 + depth);
        b.curve(group, .020, BLUE_GREY,
                side * .17, 1.29, -.04, side * .55, 1.18, -.30 + depth,
                side * 1.12, 1.41, -.57 + depth, side * 1.60, 2.01, -.71 + depth);
        double[][] primaries = {
                {1.86, 2.46, -.63}, {1.83, 2.16, -.75}, {1.65, 1.86, -.80},
                {1.42, 1.61, -.75}, {1.14, 1.40, -.62}, {.85, 1.27, -.47}};
        for (int i = 0; i < primaries.length; i++) {
            var tip = primaries[i];
            double rootX = .35 + i * .055, rootY = 1.58 - i * .044;
            b.path(group, .013, i < 3 ? PALE_BLUE : BLUE_GREY,
                    side * rootX, rootY, -.10 + depth * .2,
                    side * (tip[0] * .76), 1.48 + (tip[1] - 1.48) * .64, tip[2] * .72 + depth,
                    side * tip[0], tip[1], tip[2] + depth,
                    side * (tip[0] - .16), tip[1] - .045, tip[2] + .065 + depth);
        }
        b.curve(group, .012, PALE_BLUE,
                side * .28, 1.48, -.05, side * .66, 1.70, -.22 + depth,
                side * 1.08, 1.86, -.43 + depth, side * 1.47, 2.09, -.56 + depth);
    }

    public static WarriorLineMotifs.Model mantis() {
        var b = new WarriorLineMotifs.Builder();
        // Group 0 is the long thorax and segmented abdomen. Every cross rib
        // arches over the back, leaving a hollow underside and actual depth.
        b.curve(0, .027, MANTIS_JADE,
                0, 1.41, -.23, -.32, 1.13, -.48, -.37, .78, -.83,
                0, .41, -1.13, .37, .78, -.83, .32, 1.13, -.48, 0, 1.41, -.23);
        b.curve(0, .020, MANTIS_JADE,
                -.12, 1.29, -.28, -.22, .87, -.59, 0, .41, -1.13,
                .22, .87, -.59, .12, 1.29, -.28);
        b.curve(0, .015, PALE_JADE,
                0, 1.41, -.23, 0, 1.22, -.61, 0, .91, -.94, 0, .41, -1.13);
        for (double[] rib : new double[][]{
                {.26, 1.15, -.43, 1.34}, {.36, .97, -.64, 1.18},
                {.35, .76, -.85, .96}, {.24, .58, -1.01, .73}}) {
            b.curve(0, .012, PALE_JADE,
                    -rib[0], rib[1], rib[2], 0, rib[3], rib[2] - .06,
                    rib[0], rib[1], rib[2]);
        }
        for (int side : new int[]{-1, 1}) {
            b.curve(0, .023, MANTIS_JADE,
                    side * .12, 1.28, -.28, side * .19, 1.65, .10,
                    side * .15, 2.02, .34, side * .10, 2.14, .39);
            b.path(0, .012, PALE_JADE,
                    side * .17, 1.48, -.02, side * .23, 1.73, .18, side * .14, 1.99, .34);
        }
        b.curve(0, .014, PALE_JADE,
                0, 1.38, -.22, 0, 1.77, .14, 0, 2.10, .36);
        b.path(0, .014, PALE_JADE, -.17, 1.69, .13, 0, 1.66, .23, .17, 1.69, .13);

        // A broad triangular face, two lateral eyes and long angled antennae.
        b.path(0, .026, MANTIS_JADE,
                -.35, 2.32, .38, 0, 2.39, .40, .35, 2.32, .38,
                .17, 2.16, .58, 0, 2.08, .61, -.17, 2.16, .58, -.35, 2.32, .38);
        b.path(0, .014, PALE_JADE, -.27, 2.32, .49, 0, 2.27, .61, .27, 2.32, .49);
        b.path(0, .012, PALE_JADE, -.09, 2.15, .60, 0, 2.11, .65, .09, 2.15, .60);
        for (int side : new int[]{-1, 1}) {
            b.curve(0, .018, PALE_JADE,
                    side * .25, 2.34, .37, side * .40, 2.34, .43,
                    side * .39, 2.24, .51, side * .26, 2.23, .49, side * .25, 2.34, .37);
            b.path(0, .012, PALE_JADE,
                    side * .34, 2.29, .48, side * .36, 2.28, .51, side * .34, 2.26, .50);
            b.path(0, .013, MANTIS_JADE,
                    side * .10, 2.38, .40, side * .25, 2.58, .34, side * .42, 2.73, .13);
            b.path(0, .012, PALE_JADE,
                    side * .25, 2.58, .34, side * .41, 2.67, .47, side * .52, 2.69, .51);
        }
        for (int side : new int[]{-1, 1}) {
            mantisWalkingLeg(b, side, 1.12, -.46, -.84, -.72);
            mantisWalkingLeg(b, side, 1.42, .03, .04, .57);
            mantisForeleg(b, side == -1 ? 1 : 2, side);
        }
        return b.build();
    }

    private static void mantisWalkingLeg(WarriorLineMotifs.Builder b, int side,
                                         double rootY, double rootZ, double kneeZ, double toeZ) {
        b.path(0, .023, MANTIS_JADE,
                side * .20, rootY, rootZ, side * .65, .91, kneeZ,
                side * .98, .29, toeZ - .12, side * 1.05, .10, toeZ);
        b.path(0, .013, PALE_JADE,
                side * .22, rootY - .10, rootZ, side * .55, .79, kneeZ + .04,
                side * .93, .28, toeZ - .06, side * 1.05, .10, toeZ);
        b.path(0, .012, PALE_JADE,
                side * 1.05, .10, toeZ, side * 1.19, .08, toeZ + .12, side * 1.25, .13, toeZ + .17);
    }

    private static void mantisForeleg(WarriorLineMotifs.Builder b, int group, int side) {
        // Group 1/2 moves the full left/right folded raptorial leg around its
        // shoulder (side * .30, 1.65, .30), including the serrated inner blade.
        b.path(group, .027, MANTIS_JADE,
                side * .30, 1.65, .30, side * .68, 1.30, .54,
                side * .79, 2.05, .90, side * .37, 1.45, 1.14);
        b.path(group, .020, PALE_JADE,
                side * .30, 1.65, .30, side * .54, 1.28, .59,
                side * .66, 1.83, .92, side * .37, 1.45, 1.14);
        b.path(group, .014, PALE_JADE,
                side * .68, 1.30, .54, side * .70, 1.72, .74, side * .79, 2.05, .90);
        b.path(group, .014, MANTIS_JADE,
                side * .79, 2.05, .90, side * .85, 1.98, 1.02, side * .46, 1.42, 1.23,
                side * .37, 1.45, 1.14);
        for (int tooth = 0; tooth < 4; tooth++) {
            double t = (tooth + 1) / 5.0;
            double x = .79 - .42 * t, y = 2.05 - .60 * t, z = .90 + .24 * t;
            b.path(group, .012, PALE_JADE,
                    side * x, y, z, side * (x - .105), y - .025, z - .045,
                    side * (x - .05), y - .07, z + .02);
        }
    }
}
