package com.tnc.tnc.warrior;

/** Guan Yu drawn as open, layered gold strokes with a separately moving blade arm. */
public final class WarriorGuanMotif {
    private static final int GOLD = 0xDDB873;
    private static final int LIGHT = 0xFFF0B8;
    private static final int SHADE = 0xAC804D;
    private static final double OUTLINE = .029;
    private static final double DETAIL = .014;

    private WarriorGuanMotif() {}

    public static WarriorLineMotifs.Model build() {
        var b = new WarriorLineMotifs.Builder();

        // Head cloth: a faceted crown, a deeper rear rim and two hanging ties.
        b.path(0, OUTLINE, GOLD, -.28, 3.42, .20, -.22, 3.54, .13,
                0, 3.60, .08, .23, 3.53, .13, .29, 3.42, .20);
        b.path(0, DETAIL, SHADE, -.28, 3.42, -.16, -.21, 3.53, -.23,
                0, 3.57, -.25, .23, 3.51, -.22, .29, 3.42, -.16);
        b.path(0, DETAIL, GOLD, -.28, 3.42, .20, -.28, 3.42, -.16);
        b.path(0, DETAIL, GOLD, .29, 3.42, .20, .29, 3.42, -.16);
        b.path(0, .022, LIGHT, -.29, 3.42, .22, 0, 3.45, .27, .29, 3.42, .22);
        b.curve(0, DETAIL, SHADE, -.19, 3.43, -.22, -.33, 3.23, -.29,
                -.27, 2.96, -.31, -.37, 2.77, -.27);
        b.curve(0, DETAIL, GOLD, .17, 3.43, -.22, .29, 3.19, -.31,
                .22, 2.94, -.30, .31, 2.78, -.25);

        // Face planes and brows remain legible inside the surrounding beard.
        b.path(0, .023, GOLD, -.28, 3.40, .21, -.29, 3.17, .22,
                -.21, 3.02, .23, 0, 2.95, .22, .22, 3.03, .23,
                .29, 3.17, .22, .28, 3.40, .21);
        b.path(0, DETAIL, SHADE, -.28, 3.33, -.13, -.27, 3.08, -.12,
                0, 2.96, -.13, .27, 3.08, -.12, .28, 3.33, -.13);
        b.path(0, DETAIL, GOLD, -.29, 3.17, .22, -.27, 3.08, -.12);
        b.path(0, DETAIL, GOLD, .29, 3.17, .22, .27, 3.08, -.12);
        b.curve(0, .018, LIGHT, -.24, 3.35, .25, -.13, 3.37, .30, -.035, 3.32, .325);
        b.curve(0, .018, LIGHT, .24, 3.35, .25, .13, 3.37, .30, .035, 3.32, .325);
        b.path(0, .012, GOLD, -.20, 3.29, .30, -.09, 3.28, .325);
        b.path(0, .012, GOLD, .20, 3.29, .30, .09, 3.28, .325);
        b.path(0, DETAIL, LIGHT, 0, 3.31, .325, 0, 3.20, .335, .055, 3.17, .305);
        b.curve(0, DETAIL, GOLD, 0, 3.12, .32, -.11, 3.16, .31, -.22, 3.10, .29);
        b.curve(0, DETAIL, GOLD, 0, 3.12, .32, .11, 3.16, .31, .22, 3.10, .29);

        // Long beard is a small number of tapering strands standing ahead of the chest.
        b.curve(0, .026, GOLD, -.25, 3.10, .26, -.28, 2.91, .29,
                -.20, 2.64, .32, -.08, 2.38, .31, 0, 2.23, .29);
        b.curve(0, .026, GOLD, .25, 3.10, .26, .23, 2.87, .30,
                .15, 2.60, .32, .05, 2.35, .31, 0, 2.23, .29);
        b.curve(0, DETAIL, LIGHT, -.13, 3.08, .31, -.14, 2.84, .33,
                -.09, 2.59, .33, 0, 2.28, .30);
        b.curve(0, DETAIL, GOLD, .04, 3.09, .32, .07, 2.86, .33,
                .04, 2.57, .33, 0, 2.23, .29);
        b.curve(0, .012, SHADE, .17, 3.06, .28, .15, 2.82, .29,
                .10, 2.56, .30, .015, 2.29, .28);

        // Shoulder armour has front and rear contours joined only at its corners.
        b.path(0, OUTLINE, GOLD, -.29, 2.72, .14, -.59, 2.82, .16,
                -.80, 2.62, .12, -.68, 2.43, .20, -.42, 2.47, .23,
                -.29, 2.72, .14);
        b.path(0, .022, SHADE, -.29, 2.72, -.18, -.58, 2.80, -.23,
                -.79, 2.61, -.20, -.68, 2.43, -.12);
        b.path(0, DETAIL, GOLD, -.59, 2.82, .16, -.58, 2.80, -.23);
        b.path(0, DETAIL, GOLD, -.80, 2.62, .12, -.79, 2.61, -.20);
        b.path(0, DETAIL, LIGHT, -.36, 2.66, .23, -.59, 2.70, .25, -.72, 2.57, .22);
        b.path(0, DETAIL, GOLD, -.42, 2.54, .24, -.61, 2.58, .25, -.69, 2.50, .21);
        b.path(0, OUTLINE, GOLD, .29, 2.72, .14, .59, 2.82, .16,
                .80, 2.62, .12, .68, 2.43, .20, .42, 2.47, .23,
                .29, 2.72, .14);
        b.path(0, .022, SHADE, .29, 2.72, -.18, .58, 2.80, -.23,
                .79, 2.61, -.20, .68, 2.43, -.12);
        b.path(0, DETAIL, GOLD, .59, 2.82, .16, .58, 2.80, -.23);
        b.path(0, DETAIL, GOLD, .80, 2.62, .12, .79, 2.61, -.20);
        b.path(0, DETAIL, LIGHT, .36, 2.66, .23, .59, 2.70, .25, .72, 2.57, .22);
        b.path(0, DETAIL, GOLD, .42, 2.54, .24, .61, 2.58, .25, .69, 2.50, .21);

        // Robe, waist and split hem form broad readable folds around an empty interior.
        b.path(0, OUTLINE, GOLD, -.33, 2.66, .12, -.40, 2.26, .10,
                -.44, 1.81, .13, -.59, 1.23, .17, -.36, 1.08, .21,
                -.04, 1.22, .23, .35, 1.07, .20, .59, 1.22, .15,
                .44, 1.82, .12, .40, 2.26, .09, .33, 2.66, .12);
        b.path(0, .023, SHADE, -.33, 2.66, -.17, -.42, 2.19, -.23,
                -.43, 1.80, -.22, -.56, 1.24, -.26, 0, 1.13, -.30,
                .56, 1.24, -.26, .43, 1.80, -.22, .42, 2.19, -.23, .33, 2.66, -.17);
        b.path(0, DETAIL, GOLD, -.59, 1.23, .17, -.56, 1.24, -.26);
        b.path(0, DETAIL, GOLD, .59, 1.22, .15, .56, 1.24, -.26);
        b.path(0, .022, LIGHT, -.40, 1.93, .16, 0, 1.87, .25, .40, 1.93, .15);
        b.path(0, .021, GOLD, -.43, 1.79, .14, 0, 1.73, .25, .43, 1.79, .13);
        b.path(0, DETAIL, LIGHT, -.105, 1.93, .26, .105, 1.93, .26,
                .105, 1.75, .26, -.105, 1.75, .26, -.105, 1.93, .26);
        b.path(0, DETAIL, GOLD, -.26, 2.52, .18, -.13, 2.30, .21, -.05, 2.09, .22);
        b.path(0, DETAIL, GOLD, .26, 2.52, .18, .13, 2.30, .21, .05, 2.09, .22);
        b.curve(0, DETAIL, LIGHT, -.21, 1.74, .23, -.29, 1.49, .24, -.36, 1.08, .21);
        b.curve(0, DETAIL, GOLD, .21, 1.74, .23, .27, 1.45, .24, .35, 1.07, .20);
        b.path(0, DETAIL, SHADE, 0, 1.73, -.23, -.12, 1.40, -.28, 0, 1.13, -.30);

        // Planted boots have square toes and a visible rear edge.
        b.path(0, .025, GOLD, -.36, 1.10, .12, -.37, .56, .10,
                -.43, .14, .26, -.10, .10, .27, -.13, .56, .13, -.10, 1.14, .14);
        b.path(0, DETAIL, SHADE, -.36, 1.10, -.13, -.38, .54, -.13,
                -.38, .10, -.12, -.10, .10, -.11, -.13, .56, -.12);
        b.path(0, DETAIL, LIGHT, -.43, .14, .26, -.38, .10, -.12);
        b.path(0, DETAIL, LIGHT, -.10, .10, .27, -.10, .10, -.11);
        b.path(0, .025, GOLD, .36, 1.10, .12, .37, .56, .10,
                .43, .14, .26, .10, .10, .27, .13, .56, .13, .10, 1.14, .14);
        b.path(0, DETAIL, SHADE, .36, 1.10, -.13, .38, .54, -.13,
                .38, .10, -.12, .10, .10, -.11, .13, .56, -.12);
        b.path(0, DETAIL, LIGHT, .43, .14, .26, .38, .10, -.12);
        b.path(0, DETAIL, LIGHT, .10, .10, .27, .10, .10, -.11);

        // The free sleeve turns inward to a small square hand beside the beard.
        b.path(0, .024, GOLD, -.72, 2.46, .14, -.66, 2.10, .13,
                -.47, 2.08, .22, -.22, 2.52, .27);
        b.path(0, .022, SHADE, -.74, 2.44, -.12, -.72, 2.08, -.10,
                -.46, 2.04, .05, -.18, 2.49, .14);
        b.path(0, DETAIL, GOLD, -.47, 2.08, .22, -.46, 2.04, .05);
        b.path(0, .020, LIGHT, -.30, 2.48, .29, -.12, 2.48, .29,
                -.12, 2.65, .29, -.30, 2.65, .29, -.30, 2.48, .29);
        b.path(0, DETAIL, SHADE, -.30, 2.48, .17, -.12, 2.48, .17,
                -.12, 2.65, .17, -.30, 2.65, .17, -.30, 2.48, .17);
        b.path(0, DETAIL, GOLD, -.30, 2.65, .29, -.30, 2.65, .17);
        b.path(0, DETAIL, GOLD, -.12, 2.48, .29, -.12, 2.48, .17);

        // Upper arm remains with the body; forearm and the weapon share group 1.
        b.path(0, .024, GOLD, .72, 2.46, .14, .65, 2.15, .12);
        b.path(0, .020, SHADE, .77, 2.43, -.12, .71, 2.11, -.10, .65, 2.15, .12);
        b.path(1, .024, GOLD, .65, 2.15, .12, .73, 2.30, .17, .82, 2.27, .17);
        b.path(1, .020, SHADE, .65, 2.15, -.03, .72, 2.31, .05, .82, 2.27, .05);
        b.path(1, .022, LIGHT, .67, 2.12, .23, .85, 2.12, .23,
                .85, 2.31, .23, .67, 2.31, .23, .67, 2.12, .23);
        b.path(1, DETAIL, SHADE, .67, 2.12, .09, .85, 2.12, .09,
                .85, 2.31, .09, .67, 2.31, .09, .67, 2.12, .09);
        b.path(1, DETAIL, GOLD, .67, 2.31, .23, .67, 2.31, .09);
        b.path(1, DETAIL, GOLD, .85, 2.12, .23, .85, 2.12, .09);

        // Twin shaft strokes, three collars and an open crescent blade.
        b.path(1, .022, GOLD, .727, .10, .16, .727, 3.12, .16);
        b.path(1, .022, LIGHT, .773, .10, .16, .773, 3.12, .16);
        b.path(1, DETAIL, SHADE, .75, .10, .115, .75, 3.12, .115);
        b.path(1, DETAIL, GOLD, .705, .42, .20, .795, .42, .20);
        b.path(1, DETAIL, GOLD, .705, 1.65, .20, .795, 1.65, .20);
        b.path(1, DETAIL, LIGHT, .695, 2.98, .20, .805, 2.98, .20);
        b.curve(1, .030, LIGHT, .72, 3.05, .18, .90, 3.10, .18,
                .98, 3.29, .18, .94, 3.47, .18, .86, 3.58, .18);
        b.curve(1, .025, GOLD, .86, 3.58, .18, .81, 3.43, .18,
                .84, 3.29, .18, .76, 3.17, .18, .72, 3.05, .18);
        b.curve(1, DETAIL, SHADE, .72, 3.05, .11, .90, 3.10, .11,
                .98, 3.29, .11, .94, 3.47, .11, .86, 3.58, .11);
        b.path(1, DETAIL, GOLD, .86, 3.58, .18, .86, 3.58, .11);
        b.path(1, DETAIL, GOLD, .98, 3.29, .18, .98, 3.29, .11);
        b.curve(1, .012, GOLD, .81, 3.14, .21, .89, 3.27, .21, .89, 3.42, .21);

        return b.build();
    }
}
