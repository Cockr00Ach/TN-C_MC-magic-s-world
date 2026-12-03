package com.tnc.tnc.warrior;

/** Open, spatial dragon and crane contours for the warrior combo effects. */
public final class WarriorAnimalMotifs {
    private static final int JADE = 0x68C8B8;
    private static final int PALE_JADE = 0xC6EEE1;
    private static final int IVORY = 0xE6D8B4;
    private static final int PALE_GOLD = 0xFFF0CB;

    private WarriorAnimalMotifs() {}

    public static WarriorLineMotifs.Model dragon() {
        var b = new WarriorLineMotifs.Builder();
        // The two open coils cross at different heights before rising into the neck.
        double[][] spine = {
                {-1.50, .07, -1.43}, {-.77, .08, -1.69}, {.15, .10, -1.63},
                {.98, .13, -1.14}, {1.17, .15, -.40}, {.70, .13, .24},
                {-.17, .09, .43}, {-.91, .06, .06}, {-1.13, .07, -.52},
                {-.78, .11, -.99}, {-.08, .15, -1.02}, {.44, .20, -.47},
                {.29, .20, .20}, {-.28, .18, .78}, {-.73, .22, 1.12},
                {-.55, .34, 1.54}, {0, .56, 1.64}, {.51, .70, 1.51}
        };
        double[] near = new double[spine.length * 3];
        double[] far = new double[near.length];
        double[] ridge = new double[near.length];
        for (int i = 0; i < spine.length; i++) {
            double[] previous = spine[Math.max(0, i - 1)];
            double[] next = spine[Math.min(spine.length - 1, i + 1)];
            double dx = next[0] - previous[0], dz = next[2] - previous[2];
            double length = Math.sqrt(dx * dx + dz * dz);
            double radius = .025 + .14 * Math.min(1, i / 5.0);
            double sideX = dz / length * radius, sideZ = -dx / length * radius;
            near[i * 3] = spine[i][0] + sideX;
            near[i * 3 + 1] = spine[i][1] + .025;
            near[i * 3 + 2] = spine[i][2] + sideZ;
            far[i * 3] = spine[i][0] - sideX;
            far[i * 3 + 1] = spine[i][1] + .012;
            far[i * 3 + 2] = spine[i][2] - sideZ;
            ridge[i * 3] = spine[i][0];
            ridge[i * 3 + 1] = spine[i][1] + .065;
            ridge[i * 3 + 2] = spine[i][2];
        }
        b.curve(0, .029, JADE, near);
        b.curve(0, .023, JADE, far);
        b.curve(0, .011, PALE_JADE, ridge);

        // A few curved ribs suggest scales while leaving the ground visible through the body.
        for (int i : new int[]{3, 5, 8, 10, 13}) {
            b.curve(0, .010, PALE_JADE,
                    near[i * 3], near[i * 3 + 1], near[i * 3 + 2],
                    spine[i][0], spine[i][1] + .10, spine[i][2],
                    far[i * 3], far[i * 3 + 1], far[i * 3 + 2]);
        }
        b.path(0, .018, JADE, -1.50, .07, -1.43, -1.69, .12, -1.60, -1.68, .08, -1.29);
        b.path(0, .012, PALE_JADE, -1.50, .09, -1.43, -1.80, .13, -1.48);

        // Angular elbows and separated hooked toes give the coils a dragon silhouette.
        b.curve(0, .024, JADE, .91, .17, -.96, 1.34, .25, -1.04, 1.51, .12, -.76);
        b.path(0, .014, PALE_JADE, 1.51, .12, -.76, 1.75, .07, -.75, 1.82, .11, -.63);
        b.path(0, .014, PALE_JADE, 1.51, .12, -.76, 1.71, .06, -.57, 1.70, .11, -.46);
        b.path(0, .014, PALE_JADE, 1.51, .12, -.76, 1.54, .06, -.49, 1.43, .10, -.43);
        b.curve(0, .024, JADE, -.56, .23, 1.01, -1.03, .31, 1.20, -1.28, .14, 1.04);
        b.path(0, .014, PALE_JADE, -1.28, .14, 1.04, -1.52, .08, 1.19, -1.64, .12, 1.16);
        b.path(0, .014, PALE_JADE, -1.28, .14, 1.04, -1.59, .07, 1.01, -1.67, .12, .90);
        b.path(0, .014, PALE_JADE, -1.28, .14, 1.04, -1.45, .07, .82, -1.42, .12, .72);

        // Head coordinates are forward/up/side, facing diagonally out of the front coil.
        headCurve(b, .035, JADE,
                -.35, .03, -.18, -.05, .31, -.26, .30, .26, -.18, .70, .13, -.12);
        headCurve(b, .032, JADE,
                -.35, .03, .18, -.05, .31, .26, .30, .26, .18, .70, .13, .12);
        headCurve(b, .033, PALE_JADE,
                .30, .17, -.18, .74, .16, -.14, .83, .045, 0, .74, .16, .14, .30, .17, .18);
        headCurve(b, .025, JADE,
                .70, -.055, -.12, .43, -.23, -.20, .10, -.26, 0, .43, -.23, .20, .70, -.055, .12);
        headCurve(b, .020, PALE_JADE, -.04, .25, -.23, .15, .31, -.23, .33, .21, -.15);
        headCurve(b, .020, PALE_JADE, -.04, .25, .23, .15, .31, .23, .33, .21, .15);
        headCurve(b, .013, PALE_JADE, .10, .22, -.245, .22, .205, -.25, .17, .17, -.22);
        headCurve(b, .013, PALE_JADE, .10, .22, .245, .22, .205, .25, .17, .17, .22);
        headPath(b, .015, JADE, -.12, .26, 0, .16, .36, 0, .39, .23, 0);

        // Branched antlers, long whiskers and a pointed lower beard remain fully hollow.
        for (int side : new int[]{-1, 1}) {
            headPath(b, .021, JADE,
                    -.20, .12, side * .16, -.34, .31, side * .30, -.61, .35, side * .42);
            headPath(b, .014, PALE_JADE,
                    -.34, .31, side * .30, -.32, .39, side * .19);
            headPath(b, .013, PALE_JADE,
                    -.47, .33, side * .36, -.60, .39, side * .48);
            headCurve(b, .012, PALE_JADE,
                    .58, .06, side * .13, .80, .12, side * .52,
                    .55, .27, side * .78, .10, .34, side * .72);
            headPath(b, .016, JADE,
                    -.25, .06, side * .22, -.50, .08, side * .30, -.46, -.04, side * .20);
            headPath(b, .016, PALE_JADE,
                    .54, .12, side * .12, .48, -.08, side * .10, .40, .06, side * .14);
        }
        headCurve(b, .014, PALE_JADE, .20, -.13, 0, .10, -.28, .02, -.12, -.32, 0);
        return b.build();
    }

