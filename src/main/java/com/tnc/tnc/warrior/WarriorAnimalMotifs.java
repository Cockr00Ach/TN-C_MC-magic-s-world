package com.tnc.tnc.warrior;

import net.minecraft.world.phys.Vec3;

/** Two spirit animals cut from translucent facets, edged like a painted relief. */
public final class WarriorAnimalMotifs {
    private static final int INK = 0x163D46, JADE = 0x298074, CELADON = 0x8BD5B1;
    private static final int HORN = 0xC29A64, HONEY = 0xFFD487;
    private static final int PEARL = 0xDEDFCD, CREAM = 0xF1EBD7, SLATE = 0x465865;
    private static final int FEATHER = 0x293C4A, VERMILION = 0xC44837;

    private WarriorAnimalMotifs() {}

    private static Vec3 p(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static final Vec3 UP = p(0, 1, 0), DEPTH = p(0, 0, 1);

    /** The dragon face is authored in profile: +X nose, +Y up, +Z cheek. */
    private record Ink(WarriorLineMotifs.Builder pen, int group, boolean dragonHead, boolean axialHead) {
        Ink(WarriorLineMotifs.Builder pen, int group, boolean dragonHead) {
            this(pen, group, dragonHead, false);
        }
        private double[] coordinates(Vec3... points) {
            double[] xyz = new double[3 * points.length];
            int i = 0;
            for (var v : points) {
                // Compress the muzzle along its axis while retaining the fan of whiskers.
                double axial = v.x > .4 ? .29 + (v.x - .4) * .55 : .725 * v.x;
                if (axialHead) {
                    xyz[i++] = -.88 * v.z;
                    xyz[i++] = 1.23 + .87 * v.y;
                    xyz[i++] = axial;
                    continue;
                }
                xyz[i++] = dragonHead ? .17 + .940 * axial + .342 * .88 * v.z : v.x;
                xyz[i++] = dragonHead ? 1.23 + .87 * v.y : v.y;
                xyz[i++] = dragonHead ? 1.36 - .342 * axial + .940 * .88 * v.z : v.z;
            }
            return xyz;
        }

        void facet(int color, double opacity, Vec3... vertices) {
            if (dragonHead && vertices.length == 4) {
                // The eye and socket follow a curved cheek; keep each enamel face planar.
                pen.plate(group, color, opacity, coordinates(vertices[0], vertices[1], vertices[2]));
                pen.plate(group, color, opacity, coordinates(vertices[0], vertices[2], vertices[3]));
            } else {
                pen.plate(group, color, opacity, coordinates(vertices));
            }
        }

        void edge(double radius, int color, Vec3... controls) {
            pen.path(group, radius, color, coordinates(controls));
        }

        void brush(double radius, int color, Vec3... controls) {
            pen.curve(group, radius, color, coordinates(controls));
        }
    }

    private record Section(Vec3 center, double width, double height) {}

    private static Section section(double x, double y, double z, double width, double height) {
        return new Section(p(x, y, z), width, height);
    }

    /** Four creases describe a faceted volume. Split twisted intervals into triangles. */
    private static Vec3[][] carve(Ink ink, Vec3 up, int[] shades, double opacity, Section... sections) {
        var rings = new Vec3[sections.length][4];
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            var tangent = sections[Math.min(i + 1, sections.length - 1)].center
                    .subtract(sections[Math.max(0, i - 1)].center).normalize();
            var side = tangent.cross(up).normalize();
            var ridge = side.cross(tangent).normalize();
            var c = section.center;
            rings[i][0] = c.add(ridge.scale(section.height));
            rings[i][1] = c.add(side.scale(section.width));
            rings[i][2] = c.subtract(ridge.scale(section.height));
            rings[i][3] = c.subtract(side.scale(section.width));
            if (i == 0) continue;
            for (int j = 0; j < 4; j++) {
                int k = (j + 1) % 4;
                var a = rings[i - 1][j]; var b = rings[i - 1][k];
                var e = rings[i][j]; var f = rings[i][k];
                ink.facet(shades[j], opacity, a, b, e);
                ink.facet(shades[j], opacity, b, f, e);
            }
        }
        ink.facet(shades[2], opacity, rings[0][3], rings[0][2], rings[0][1], rings[0][0]);
        var last = rings[rings.length - 1];
        ink.facet(shades[0], opacity, last);
        return rings;
    }

