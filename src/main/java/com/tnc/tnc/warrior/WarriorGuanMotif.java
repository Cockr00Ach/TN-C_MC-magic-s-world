package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Builder;

/** Guan Yu in the dress of a temple guardian. Local positive Z faces the viewer. */
public final class WarriorGuanMotif {
    private static final int JADE = 0x286B57, DEEP = 0x1D4A41, SILK = 0x458366;
    private static final int BRASS = 0xAC8047, GOLD = 0xD4AF72, IRON = 0x45524F;
    private static final int LEATHER = 0x773F35, SKIN = 0xC07050, LIP = 0x884438;
    private static final int INK = 0x232D2E, HAIR = 0x34403D, STRAND = 0x4C5953;

    private record P(double x, double y, double z) {
        P add(P v) { return p(x + v.x, y + v.y, z + v.z); }
        P sub(P v) { return p(x - v.x, y - v.y, z - v.z); }
        P mul(double k) { return p(k*x, k*y, k*z); }
        double dot(P v) { return x*v.x + y*v.y + z*v.z; }
        P cross(P v) { return p(y*v.z-z*v.y, z*v.x-x*v.z, x*v.y-y*v.x); }
        P unit() { return mul(1 / Math.sqrt(dot(this))); }
    }

    private record Ring(double x,double y,double z,double rx,double rz) {}
    private static final Ring[] FACE = {
        r(0,2.992,.035,.128,.148), r(0,3.046,.042,.214,.203), r(0,3.16,.044,.286,.242),
        r(0,3.26,.038,.315,.255), r(0,3.39,.029,.321,.252), r(0,3.51,.012,.314,.238),
        r(0,3.551,-.008,.288,.201)
    };
    private static final Ring[] CHEST = {
        r(0,1.77,-.015,.39,.25),r(0,1.96,-.018,.427,.292),r(0,2.20,-.016,.483,.306),
        r(0,2.49,-.018,.553,.332),r(0,2.68,-.023,.597,.336),r(0,2.79,-.032,.542,.296),
        r(0,2.94,-.014,.215,.180)
    };

    private WarriorGuanMotif() {}

    public static WarriorLineMotifs.Model build() {
        var b = new Builder();
        lowerBody(b);
        cuirass(b);
        arms(b);
        features(b);
        headWrap(b);
        beard(b);
        WarriorGuanBlade.append(b);
        return b.build();
    }

    private static void lowerBody(Builder b) {
        for (int s : new int[]{-1,1}) {
            double x = .278*s, z = -.04-.095*s;
            // Two square-soled boots and quilted greaves under a split, knee-length robe.
            loft(b,0,8,.68,0x392F2B,r(x,.045,z+.073,.165,.272),r(x,.119,z+.073,.174,.279),
                    r(x,.200,z+.03,.155,.23),r(x,.275,z-.020,.138,.15));
            loft(b,0,8,.8,DEEP,r(x,.18,z-.012,.137,.145),r(x,.38,z-.032,.160,.148),
                    r(x,.66,z-.044,.184,.166),r(x,.80,z-.042,.187,.166));
            loft(b,0,8,.75,BRASS,r(x,.558,z-.042,.18,.165),r(x,.59,z-.042,.186,.171));
            line(b,0,.010,0x9D8C74,p(x-.13,.145,z+.250),p(x-.055,.151,z+.318),
                    p(x+.07,.15,z+.315),p(x+.132,.14,z+.246));
        }
        // The robe has a rounded weight-bearing centre. Armoured flaps separate at the thighs.
        loft(b,0,12,.83,DEEP,r(-.024,.65,-.046,.468,.275),r(-.02,.79,-.04,.505,.29),
                r(0,1.10,-.033,.506,.306),r(0,1.52,-.023,.463,.294),r(0,1.86,-.016,.413,.267));
        for (int i=0;i<7;i++) {
            double a=i*Math.PI*2/7;
            double[] y={1.85,1.56,1.22,.89,.78};
            double[] rx={.432,.505,.554,.576,.552}, rz={.291,.339,.352,.347,.339};
            double[] half={.357,.405,.406,.385,.315};
            P[][] rows=new P[y.length][3];
            for (int j=0;j<y.length;j++) for(int k=0;k<3;k++) {
                double side=k-1, angle=a+side*half[j]+.06*(1.85-y[j]);
                double scallop=j==4 ? .052*side*side : 0;
                double forward=k==1 ? 1.025 : 1;
                rows[j][k]=p(Math.sin(angle)*rx[j]*forward,y[j]+scallop,
                        -.027+Math.cos(angle)*rz[j]*forward);
            }
            for(int j=1;j<rows.length;j++) for(int k=0;k<2;k++)
                quad(b,0,j==4?BRASS:(i%2==0?JADE:DEEP),rows[j-1][k],rows[j-1][k+1],rows[j][k+1],rows[j][k]);
            if (Math.cos(a)>-.1) {
                line(b,0,.010,GOLD,rows[4]);
                curve(b,0,.009,0x83A68B,rows[0][0],rows[1][0],rows[2][0],rows[3][0]);
            }
        }
        // Brocade on the front tasset, placed around the large uninterrupted silk panels.
        for(int s:new int[]{-1,1}) {
            curve(b,0,.009,0xB69B68,p(s*.067,1.52,.34),p(s*.119,1.43,.337),p(s*.100,1.34,.352),
                    p(s*.035,1.28,.361),p(s*.036,1.215,.363),p(s*.089,1.211,.36),p(s*.093,1.252,.36));
            line(b,0,.010,BRASS,p(s*.037,.995,.346),p(s*.105,.936,.34),p(s*.163,.976,.337));
        }
    }