    public static WarriorLineMotifs.Model crane() {
        var b = new WarriorLineMotifs.Builder();
        // The nearer wing rises slightly higher and sits in front of the far wing.
        wing(b, 1, -1, .40, .12, .027, IVORY);
        wing(b, 2, 1, -.42, 0, .022, 0xC3C5B8);

        b.curve(0, .028, IVORY,
                -.36, 1.08, -.12, -.22, 1.36, .12, .22, 1.39, .17,
                .45, 1.14, .03, .19, .96, -.18, -.19, .97, -.22, -.36, 1.08, -.12);
        b.curve(0, .012, PALE_GOLD, -.24, 1.16, .16, .02, 1.27, .22, .28, 1.20, .15);
        b.curve(0, .025, IVORY,
                .20, 1.33, .13, .35, 1.53, .15, .28, 1.76, .18, .43, 1.94, .15, .65, 2.00, .10);
        b.curve(0, .020, PALE_GOLD,
                .40, 1.21, .07, .52, 1.49, .07, .43, 1.70, .11, .51, 1.84, .10, .76, 1.91, .06);
        b.curve(0, .022, IVORY, .63, 2.00, .10, .77, 2.01, .07, .84, 1.96, .04);
        b.path(0, .017, PALE_GOLD, .80, 1.98, .05, 1.12, 1.88, -.02, .77, 1.92, .06);
        b.curve(0, .014, 0xAD5342, .57, 2.01, .13, .67, 2.08, .12, .80, 2.02, .08);
        b.path(0, .011, PALE_GOLD, .73, 1.985, .105, .755, 1.975, .115, .73, 1.96, .105);

        // Three tail quills and long trailing legs keep the body light and birdlike.
        b.curve(0, .017, IVORY, -.16, 1.01, -.18, -.55, .86, -.36, -1.00, .74, -.44);
        b.curve(0, .013, PALE_GOLD, -.24, 1.10, -.10, -.66, .98, -.25, -1.10, .89, -.31);
        b.curve(0, .011, IVORY, -.05, .99, -.21, -.44, .77, -.40, -.88, .58, -.48);
        b.curve(0, .014, IVORY, -.05, .99, -.15, -.29, .61, -.29, -.47, .18, -.43, -.30, .08, -.40);
        b.curve(0, .011, PALE_GOLD, .12, .99, -.10, .09, .59, -.21, -.11, .22, -.35, .04, .11, -.30);
        b.path(0, .010, IVORY, -.30, .08, -.40, -.14, .075, -.39);
        b.path(0, .010, IVORY, .04, .11, -.30, .20, .10, -.31);
        return b.build();
    }