    private static Vec3[] rail(Vec3[][] rings, int edge) {
        Vec3[] points = new Vec3[rings.length];
        for (int i = 0; i < rings.length; i++) points[i] = rings[i][edge];
        return points;
    }

    public static WarriorLineMotifs.Model dragon() { return dragon(false); }

    static WarriorLineMotifs.Model dragon(boolean flying) {
        var b = new WarriorLineMotifs.Builder();
        var body = new Ink(b, 0, false);
        var head = new Ink(b, 1, true, flying);
        // A pointed tail makes one open reverse bend. The neck leaves the floor
        // before reaching the jaw; its silhouette stays clear of the hind coil.
        Section[] spine = {
                section(-.66,.115,-1.39,.032,.022), section(.15,.13,-1.65,.085,.05),
                section(.98,.18,-1.61,.13,.09), section(1.65,.24,-1.23,.18,.128),
                section(1.70,.26,-.58,.22,.145), section(1.13,.295,-.09,.25,.17),
                section(.13,.31,-.105,.275,.19), section(-.70,.35,-.32,.27,.21),
                section(-1.36,.44,-.03,.25,.19), section(-1.56,.54,.50,.27,.20),
                section(-1.39,.66,1.05,.29,.23), section(-.94,.78,1.42,.27,.23),
                section(-.52,.92,1.49,.24,.22), section(-.22,1.14,1.42,.23,.22),
                section(.22,1.27,1.34,.23,.21)};
        if (flying) {
            for (int i=0;i<spine.length;i++)
                spine[i]=section(0,1.23,(i-14)*.34,spine[i].width,spine[i].height);
        }
        var rings = carve(body, UP, new int[]{0x489C85, 0x235955, INK, 0x387F72}, .77, spine);
        body.brush(.021, CELADON, rail(rings,0));
        body.brush(.014, 0x5BAFA2, rail(rings,3));
        // Back spines alternate with small engraved crescent scales; no wire hoops.
        for (int i : new int[]{3, 5, 7, 9, 11, 13}) {
            var crest = rings[i][0];
            var previous = rings[i-1][0];
            var base = crest.lerp(previous,.72);
            var tip = crest.lerp(previous,.90).add(0,.11+.013*i,0);
            var folded = crest.lerp(base,.36).add(0,.078 + .003*i,.045);
            body.facet(0x417D70,.87,base,tip,folded);
            body.facet(0x709B7D,.87,tip,crest,folded);
            body.edge(.012,0xCAD2A4,base,tip,folded);
            var side = rings[i][3];
            body.brush(.010, 0x9BC6A2, crest.lerp(side,.18),
                    crest.lerp(side,.52).lerp(previous,.09), crest.lerp(side,.86));
        }
        // Three broad swept mane blades link the antlers to the spine.
        for (int i : new int[]{10,12,14}) {
            var crest = rings[i][0];
            var rear = rings[i-1][0];
            var sail = rear.lerp(crest,.13).add(-.10,.23,.075);
            var joint = crest.lerp(rear,.44).add(-.01,.12,.06);
            body.facet(0x42695C,.84,crest,joint,rear);
            body.facet(0x8E9F73,.91,crest,sail,joint);
            body.brush(.013,0xBCC898,crest,joint,sail);
        }
        // Stagger the dorsal scales along the local frame of each bend.
        for (int i=1;i<rings.length;i++) {
            for (int side : new int[]{1,3}) {
                var a=rings[i-1];
                var next=rings[i];
                for (int j=0;j<3;j++) {
                    double t=.19+.29*j;
                    var base=next[0].lerp(next[side],t);
                    var tip=a[0].lerp(a[side],t).lerp(base,.08);
                    var lift=base.subtract(next[2].lerp(next[4-side],t)).scale(.13);
                    var ridge=base.lerp(tip,.58).add(lift);
                    var left=next[0].lerp(next[side],t-.16);
                    var right=next[0].lerp(next[side],t+.16);
                    body.facet(j==0?0xF5CD78:0x69D8BA,.91,left,tip,ridge);
                    body.facet(j==2?0x12404C:0x187769,.9,right,ridge,tip);
                    body.facet(0x358F82,.86,left,ridge,right);
                }
            }
        }
        if (flying) {
            for (int side : new int[]{-1,1}) {
                foreleg(body,p(side*.18,1.19,-.71),p(side*.51,.99,-1.15),p(side*.65,.81,-.83),side);
                foreleg(body,p(side*.16,1.18,-2.68),p(side*.39,.98,-2.91),p(side*.44,.87,-3.25),side);
            }
        } else {
            foreleg(body,p(-1.29,.63,.95),p(-1.71,.44,.91),p(-1.68,.22,1.18),-1);
            foreleg(body,p(-.58,.92,1.48),p(-.52,.62,1.94),p(-.22,.37,2.02),1);
        }

        // The upper and lower jaws are separate volumes. The background remains
        // visible between the fangs even when viewed from the side.
        carve(head,UP,new int[]{0x489A7D,0x25574F,INK,0x386F60},.86,
                section(-.12,.04,0,.23,.20),section(.10,.17,0,.35,.29),
                section(.41,.12,0,.30,.20),section(.64,.065,0,.25,.115),
                section(.91,.10,0,.25,.105),section(1.01,.09,0,.17,.078));
        carve(head,UP,new int[]{0x8E9A71,0x497B70,INK,0x619081},.83,
                section(.16,-.08,0,.21,.073),section(.47,-.23,0,.19,.051),
                section(.80,-.22,0,.15,.046),section(.94,-.16,0,.075,.027));
        for (int s : new int[]{-1,1}) {
            // Cut-paper flame tufts follow the cheek and leave an open notch
            // below each antler. Their dark faces separate eye and bright horn.
            head.facet(0x357E71,.88,p(.25,.21,s*.30),p(-.34,.35,s*.44),p(-.03,.08,s*.36));
            head.facet(0x225D59,.85,p(.10,.11,s*.33),p(-.51,.13,s*.49),p(-.12,-.055,s*.34));
            head.facet(0x559B80,.83,p(.12,.02,s*.32),p(-.28,-.28,s*.38),p(.23,-.085,s*.27));
            head.edge(.015,CELADON,p(-.34,.35,s*.44),p(-.06,.30,s*.40),p(.18,.26,s*.32));
            head.edge(.012,0x75B59A,p(-.51,.13,s*.49),p(-.20,.11,s*.39),p(-.07,.13,s*.33));
            // Long sloping brow and almond eye in a dark socket.
            head.facet(INK,.93,p(.03,.26,s*.31),p(.36,.24,s*.31),p(.48,.17,s*.28),p(.22,.14,s*.34));
            head.facet(HONEY,.94,p(.155,.217,s*.345),p(.32,.221,s*.344),p(.383,.198,s*.314),p(.236,.171,s*.35));
            head.edge(.010,INK,p(.277,.220,s*.353),p(.249,.177,s*.359));
            head.edge(.022,CELADON,p(-.05,.34,s*.29),p(.14,.33,s*.32),p(.41,.24,s*.30));
            head.edge(.013,0x92BE9D,p(.44,.17,s*.25),p(.61,.14,s*.215),p(.80,.19,s*.18),p(.94,.175,s*.17));
            head.facet(INK,.92,p(.81,.149,s*.244),p(.915,.147,s*.232),p(.871,.109,s*.252));
            head.brush(.015,0xD2C699,p(.31,-.18,s*.211),p(.56,-.26,s*.203),p(.82,-.22,s*.20),p(.94,-.155,s*.145));
            head.facet(0xEEE7C5,.91,p(.77,.012,s*.172),p(.73,-.131,s*.160),p(.68,.016,s*.18));
            head.facet(0xA7D5B1,.84,p(.51,-.17,s*.179),p(.55,-.077,s*.17),p(.58,-.17,s*.17));
            for (int j=0;j<6;j++) {
                var root=p(.21-.035*j,.30-.067*j,s*.29);
                var end=p(-.55-.26*Math.sin(j*.64),.71-.204*j,s*(.48+.06*j));
                var mid=root.lerp(end,.48);
                feather(head,root,mid.add(0,.095,s*.06),end,mid.add(0,-.11,s*.04),
                        0x105067,j%3==0?0xFFD580:0x55D4B6);
            }
            head.brush(.015,0xFFDB87,p(.81,.08,s*.18),p(.95,.03,s*.52),
                    p(.43,-.31,s*.85),p(-.37,-.29,s*.99),p(-.61,.06,s*.92));
            antler(head,s);
            head.brush(.017,0xD9CA96,p(.88,.10,s*.24),p(1.10,.12,s*.43),
                    p(1.16,.22,s*.73),p(1.00,.32,s*.90),p(.72,.30,s*1.04));
            head.brush(.010,0x80B49F,p(.16,-.16,s*.19),p(.07,-.34,s*.24),p(-.17,-.40,s*.21));
        }
        head.edge(.019,0xA8C9A6,p(-.10,.21,0),p(.07,.44,0),p(.38,.315,0),p(.58,.166,0));
        return b.build();
    }