    private static void cuirass(Builder b) {
        loft(b,0,12,.85,JADE,CHEST);
        // A russet harness under two wide, wrapped silk lapels.
        for(int s:new int[]{-1,1}) {
            double[] xy={s*.23,2.91,s*.384,2.81,s*.32,2.67,s*.176,2.51,s*.01,2.38};
            if(s==1) xy=new double[]{.23,2.91,.403,2.79,.305,2.61,.054,2.39,-.215,2.18,-.365,2.01};
            P[] edge=new P[xy.length/2],outer=new P[edge.length];
            for(int i=0;i<edge.length;i++) {
                double x=xy[2*i],y=xy[2*i+1];
                edge[i]=on(CHEST,.85,x,y,.025);
                outer[i]=on(CHEST,.85,x+s*.069,y-.021,.022);
            }
            band(b,0,0x506D57,edge,outer);
            curve(b,0,.014,GOLD,edge);
        }
        loft(b,0,12,.75,LEATHER,r(0,1.76,-.012,.424,.286),r(0,1.88,-.012,.444,.298),
                r(0,1.975,-.012,.449,.296));
        for(double y:new double[]{1.79,1.944}) {
            curve(b,0,.011,BRASS,p(-.423,y,.06),p(-.304,y,.233),p(0,y,.291),
                    p(.304,y,.235),p(.425,y,.056));
        }
        // Rounded octagonal belt clasp with an engraved central diamond.
        P[] rim=new P[8], inset=new P[8];
        for(int i=0;i<8;i++){
            double t=2*Math.PI*i/8;
            rim[i]=p(.146*Math.sin(t),1.872+.096*Math.cos(t),.303);
            inset[i]=p(.109*Math.sin(t),1.872+.068*Math.cos(t),.327);
        }
        for(int i=0;i<8;i++) {
            int j=(i+1)%8;
            quad(b,0,BRASS,rim[i],rim[j],inset[j],inset[i]);
            tri(b,0,0x6B7C5E,inset[i],inset[j],p(0,1.872,.335));
        }
        line(b,0,.010,GOLD,p(-.048,1.872,.337),p(0,1.902,.340),p(.048,1.872,.337),p(0,1.842,.340),p(-.048,1.872,.337));
        // A few long, raised seam lines gather the robe towards the belt.
        for(int s:new int[]{-1,1}) {
            curve(b,0,.011,SILK,on(CHEST,.85,s*.46,2.58,.017),on(CHEST,.85,s*.43,2.42,.017),
                    on(CHEST,.85,s*.35,2.27,.018),on(CHEST,.85,s*.30,2.04,.018));
        }
        loft(b,0,8,.9,0x8F493B,r(0,2.86,0,.167,.151),r(0,3.115,0,.174,.16));
    }