    private static void wing(WarriorLineMotifs.Builder b, int group, int side, double depth,
                             double lift, double width, int color) {
        b.curve(group, width, color,
                side * .08, 1.27, 0, side * .55, 1.56 + lift, depth * .30,
                side * 1.10, 1.80 + lift, depth * .65, side * 1.58, 1.86 + lift, depth);
        b.curve(group, width * .70, color,
                side * .07, 1.19, -.03, side * .37, 1.02, depth * .35,
                side * .76, .91 + lift * .25, depth * .80);
        // Individual primaries spread out from the shoulder, with open spaces between tips.
        double[][] tips = {{1.58, 1.86}, {1.49, 1.58}, {1.30, 1.31},
                {1.06, 1.08}, {.79, .92}, {.54, .91}};
        for (int i = 0; i < tips.length; i++) {
            double tipX = tips[i][0], tipY = tips[i][1] + lift * (1 - i / 7.0);
            b.curve(group, .012, i < 3 ? PALE_GOLD : color,
                    side * (.14 + i * .025), 1.26 - i * .025, depth * .08,
                    side * (tipX * .50), 1.28 + (tipY - 1.28) * .25, depth * .40,
                    side * (tipX * .84), 1.25 + (tipY - 1.25) * .64, depth * .77,
                    side * tipX, tipY, depth * (1 + i * .025));
        }
        b.curve(group, .010, PALE_GOLD,
                side * .15, 1.31, depth * .10, side * .55, 1.46 + lift * .4, depth * .34,
                side * .94, 1.56 + lift * .6, depth * .62);
    }

    private static void headCurve(WarriorLineMotifs.Builder b, double width, int color, double... points) {
        b.curve(1, width, color, headPoints(points));
    }

    private static void headPath(WarriorLineMotifs.Builder b, double width, int color, double... points) {
        b.path(1, width, color, headPoints(points));
    }

    private static double[] headPoints(double[] points) {
        double[] transformed = new double[points.length];
        for (int i = 0; i < points.length; i += 3) {
            // The rear collar stays attached while the face, jaw, antlers and whiskers open out.
            double expansion = Math.min(1, Math.max(0, (points[i] + .35) / .23)
                    + Math.max(0, (Math.abs(points[i + 1]) - .04) / .08));
            double scale = 1 + .45 * expansion;
            double forward = points[i] * scale;
            double up = points[i + 1] * scale + .16 * Math.max(0, points[i]);
            double side = points[i + 2] * scale;
            transformed[i] = .78 + forward * .9165 + side * .4;
            transformed[i + 1] = .68 + up + .10 * expansion;
            transformed[i + 2] = 1.40 - forward * .4 + side * .9165;
        }
        return transformed;
    }
}