    private static void foreleg(Ink ink, Vec3 shoulder, Vec3 elbow, Vec3 wrist, int side) {
        var upper = shoulder.add(0,.09,0);
        var lower = elbow.add(0,-.06,side*.05);
        ink.facet(0x326E62,.81,upper,elbow,lower);
        ink.facet(0x347867,.82,upper,lower,shoulder.add(0,-.095,side*.035));
        ink.facet(0x245D58,.84,elbow,wrist,lower);
        ink.brush(.021,0x86C7A7,upper,elbow,wrist);
        for (int finger : new int[]{-1,0,1}) {
            var knuckle = wrist.add(.12*side,.005,.10*finger);
            var nail = wrist.add((.22-.04*Math.abs(finger))*side,.055,.17*finger);
            ink.edge(.013,0xD1CE9A,wrist,knuckle,nail,nail.add(.015*side,-.07,.012*finger));
        }
    }

    private static void antler(Ink head, int s) {
        var base=p(-.045,.36,s*.15); var knee=p(-.19,.64,s*.26);
        var bend=p(-.42,.75,s*.32); var tip=p(-.63,.81,s*.45);
        var foot=base.add(.12,-.015,0); var branch=knee.add(.05,.04,0);
        head.facet(HORN,.93,base,knee,foot);
        head.facet(0xB49B70,.94,foot,knee,branch);
        head.facet(0xC7AA77,.90,knee,bend,branch);
        head.facet(0xAC986E,.88,bend,tip,bend.add(.035,.045,0));
        head.edge(.014,0xF0D499,base,knee,bend,tip);
        head.edge(.013,0xD1BA86,branch,p(-.13,.80,s*.28),p(-.18,.93,s*.34));
        head.edge(.011,0xDCC48B,bend,p(-.44,.90,s*.35),p(-.50,.97,s*.37));
    }