    private static void arms(Builder b) {
        for(int s:new int[]{-1,1}) {
            // Slightly dropped left shoulder, and layered bronze pauldron cups over the sleeves.
            double dz=s<0?.055:0, dy=s<0?-.025:0;
            tube(b,0,8,DEEP,new P[]{p(s*.486,2.71,-.038),p(s*.614,2.57,dz-.014),
                    p(s*.678,2.38,dz-.01),p(s*.656,2.17,dz)},new double[]{.20,.207,.178,.153},new double[]{.204,.211,.18,.155});
            for(int j=0;j<2;j++){
                double x=s*(.594-j*.024), y=2.565+dy+j*.12, z=-.021+dz;
                loft(b,0,10,.9,j==0?0x866A44:BRASS,r(x,y,z,.187,.190),
                        r(x,y+.048,z,.214,.225),r(x,y+.13,z,.170,.185),r(x,y+.183,z,.075,.095));
                curve(b,0,.012,j==0?BRASS:GOLD,p(x-s*.123,y+.047,z+.169),p(x,y+.046,z+.225),
                        p(x+s*.144,y+.047,z+.165),p(x+s*.208,y+.052,z+.015));
            }
        }
        tube(b,0,8,JADE,new P[]{p(-.65,2.18,.04),p(-.628,2.12,.14),p(-.55,2.21,.244),p(-.447,2.313,.300)},
                new double[]{.162,.18,.157,.117},new double[]{.162,.183,.16,.120});
        tube(b,0,8,BRASS,new P[]{p(-.49,2.255,.281),p(-.442,2.312,.308),p(-.416,2.344,.321)},
                new double[]{.138,.135,.113},new double[]{.14,.137,.116});
        // The free hand gathers the beard, with the thumb carried above the other fingers.
        tube(b,0,8,SKIN,new P[]{p(-.423,2.334,.321),p(-.39,2.395,.353),p(-.337,2.448,.382)},
                new double[]{.083,.097,.071},new double[]{.081,.093,.076});
        for(int i=0;i<3;i++) {
            double x=-.395+i*.040;
            tube(b,0,5,SKIN,new P[]{p(x,2.416,.408),p(x+.015,2.467,.435),p(x+.051,2.475,.420)},
                    new double[]{.025,.025,.013},new double[]{.023,.022,.012});
        }
        // All pieces from elbow to knuckles use the same pivot as the weapon.
        tube(b,1,8,JADE,new P[]{p(.650,2.15,0),p(.711,2.134,.025),p(.830,2.180,.069),p(.885,2.199,.094)},
                new double[]{.146,.168,.149,.110},new double[]{.148,.169,.146,.113});
        tube(b,1,8,BRASS,new P[]{p(.816,2.169,.065),p(.856,2.185,.083),p(.886,2.198,.096)},
                new double[]{.151,.143,.115},new double[]{.15,.144,.115});
        tube(b,1,8,SKIN,new P[]{p(.872,2.193,.090),p(.922,2.208,.108),p(.967,2.204,.117)},
                new double[]{.081,.098,.088},new double[]{.085,.102,.090});
        for(int i=0;i<4;i++) {
            double y=2.136+i*.039;
            tube(b,1,6,SKIN,new P[]{p(.939,y,.150),p(.971,y+.006,.177),p(.996,y+.007,.153),p(.995,y+.003,.118)},
                    new double[]{.026,.026,.024,.014},new double[]{.027,.025,.023,.014});
        }
        tube(b,1,6,0xCA7957,new P[]{p(.893,2.253,.137),p(.917,2.273,.186),p(.961,2.260,.195),p(.976,2.242,.173)},
                new double[]{.031,.032,.029,.016},new double[]{.033,.031,.028,.014});
    }

    private static void features(Builder b) {
        loft(b,0,12,.81,SKIN,FACE);
        for(int s:new int[]{-1,1}) {
            // Ears sit behind the planes of the cheekbones, under the band.
            loft(b,0,6,.95,0xAC6148,r(s*.307,3.167,.012,.017,.040),r(s*.319,3.209,.005,.047,.063),
                    r(s*.327,3.345,-.010,.056,.067),r(s*.316,3.378,-.016,.034,.048));
            curve(b,0,.009,0xD79064,p(s*.341,3.219,.055),p(s*.357,3.265,.048),p(s*.352,3.327,.045));

            // One shallow almond with a heavy upper lid. The iris sits beneath its upper edge.
            double[] xs={.055,.111,.172,.224,.273}, ys={3.342,3.344,3.349,3.359,3.380};
            double[] up={.001,.008,.010,.007,.001},down={.001,.007,.009,.005,.001};
            P[] lid=new P[5], lower=new P[5], kohl=new P[5];
            for(int i=0;i<5;i++) {
                lid[i]=face(s*xs[i],ys[i]+up[i],.021);
                lower[i]=face(s*xs[i],ys[i]-down[i],.022);
                kohl[i]=face(s*xs[i],ys[i]+up[i]+(i==2?.009:.005),.025);
            }
            band(b,0,0xBAA68B,lid,lower);
            curve(b,0,.010,INK,kohl);
            line(b,0,.009,0x693F36,lower[0],lower[1],lower[2],lower[3]);
            line(b,0,.012,0x302F28,face(s*.140,3.346,.037),face(s*.157,3.347,.037));

            // Rounded silkworm brows run high over the outer corners and taper to the temples.
            double[] bx={.043,.083,.151,.214,.268,.302};
            double[] by={3.401,3.405,3.424,3.441,3.455,3.468};
            double[] bw={.006,.020,.021,.015,.008,.002};
            P[] hi=new P[6], spine=new P[6], lo=new P[6];
            for(int i=0;i<6;i++){
                hi[i]=face(s*bx[i],by[i]+bw[i],.022);
                spine[i]=face(s*bx[i],by[i]+bw[i]*.17,.037);
                lo[i]=face(s*bx[i],by[i]-bw[i],.025);
            }
            band(b,0,0x4D483D,hi,spine);
            band(b,0,INK,spine,lo);
            curve(b,0,.008,0x8B785F,hi[1],hi[2],hi[3],hi[4]);
            curve(b,0,.008,0xAD5D47,face(s*.112,3.315,.018),face(s*.18,3.309,.018),face(s*.238,3.325,.018));
            curve(b,0,.009,0xA2523E,face(s*.090,3.211,.022),face(s*.134,3.177,.020),face(s*.164,3.136,.018));
        }
        // The bridge grows out of the brow and terminates in a softly squared tip with two wings.
        loft(b,0,8,.86,0xC47857,r(0,3.211,.302,.035,.031),r(0,3.231,.312,.063,.048),
                r(0,3.258,.311,.066,.049),r(0,3.296,.294,.043,.049),
                r(0,3.368,.269,.036,.041),r(0,3.410,.255,.043,.030));
        for(int s:new int[]{-1,1}) {
            loft(b,0,6,.9,0xB86A51,r(s*.054,3.213,.290,.026,.019),r(s*.058,3.23,.300,.041,.036),
                    r(s*.050,3.252,.298,.031,.031));
            line(b,0,.008,LIP,p(s*.047,3.219,.334),p(s*.066,3.219,.332),p(s*.076,3.223,.322));
        }
        curve(b,0,.011,LIP,face(-.105,3.119,.030),face(-.051,3.123,.030),face(0,3.121,.039),
                face(.054,3.123,.030),face(.104,3.120,.030));
    }