    public static WarriorLineMotifs.Model crane() {
        var b = new WarriorLineMotifs.Builder();
        var bird = new Ink(b,0,false);
        // Longitudinal body; the sternum is below the mantle and white neck.
        carve(bird,UP,new int[]{0xBBC9BB,0x899D9D,0x81949A,PEARL},.82,
                section(-.44,1.14,-.22,.07,.07),section(-.23,1.18,-.11,.23,.19),
                section(.045,1.20,.025,.29,.235),section(.245,1.28,.11,.20,.18),
                section(.32,1.36,.13,.12,.13));
        bird.brush(.017,CREAM,p(-.43,1.18,-.23),p(-.23,1.37,-.11),p(.08,1.42,.025),p(.30,1.40,.13));
        // S-neck has a dark throat, a white nape and a vermilion crown.
        var neck = carve(bird,DEPTH,new int[]{0x374B52,0x354957,0xAEBDB6,CREAM},.91,
                section(.25,1.30,.13,.13,.105),section(.47,1.44,.15,.105,.085),
                section(.51,1.58,.16,.095,.079),section(.43,1.72,.153,.085,.072),
                section(.285,1.845,.14,.078,.070),section(.247,1.97,.134,.074,.072),
                section(.345,2.075,.132,.081,.074),section(.60,2.13,.135,.095,.088),
                section(.70,2.145,.12,.087,.08));
        bird.brush(.016,PEARL,rail(neck,1));
        bird.brush(.010,0x789193,rail(neck,3));
        carve(bird,UP,new int[]{CREAM,SLATE,FEATHER,0xB4C2B9},.94,
                section(.58,2.135,.13,.079,.075),section(.705,2.17,.119,.125,.124),
                section(.84,2.15,.106,.095,.083));
        for (int s : new int[]{-1,1}) {
            var capBack = p(.599,2.219,.129);
            var capRim = p(.691,2.223,.12+s*.099);
            var capTop = p(.708,2.298,.12);
            var capFront = p(.824,2.20,.11+s*.032);
            bird.facet(0xA33A32,.96,capBack,capRim,capTop);
            bird.facet(VERMILION,.96,capRim,capFront,capTop);
            bird.edge(.010,0xE47255,capBack,capTop,capFront);
            var eye = p(.772,2.164,.11+s*.119);
            bird.facet(0x172D36,.98,eye.add(-.054,.006,0),eye.add(-.005,.035,0),
                    eye.add(.049,.002,0),eye.add(-.004,-.022,0));
            bird.edge(.009,0xDED8AC,eye.add(-.024,.013,s*.005),eye.add(-.008,.017,s*.006));
        }
        var beak=p(1.29,2.073,.065);
        bird.facet(0xBCAC78,.90,p(.785,2.198,.103),p(.812,2.156,.184),beak);
        bird.facet(0x72817B,.93,p(.812,2.156,.184),p(.818,2.112,.103),beak);
        bird.facet(0xBBBE9D,.90,p(.818,2.112,.103),p(.811,2.152,.041),beak);
        bird.facet(0xC3B487,.90,p(.811,2.152,.041),p(.785,2.198,.103),beak);
        bird.edge(.011,0xDFCD98,p(.785,2.198,.103),beak);
        for (int s : new int[]{-1,1}) {
            bird.brush(.014,CREAM,p(.69,2.21,.12),p(.42,2.26,.12+s*.09),
                    p(.24,2.14,.11+s*.16),p(.09,2.17,.10+s*.19));
            feather(bird,p(-.29,1.18,-.14),p(-.67,1.14,-.29+s*.12),
                    p(-1.22,.77+s*.16,-.66+s*.19),p(-.68,1.02,-.34+s*.12),SLATE,PEARL);
        }
        craneWing(new Ink(b,1,false),-1);
        craneWing(new Ink(b,2,false),1);
        for (int i=0;i<3;i++) {
            var root=p(-.24,1.18,-.12+i*.075);
            feather(bird,root,p(-.41,1.08+i*.05,-.19+i*.06),p(-.77+i*.13,.88+i*.06,-.48),
                    p(-.48,1.14+i*.045,-.21+i*.07),SLATE,0x6C7D7E);
        }
        // Trailing shanks extend well below the tail fan.
        for (int s : new int[]{-1,1}) {
            var hip=p(-.07+s*.085,1.04,s*.08);
            var knee=p(-.19+s*.12,.69,s*.13-.08);
            var ankle=p(-.41+s*.15,.22+s*.045,s*.15-.20);
            var toe=ankle.add(-.19,-.10,-.07);
            bird.brush(.015,0x839798,hip,knee,ankle);
            bird.edge(.011,0xB0B5A1,ankle,toe,toe.add(-.09,-.022,s*.033));
            bird.edge(.009,0x98A59A,ankle,ankle.add(-.17,-.09,s*.09));
        }
        return b.build();
    }