    private static void headWrap(Builder b) {
        // A folded cloth cap hugs the crown. The forehead and temple remain fully exposed.
        loft(b,0,12,.80,JADE,r(0,3.514,-.004,.314,.235),r(-.002,3.570,-.010,.336,.255),
                r(-.008,3.652,-.025,.327,.257),r(-.018,3.713,-.050,.306,.237),
                r(-.030,3.756,-.067,.236,.185),r(-.055,3.778,-.076,.148,.115));
        P[] low={p(-.314,3.536,.062),p(-.236,3.527,.186),p(-.116,3.524,.237),p(.020,3.535,.249),
                p(.161,3.551,.226),p(.278,3.580,.157),p(.329,3.613,.042)};
        P[] high={p(-.324,3.580,.065),p(-.241,3.592,.192),p(-.121,3.603,.239),p(.018,3.614,.247),
                p(.160,3.640,.222),p(.274,3.660,.152),p(.319,3.670,.044)};
        band(b,0,0x39745C,low,high);
        curve(b,0,.011,0xA89B6F,low);
        curve(b,0,.009,0x809A78,p(-.300,3.632,.113),p(-.218,3.642,.192),p(-.118,3.649,.225),p(-.068,3.644,.235));
        // Knotted silk and two tails travel backward, avoiding the outline of the face.
        loft(b,0,7,.88,DEEP,r(-.279,3.548,-.153,.062,.057),r(-.295,3.612,-.161,.09,.07),r(-.281,3.672,-.151,.057,.061));
        P[] a={p(-.315,3.630,-.166),p(-.409,3.570,-.23),p(-.497,3.493,-.30),p(-.594,3.509,-.363),p(-.667,3.535,-.405)};
        P[] c={p(-.323,3.570,-.15),p(-.399,3.470,-.222),p(-.499,3.410,-.284),p(-.597,3.458,-.345),p(-.659,3.520,-.395)};
        band(b,0,SILK,a,c);
        curve(b,0,.010,0x8CA486,c);
        P[] d={p(-.264,3.586,-.202),p(-.329,3.392,-.297),p(-.426,3.245,-.337),p(-.512,3.186,-.360)};
        P[] e={p(-.325,3.591,-.197),p(-.409,3.416,-.272),p(-.478,3.279,-.323),p(-.552,3.227,-.351)};
        band(b,0,DEEP,d,e);
    }

    private static void beard(Builder b) {
        // A single heavy mass descends from the jaw. Two smaller locks break the outline.
        Ring[] mane={
            r(-.119,2.243,.398,.065,.043),r(-.106,2.32,.418,.108,.068),
            r(-.074,2.45,.423,.157,.089),r(-.047,2.64,.418,.198,.107),r(-.019,2.81,.372,.220,.122),
            r(0,2.972,.295,.236,.120),r(0,3.068,.221,.235,.126),r(0,3.120,.174,.208,.102)
        };
        loft(b,0,12,.87,INK,mane);
        // The ends release at different lengths and turn through different depth planes.
        // Each root laps beneath the main fall, so the silhouette divides only below the breast.
        loft(b,0,7,.93,0x2C3836,r(-.117,1.977,.337,.009,.010),r(-.148,2.035,.362,.034,.027),
                r(-.151,2.132,.400,.053,.046),r(-.120,2.247,.421,.068,.058),
                r(-.087,2.378,.429,.071,.057),r(-.083,2.461,.426,.056,.047));
        loft(b,0,7,.94,0x35413D,r(-.207,2.080,.351,.009,.008),r(-.217,2.158,.370,.026,.026),
                r(-.203,2.265,.398,.043,.039),r(-.177,2.365,.417,.054,.045),
                r(-.149,2.480,.420,.061,.049));
        loft(b,0,7,.94,0x2A3634,r(-.048,2.101,.403,.008,.009),r(-.041,2.156,.421,.026,.026),
                r(-.054,2.261,.445,.049,.042),r(-.040,2.378,.459,.057,.043),r(-.019,2.486,.452,.051,.039));
        for(int s:new int[]{-1,1}) {
            Ring[] cheek={
                r(s*.276,3.084,.132,.057,.059),r(s*.278,3.148,.128,.053,.071),
                r(s*.294,3.243,.104,.041,.062),r(s*.303,3.343,.087,.034,.057),
                r(s*.309,3.495,.042,.024,.047),r(s*.295,3.535,.024,.022,.039)
            };
            loft(b,0,6,.97,HAIR,cheek);
            Ring[] lock={
                r(s*.193-.096,2.247+(s>0?.114:0),.347,.012,.015),
                r(s*.187-.074,2.430,.401,.043,.039),r(s*.172-.020,2.604,.404,.060,.053),
                r(s*.207-.004,2.803,.344,.066,.068),r(s*.217,2.966,.257,.076,.074),
                r(s*.234,3.092,.178,.075,.082),r(s*.248,3.181,.140,.058,.067)
            };
            loft(b,0,7,.94,HAIR,lock);
            curve(b,0,.008,STRAND,on(lock,.94,lock[5].x,3.089,.010),on(lock,.94,lock[4].x,2.969,.010),
                    on(lock,.94,lock[3].x,2.807,.010),on(lock,.94,lock[2].x,2.604,.010),
                    on(lock,.94,lock[1].x,2.433,.010),on(lock,.94,lock[0].x,lock[0].y+.010,.007));
            // Thick moustache joins the cheeks in two relaxed arcs, leaving a glimpse of the mouth.
            P[] whisk={p(s*.030,3.17,.288),p(s*.081,3.161,.305),p(s*.142,3.142,.298),
                    p(s*.195,3.116,.274),p(s*.218,3.068,.261),p(s*.212,3.020,.269)};
            tube(b,0,6,HAIR,whisk,new double[]{.010,.031,.032,.029,.023,.011},
                    new double[]{.010,.025,.029,.021,.019,.011});
            curve(b,0,.009,0x827B68,whisk[0].add(p(0,.009,.01)),whisk[1].add(p(0,.012,.021)),
                    whisk[2].add(p(0,.012,.025)),whisk[3].add(p(0,.008,.022)));
        }
        // Broad interrupted silk reflections describe the twist, with the bright crest off centre.
        beardFold(b,mane,0x3B4842,new double[][]{{3.051,-.096,.004},{2.968,-.075,.019},{2.874,-.077,.029},
                {2.758,-.107,.031},{2.657,-.128,.029},{2.529,-.120,.023},{2.438,-.133,.015},{2.365,-.159,.003}});
        beardFold(b,mane,0x47514A,new double[][]{{2.987,.065,.003},{2.916,.082,.016},{2.811,.084,.024},
                {2.708,.057,.026},{2.603,.011,.023},{2.504,-.008,.021},{2.387,-.006,.009},{2.337,-.023,.003}});
        beardFold(b,mane,0x37453F,new double[][]{{2.815,.004,.004},{2.722,-.018,.015},{2.62,-.049,.026},
                {2.508,-.061,.025},{2.404,-.069,.022},{2.297,-.111,.013},{2.249,-.127,.003}});
    }

    private static void beardFold(Builder b,Ring[] mane,int color,double[][] knots) {
        P[] left=new P[knots.length],ridge=new P[knots.length],right=new P[knots.length];
        for(int i=0;i<knots.length;i++) {
            double y=knots[i][0],x=knots[i][1],width=knots[i][2];
            left[i]=on(mane,.87,x-width,y,.011);
            ridge[i]=on(mane,.87,x+width*.28,y,.019);
            right[i]=on(mane,.87,x+width,y,.011);
        }
        band(b,0,color,left,ridge);
        band(b,0,0x303D38,ridge,right);
    }

    private static P p(double x,double y,double z) { return new P(x,y,z); }
    private static Ring r(double x,double y,double z,double rx,double rz) { return new Ring(x,y,z,rx,rz); }

    private static P face(double x,double y,double lift) { return on(FACE,.81,x,y,lift); }

    private static P on(Ring[] levels,double exponent,double x,double y,double lift) {
        int j=0;
        while(j+2<levels.length && y>levels[j+1].y) j++;
        Ring a=levels[j],b=levels[j+1];
        double f=Math.max(0,Math.min(1,(y-a.y)/(b.y-a.y)));
        double cx=a.x+(b.x-a.x)*f, cz=a.z+(b.z-a.z)*f;
        double rx=a.rx+(b.rx-a.rx)*f, rz=a.rz+(b.rz-a.rz)*f;
        double side=Math.min(1,Math.abs((x-cx)/rx));
        double front=Math.pow(Math.max(0,1-Math.pow(side,2/exponent)),exponent/2);
        return p(x,y,cz+rz*front+lift);
    }