    private static void craneWing(Ink wing, int s) {
        // Different Z planes open a window between the two wings in profile.
        double dz = s < 0 ? .40 : -.60;
        var root=p(.012*s,1.25,0);
        var elbow=p(.56*s,1.66,.37*dz);
        var wrist=p(1.00*s,1.87,.68*dz);
        var heel=p(.72*s,1.42,.57*dz-.17);
        var covert=p(.33*s,1.34,.28*dz-.15);
        wing.facet(0xAFBDBB,.88,root,elbow,covert);
        wing.facet(PEARL,.85,elbow,wrist,heel);
        wing.facet(0x99ACAF,.85,covert,elbow,heel);
        wing.edge(.019,CREAM,root,elbow,wrist);
        for (int i=0;i<10;i++) {
            double t=(i%5)*.195+.035;
            var base=(i<5?root.lerp(elbow,t):elbow.lerp(wrist,t)).add(0,.012,.036);
            var tip=base.add(.26*s,-.24+.013*i,-.035);
            var mid=base.lerp(tip,.48);
            feather(wing,base,mid.add(-s*.071,.032,.02),tip,mid.add(s*.074,-.032,.02),
                    0x8BA7AF,i%4==3?0xF5CE91:0xFFF9EA);
        }
        // Dark, separate outer primaries lie below a single layer of pale coverts.
        for (int i=0;i<5;i++) {
            double t=i/4.;
            var insertion=elbow.lerp(wrist,t);
            var tip=p((1.04+.75*t)*s,1.13+.88*t,dz*(.84+.40*t)-.31*(1-t));
            var mid=insertion.lerp(tip,.45);
            var left=mid.add(-.12*s,.075,-.040);
            var right=mid.add(.11*s,-.085,.025);
            feather(wing,insertion,left,tip,right,i<2?0x627784:0x374C5A,i<2?0xA1ADB0:0x758995);
            wing.brush(.011,i<2?0xA1B1AE:0x86979A,insertion,left,tip);
        }
        // Broader white secondaries form the scalloped trailing edge.
        for (int i=0;i<4;i++) {
            double t=i/3.;
            var insertion=root.lerp(elbow,.18+.76*t).add(0,.015,.025);
            var tip=p((.40+.68*t)*s,1.04+.43*t,dz*(.48+.45*t)-.36);
            var mid=insertion.lerp(tip,.47);
            var left=mid.add(-.106*s,.072,-.02);
            var right=mid.add(.118*s,-.07,.03);
            feather(wing,insertion,left,tip,right,0xBAC7C0,i%2==0?CREAM:0xD8DBCA);
            wing.brush(.011,PEARL,insertion,left,tip);
        }
    }

    private static void feather(Ink wing, Vec3 root, Vec3 left, Vec3 tip, Vec3 right,
                                int shadow, int light) {
        var ridge = root.lerp(tip,.44).add(0,.020,.012);
        wing.facet(light,.82,root,left,ridge);
        wing.facet(light,.82,left,tip,ridge);
        wing.facet(shadow,.86,root,ridge,right);
        wing.facet(shadow,.86,ridge,tip,right);
    }
}