    // Rounded-square rings produce broad lit planes and a continuous silhouette in profile.
    private static void loft(Builder b,int group,int n,double exponent,int color,Ring... rings) {
        P[][] loops=new P[rings.length][n];
        for(int i=0;i<rings.length;i++) {
            Ring r=rings[i];
            for(int j=0;j<n;j++) {
                double t=2*Math.PI*j/n, sx=Math.sin(t),sz=Math.cos(t);
                loops[i][j]=p(r.x+r.rx*Math.copySign(Math.pow(Math.abs(sx),exponent),sx),r.y,
                        r.z+r.rz*Math.copySign(Math.pow(Math.abs(sz),exponent),sz));
            }
        }
        shell(b,group,color,loops);
    }

    private static void tube(Builder b,int group,int n,int color,P[] centers,double[] width,double[] depth) {
        P[][] loops=new P[centers.length][n];
        P axis=null;
        for(int i=0;i<centers.length;i++){
            P tangent=centers[Math.min(centers.length-1,i+1)].sub(centers[Math.max(0,i-1)]).unit();
            if(axis==null) axis=Math.abs(tangent.z)<.84?p(0,0,1):p(0,1,0);
            axis=axis.sub(tangent.mul(tangent.dot(axis))).unit();
            P across=tangent.cross(axis).unit();
            for(int j=0;j<n;j++) {
                double t=2*Math.PI*j/n;
                loops[i][j]=centers[i].add(across.mul(width[i]*Math.cos(t))).add(axis.mul(depth[i]*Math.sin(t)));
            }
        }
        shell(b,group,color,loops);
    }

    private static void shell(Builder b,int g,int color,P[][] loop) {
        int n=loop[0].length, last=loop.length-1;
        for(int j=0;j<n;j++) {
            int k=(j+1)%n;
            for(int i=0;i<last;i++)
                quad(b,g,color,loop[i][j],loop[i][k],loop[i+1][k],loop[i+1][j]);
        }
        // Convex planar end rings may pair neighbouring fan triangles into the same draw quad.
        int j=1;
        for(;j+2<n;j+=2) {
            quad(b,g,color,loop[0][0],loop[0][j+2],loop[0][j+1],loop[0][j]);
            quad(b,g,color,loop[last][0],loop[last][j],loop[last][j+1],loop[last][j+2]);
        }
        if(j+1<n) {
            tri(b,g,color,loop[0][0],loop[0][j+1],loop[0][j]);
            tri(b,g,color,loop[last][0],loop[last][j],loop[last][j+1]);
        }
    }

    private static void band(Builder b,int group,int color,P[] edge,P[] border) {
        for(int i=1;i<edge.length;i++) quad(b,group,color,edge[i-1],edge[i],border[i],border[i-1]);
    }

    private static void tri(Builder b,int group,int color,P a,P c,P d) {
        b.plate(group,color,.97,a.x,a.y,a.z,c.x,c.y,c.z,d.x,d.y,d.z);
    }

    private static void quad(Builder b,int group,int color,P a,P c,P d,P e) {
        b.plate(group,color,.97,a.x,a.y,a.z,c.x,c.y,c.z,d.x,d.y,d.z,e.x,e.y,e.z);
    }

    private static double[] coords(P[] points) {
        double[] xyz=new double[points.length*3];
        for(int i=0;i<points.length;i++) {
            xyz[i*3]=points[i].x; xyz[i*3+1]=points[i].y; xyz[i*3+2]=points[i].z;
        }
        return xyz;
    }

    private static void line(Builder b,int group,double width,int color,P... points) { b.path(group,width,color,coords(points)); }
    private static void curve(Builder b,int group,double width,int color,P... points) { b.curve(group,width,color,coords(points)); }
}
