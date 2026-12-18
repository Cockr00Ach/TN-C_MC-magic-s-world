package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Builder;

/** Guan Yu in a windblown green battle robe, lifting the Green Dragon Crescent Blade. */
public final class WarriorGuanMotif {
    private static final int INK = 0x252D31, HAIR = 0x394348, HAIR_LIGHT = 0x637078;
    private static final int ROBE = 0x216658, SILK = 0x37816C, FOLD = 0x193F40;
    private static final int VERMILION = 0xB6503C, OCHRE = 0x86382C, CHEEK = 0xD07350;
    private static final int BRASS = 0xB28046, GOLD = 0xD7AE67, EDGE = 0xFFE4A1;
    private static final int STEEL = 0x83B7AF, KEEN = 0xDCF3DE;
    private static final double SURFACE = .86;

    private record P(double x, double y, double z) {}

    private WarriorGuanMotif() {}

    public static WarriorLineMotifs.Model build() {
        var b = new Builder();
        robe(b);
        armor(b);
        face(b);
        headdress(b);
        beard(b);
        handsAndBlade(b);
        return b.build();
    }

    // The apparition keeps the sculpted face in shadow. Only a few ridges catch light.
    // Garment panels fade into separate airborne brush strokes below the belt.
    static WarriorLineMotifs.Model apparition(WarriorLineMotifs.Model original) {
        var pen=new Builder();
        for(var f:original.plates()){
            var p=f.points();
            double x=0,y=0,z=0;
            for(var v:p){x+=v.x;y+=v.y;z+=v.z;}
            x/=p.size(); y/=p.size(); z/=p.size();
            boolean hair=f.color()==HAIR || f.color()==INK || f.color()==0x293534 || f.color()==0x3C4747;
            boolean beard=hair && y<3.22 && z>.28;
            boolean face=y>=2.96 && y<3.56 && Math.abs(x)<.32 && f.group()==0;
            int group=beard?3:f.group();
            double alpha=face?.88:hair?.79:f.group()==1?.47:y>2.32?.58:.33;
            if(y<1.72 && group==0)continue;
            int pigment=hair?0x061a20:f.color();
            if(!hair && face && z>.25) pigment=x<0?0x8d3930:0xb84e35;
            double[] coords=new double[p.size()*3];int i=0;
            for(var v:p){coords[i++]=v.x;coords[i++]=v.y;coords[i++]=v.z;}
            pen.plate(group,pigment,alpha,coords);
        }
        for(var line:original.strokes()){
            var first=line.points().get(0);
            if(first.y<1.72 && line.group()==0)continue;
            if(first.y>3 && Math.abs(first.x)<.31 && first.z>.28 && first.y<3.51)continue;
            var pts=line.points().stream().map(v->p(v.x,v.y,v.z)).toArray(P[]::new);
            int pigment=line.group()==1 && line.color()==KEEN?0xfff6dd:
                    line.color()==GOLD?0xc39552:line.color()==INK?0x152127:0x68cdae;
            line(pen,line.group(),line.width()*1.14,pigment,pts);
        }
        int jade=0x48c6a2, deep=0x177d73, gold=0xfff6dd;
        for(int s:new int[]{-1,1}){
            // Raised outer brow, hooded eye, projecting cheek and split moustache.
            curve(pen,0,.039,0x100f15,p(s*.026,3.351,.49),p(s*.13,3.397,.47),
                    p(s*.221,3.414,.419),p(s*.31,3.478,.302));
            curve(pen,0,.016,gold,p(s*.052,3.306,.491),p(s*.123,3.32,.476),
                    p(s*.193,3.336,.444),p(s*.265,3.372,.381));
            curve(pen,0,.012,0xeb9360,p(s*.087,3.245,.468),p(s*.209,3.269,.414),p(s*.271,3.308,.36));
            curve(pen,0,.026,0x08181c,p(s*.004,3.146,.51),p(s*.114,3.142,.48),
                    p(s*.233,3.069,.42),p(s*.303,3.071,.317));
            curve(pen,0,.018,0x9cdbbd,p(s*.26,3.54,.23),p(s*.323,3.707,.13),p(-.08,3.867,-.085));
            curve(pen,0,.024,gold,p(0,3.558,.38),p(s*.058,3.62,.37),p(0,3.706,.34));
            // Layered floating pauldrons with a swept point and a cloud-hook edge.
            for(int j=0;j<3;j++){
                double h=2.9-j*.135,u=.96+.068*j;
                tri(pen,0,0x153e42,p(s*.4,h,.21),p(s*u,h+.04,.06),p(s*.81,h-.21,.17));
                curve(pen,0,.026,j==0?0xf2c376:jade,p(s*.32,h-.01,.23),p(s*.61,h+.057,.26),
                        p(s*.86,h,.18),p(s*u,h+.07,.06));
                curve(pen,0,.016,0xb38f59,p(s*u,h+.06,.06),p(s*.83,h-.15,.19),p(s*.69,h-.17,.25));
            }
            curve(pen,0,.032,deep,p(s*.49,2.76,.21),p(s*.36,2.43,.32),p(-s*.06,1.86,.41));
        }
        curve(pen,0,.013,0xffab75,p(-.018,3.352,.487),p(-.052,3.207,.534),p(.019,3.18,.52));
        // Beard strands comb together at the chin and separate in a crosswind.
        for(int j=-4;j<=4;j++){
            double x=j*.048, end=1.75+.145*Math.abs(j);
            curve(pen,3,j%3==0?.021:.012,j%3==0?0x629c8d:0x296157,
                    p(x,3.066,.479),p(x*1.14,2.823,.54),p(x-.067,2.49,.56),
                    p(x*.75-.19,end+.24,.5),p(x*.74-.53,end,.36));
        }
        // Asymmetric folds blow off the silhouette, leaving the lower figure open.
        for(int j=0;j<7;j++){
            double x=-.49+.163*j, h=.17+.095*j;
            curve(pen,2,.065+.012*(j%3),j%2==0?deep:jade,p(x,1.795,.27),
                    p(x*1.18-.08,1.36,.38),p(x*1.39-.42,h+.37,.18),
                    p(x*1.65-1.17,h,-.31),p(x*1.51-1.78,h+.27,-.65));
        }
        for(int i=0;i<4;i++){
            double h=2.83-i*.16;
            curve(pen,2,.08-i*.012,i%2==0?jade:deep,p(-.44,h,-.06),p(-1.08,h-.06,-.22),
                    p(-1.75,h+.21-i*.09,-.49),p(-2.36,h-.09-i*.21,-.83),p(-2.62+i*.21,h-.52-i*.31,-.72));
        }
        curve(pen,2,.039,jade,p(-.22,3.62,-.11),p(-.83,3.56,-.25),p(-1.24,3.79,-.51),p(-1.91,3.61,-.83));
        curve(pen,2,.021,0xe09345,p(-.45,1.89,.14),p(-1.17,1.47,.15),p(-1.89,1.71,-.06),p(-2.57,1.32,-.37));
        // A broken moon behind the crown, interrupted before the weapon and face.
        for(int i=0;i<3;i++){
            P[] arc=new P[20];
            for(int j=0;j<20;j++){
                double a=.15+i*.93+j*.041,r=1.011+.032*i;
                arc[j]=p(Math.cos(a)*r,3.08+r*Math.sin(a),-.56);
            }
            line(pen,0,.013,0xe3b265,arc);
        }
        return pen.build();
    }

    private static void robe(Builder b) {
        // The diagonal hem is lost into the apparition; there are no outlined empty boots.
        P collar = p(-.06, 2.99, .12), waist = p(.06, 1.78, .29);
        P left = p(-.71, 2.71, .19), right = p(.63, 2.74, .14);
        P armpit = p(-.53, 2.02, .08), rightHip = p(.48, 1.71, .02);
        P leftHip = p(-.45, 1.73, .11), lHem = p(-.77, .41, .12);
        P centerHem = p(.08, .12, .38), rHem = p(.55, .68, .14);
        tri(b, 0, ROBE, collar, left, waist);
        tri(b, 0, FOLD, left, armpit, waist);
        tri(b, 0, SILK, collar, waist, right);
        tri(b, 0, ROBE, right, waist, rightHip);
        tri(b, 0, SILK, armpit, leftHip, waist);
        tri(b, 0, FOLD, leftHip, lHem, waist);
        tri(b, 0, ROBE, waist, lHem, centerHem);
        tri(b, 0, SILK, waist, centerHem, rHem);
        tri(b, 0, FOLD, waist, rHem, rightHip);
        P nape = p(-.03,2.94,-.22), back = p(.04,1.70,-.41);
        P sweep = p(-1.13,.66,-.53), trailing = p(-.46,.16,-.64);
        tri(b,0, FOLD, nape, back, right);
        tri(b,0, ROBE, right, back, rightHip);
        tri(b,0, FOLD, rightHip, back, rHem);
        tri(b,0, ROBE, rHem, back, trailing);
        tri(b,0, FOLD, trailing, centerHem, rHem);
        tri(b,0, SILK, nape,left,back);
        tri(b,0, ROBE,left,sweep,back);
        tri(b,0, FOLD,left,lHem,sweep);
        tri(b,0, SILK,back,sweep,trailing);
        // A second, shorter surcoat crosses from the right shoulder to the left hip.
        var lapel = new P[]{p(.37,2.8,.23),p(.21,2.51,.31),p(-.12,2.12,.35),p(-.43,1.87,.22)};
        var lining = new P[]{p(.45,2.77,.21),p(.31,2.48,.30),p(-.02,2.10,.35),p(-.34,1.84,.25)};
        band(b,0,BRASS,lapel,lining);
        line(b,0,.012,EDGE,lapel);
        curve(b,0,.021,GOLD,left,p(-.77,2.00,-.01),p(-.88,1.42,-.23),sweep);
        line(b,0,.016,0x7ABDA3,sweep,p(-.74,.54,-.55),trailing);
        curve(b,0,.015,0xA5C6A2,p(-.31,1.64,.28),p(-.37,1.19,.29),p(-.61,.70,.21),lHem);
        line(b,0,.019,GOLD,lHem,p(-.37,.33,.27),centerHem,p(.33,.45,.29),rHem);
        curve(b,0,.013,0x9CC9A4,p(.20,1.59,.34),p(.11,1.09,.44),p(.09,.65,.45),centerHem);
        // Narrow red belt, offset bronze buckle and a long split brocade tab.
        P[] beltTop = {p(-.49,1.96,.13),p(-.14,1.91,.35),p(.25,1.90,.34),p(.50,1.95,.09)};
        P[] beltLow = {p(-.47,1.83,.13),p(-.14,1.76,.35),p(.25,1.76,.34),p(.48,1.82,.09)};
        band(b,0,OCHRE,beltTop,beltLow);
        line(b,0,.017,GOLD,beltTop);
        P buckle = p(.02,1.84,.40);
        tri(b,0,BRASS,p(-.11,1.85,.36),buckle,p(.02,1.94,.36));
        tri(b,0,GOLD,p(.02,1.94,.36),buckle,p(.14,1.85,.36));
        tri(b,0,BRASS,p(.14,1.85,.36),buckle,p(.02,1.74,.36));
        tri(b,0,GOLD,p(.02,1.74,.36),buckle,p(-.11,1.85,.36));
        // Jacquard border follows the two front planes. The cloud heads have a
        // darker couched thread beside the metallic line, leaving silk between repeats.
        curve(b,0,.013,0x779A79,p(.16,1.67,.33),p(.28,1.43,.32),p(.36,1.22,.30),
                p(.41,1.05,.26),p(.38,.98,.26),p(.31,1.01,.31));
        curve(b,0,.011,GOLD,p(.20,1.46,.35),p(.31,1.34,.32),p(.36,1.22,.305),
                p(.33,1.17,.316),p(.27,1.21,.335));
        curve(b,0,.012,0xA9B593,p(-.31,.62,.255),p(-.42,.63,.238),p(-.51,.59,.219),
                p(-.52,.53,.214),p(-.46,.51,.228),p(-.43,.55,.238));
        curve(b,0,.014,BRASS,p(-.69,.48,.163),p(-.40,.44,.249),p(-.17,.33,.332),p(.073,.21,.37));
        line(b,0,.010,0x8FAF92,p(.11,.22,.366),p(.28,.45,.30),p(.46,.67,.22));
        // Two raised folds catch a broken rim of light on the far side of the tabard.
        tri(b,0,0x316B5C,p(.35,1.62,.23),p(.49,1.52,.13),p(.44,.95,.21));
        tri(b,0,0x27544F,p(.49,1.52,.13),p(.52,.70,.16),p(.44,.95,.21));
        P[] tabL = {p(.16,1.80,.36),p(.18,1.47,.42),p(.27,1.11,.43)};
        P[] tabR = {p(.32,1.81,.33),p(.33,1.49,.38),p(.40,1.23,.39)};
        band(b,0,0x8D4938,tabL,tabR);
        line(b,0,.010,GOLD,tabR);
    }

    private static void armor(Builder b) {
        // Three overlapping lames, each with a front crest and a visible swept-back tip.
        for (int side : new int[]{-1,1}) {
            for (int row=0; row<3; row++) {
                double y=2.88-row*.125, x=.50+row*.052;
                P root=p(side*(x-.22),y-.01,.12);
                P crest=p(side*(x+.02),y+.025,.26);
                P edge=p(side*(x+.31),y-.11,.16);
                P tooth=p(side*(x+.26),y-.23,.18);
                P under=p(side*(x-.04),y-.13,.23);
                P rear=p(side*(x+.20),y-.06,-.24);
                tri(b,0,row==0?BRASS:0x927348,root,crest,under);
                tri(b,0,row==0?0xC19759:BRASS,crest,edge,under);
                tri(b,0,0x796447,edge,tooth,under);
                tri(b,0,0x655A40,rear,edge,crest);
                tri(b,0,FOLD,root,rear,crest);
                line(b,0,row==0?.017:.010,GOLD,root,crest,edge,tooth);
            }
            P bottom=p(side*.49,2.03,-.01);
            tri(b,0,ROBE,p(side*.58,2.52,.20),p(side*.84,2.49,.05),bottom);
            tri(b,0,FOLD,p(side*.84,2.49,.05),p(side*.77,2.01,-.16),bottom);
        }
        // Gilded rim of the near vambrace; it stops at the wrist, below the beard.
        P[] left = {p(-.79,2.12,.02),p(-.69,2.06,.15),p(-.54,2.15,.26),p(-.40,2.30,.35)};
        P[] right = {p(-.55,2.03,.07),p(-.47,2.08,.20),p(-.40,2.16,.31),p(-.33,2.28,.38)};
        band(b,0,0x697A61,left,right);
        line(b,0,.019,GOLD,left);
        line(b,0,.012,BRASS,right);
    }

    private static void face(Builder b) {
        // The face is faceted around a protruding brow, nose, cheekbones and jaw.
        // Back of the head is hair; it has no bright outline to show through the eyes.
        P top=p(0,3.51,.35), leftTemple=p(-.30,3.46,.23), rightTemple=p(.30,3.46,.23);
        P noseBridge=p(0,3.36,.47), nose=p(0,3.20,.525), philtrum=p(0,3.12,.43);
        P chin=p(-.02,2.94,.32), back=p(0,3.29,-.16);
        for (int s : new int[]{-1,1}) {
            P temple=s<0?leftTemple:rightTemple, cheek=p(s*.27,3.23,.35);
            P jaw=p(s*.21,3.04,.31), ear=p(s*.30,3.28,.085), brow=p(s*.245,3.38,.367);
            P noseWing=p(s*.077,3.182,.46), socket=p(s*.126,3.27,.422);
            tri(b,0,s>0?VERMILION:CHEEK,top,brow,noseBridge);
            tri(b,0,VERMILION,top,temple,brow);
            tri(b,0,0xAA4C3B,brow,socket,noseBridge);
            tri(b,0,0xBC5941,brow,cheek,socket);
            tri(b,0,0xC26048,socket,cheek,noseWing);
            tri(b,0,0xBE5942,noseBridge,socket,noseWing);
            tri(b,0,s>0?0xCF6B4F:0xD67756,noseBridge,noseWing,nose);
            tri(b,0,0x9C4838,nose,noseWing,philtrum);
            tri(b,0,VERMILION,noseWing,cheek,philtrum);
            tri(b,0,s>0?OCHRE:VERMILION,philtrum,cheek,jaw);
            tri(b,0,OCHRE,jaw,chin,philtrum);
            tri(b,0,OCHRE,temple,ear,cheek);
            tri(b,0,0xA85442,ear,jaw,cheek);
            // The temple is covered by a curved sideburn, not a pointed red ear.
            P sideburn=p(s*.304,3.26,.244);
            tri(b,0,HAIR,temple,ear,sideburn);
            tri(b,0,INK,ear,p(s*.252,3.05,.266),sideburn);
            tri(b,0,INK,temple,back,ear);
            tri(b,0,HAIR,ear,back,jaw);
            // A blade-shaped dark brow and narrow pale eye with an ink pupil.
            P inner=p(s*.042,3.335,.468), middle=p(s*.15,3.385,.431), outer=p(s*.284,3.407,.330);
            tri(b,0,INK,inner,middle,p(s*.121,3.327,.447));
            tri(b,0,INK,middle,outer,p(s*.121,3.327,.447));
            curve(b,0,.012,0xA2764F,inner,middle,outer);
            curve(b,0,.013,0xF6BD92,p(s*.066,3.307,.465),p(s*.139,3.321,.444),
                    p(s*.203,3.334,.402),p(s*.252,3.35,.372));
            line(b,0,.014,INK,p(s*.127,3.313,.455),p(s*.143,3.321,.452));
            line(b,0,.010,0xDC8563,p(s*.23,3.275,.384),p(s*.28,3.295,.337));
        }
        line(b,0,.012,0xE19568,p(-.012,3.32,.48),nose,p(-.055,3.176,.485));
    }

    private static void headdress(Builder b) {
        P top=p(-.08,3.86,-.085), brow=p(0,3.62,.32), fold=p(-.095,3.73,.26);
        P back=p(.02,3.60,-.28);
        for (int s : new int[]{-1,1}) {
            P corner=p(s*.34,3.57,.16), outer=p(s*.29,3.76,-.01);
            P temple=p(s*.31,3.47,.24), base=p(0,3.50,.37);
            tri(b,0,s<0?SILK:ROBE,top,fold,outer);
            tri(b,0,s<0?ROBE:SILK,fold,brow,corner);
            tri(b,0,ROBE,fold,corner,outer);
            tri(b,0,FOLD,outer,back,top);
            tri(b,0,FOLD,corner,back,outer);
            tri(b,0,0x264F4A,brow,temple,base);
            tri(b,0,ROBE,brow,corner,temple);
            line(b,0,.019,GOLD,corner,brow);
            line(b,0,.010,0x8FB9A0,outer,top);
            curve(b,0,.013,0x6DAE8A,corner,p(s*.18,3.66,.27),p(-.02,3.715,.26));
        }
        P gem=p(0,3.609,.352);
        tri(b,0,BRASS,p(-.075,3.625,.316),gem,p(0,3.681,.304));
        tri(b,0,GOLD,p(0,3.681,.304),gem,p(.075,3.625,.316));
        tri(b,0,0x9FD8AC,p(-.051,3.607,.333),p(.045,3.608,.335),p(0,3.564,.353));
        // Two silk tails lift behind the cap and stream left with the cloak.
        P[] silkTop={p(-.24,3.59,-.18),p(-.47,3.57,-.25),p(-.71,3.39,-.30),p(-.98,3.34,-.36)};
        P[] silkLow={p(-.25,3.51,-.16),p(-.48,3.46,-.23),p(-.71,3.30,-.27),p(-.96,3.32,-.34)};
        band(b,0,SILK,silkTop,silkLow);
        curve(b,0,.017,0xA2C4A2,silkTop);
        tri(b,0,ROBE,p(-.28,3.55,-.21),p(-.42,3.43,-.30),p(-.72,3.12,-.45));
        line(b,0,.012,GOLD,p(-.30,3.54,-.21),p(-.46,3.39,-.30),p(-.72,3.12,-.45));
    }

    private static void beard(Builder b) {
        // Each lock has a central ridge and a tapered tip. The center lock sits in
        // front of the two side locks; its ink body separates the gilt filaments.
        lock(b,0,HAIR,INK,new P[]{p(-.29,3.22,.31),p(-.30,2.97,.36),p(-.28,2.68,.40),p(-.36,2.43,.39)},
                new double[]{.045,.084,.077,.046},p(-.52,2.27,.34));
        lock(b,0,HAIR,INK,new P[]{p(.27,3.21,.31),p(.25,2.94,.37),p(.21,2.67,.42),p(.11,2.39,.45)},
                new double[]{.042,.083,.078,.046},p(-.02,2.18,.41));
        lock(b,0,0x3C4747,0x293534,new P[]{p(0,3.069,.414),p(-.012,2.89,.466),
                p(-.042,2.68,.494),p(-.11,2.46,.51),p(-.225,2.17,.47)},
                new double[]{.169,.202,.189,.148,.077},p(-.384,1.98,.405));
        for (int s:new int[]{-1,1}) {
            P[] top={p(s*.016,3.156,.479),p(s*.11,3.15,.452),p(s*.21,3.105,.407)};
            P[] low={p(s*.012,3.121,.482),p(s*.12,3.084,.455),p(s*.218,3.045,.410)};
            band(b,0,INK,top,low);
            curve(b,0,.014,BRASS,top[0],top[1],top[2],p(s*.27,3.06,.365));
        }
        line(b,0,.011,0xBD7353,p(-.073,3.087,.456),p(0,3.079,.470),p(.061,3.089,.459));
        curve(b,0,.010,0x83948A,p(.069,2.99,.483),p(.086,2.78,.519),p(.029,2.58,.541),p(-.071,2.36,.531));
    }

    private static void lock(Builder b,int group,int light,int shadow,P[] ridge,double[] width,P tip) {
        P[] left=new P[ridge.length],right=new P[ridge.length];
        for(int i=0;i<ridge.length;i++) {
            P c=ridge[i];
            left[i]=p(c.x-width[i],c.y,c.z-.042);
            right[i]=p(c.x+width[i],c.y+.011,c.z-.039);
        }
        band(b,group,light,left,ridge);
        band(b,group,shadow,ridge,right);
        int last=ridge.length-1;
        tri(b,group,light,left[last],ridge[last],tip);
        tri(b,group,shadow,ridge[last],right[last],tip);
        P[] highlight=java.util.Arrays.copyOf(ridge,ridge.length+1);
        highlight[ridge.length]=tip;
        curve(b,group,.014,0xAD9667,highlight);
        curve(b,group,.011,HAIR_LIGHT,left);
    }

    private static void handsAndBlade(Builder b) {
        // Left hand is visible supporting the beard. The blade assembly is rigid
        // about the original right elbow pivot (.65, 2.15, 0).
        tri(b,0,CHEEK,p(-.45,2.32,.35),p(-.36,2.45,.44),p(-.20,2.47,.48));
        tri(b,0,VERMILION,p(-.45,2.32,.35),p(-.20,2.47,.48),p(-.31,2.33,.45));
        line(b,0,.012,0xE4AE78,p(-.41,2.38,.39),p(-.32,2.46,.47),p(-.22,2.47,.48));
        // Enclose the elbow and hand so the shaft is visibly held through the swing.
        P[] armA={p(.60,2.19,-.07),p(.72,2.16,-.12),p(.76,2.07,.025),p(.62,2.08,.09)};
        P[] armB={p(.80,2.26,-.015),p(.85,2.20,-.06),p(.88,2.13,.08),p(.80,2.17,.15)};
        P[] cuff={p(.99,2.29,.06),p(1.01,2.23,.00),p(1.04,2.18,.13),p(.98,2.22,.20)};
        sleeve(b,1,ROBE,armA,armB);
        sleeve(b,1,0x987A4E,armB,cuff);
        line(b,1,.017,GOLD,armA[0],armB[0],cuff[0]);
        line(b,1,.012,BRASS,cuff[0],cuff[1],cuff[2],cuff[3],cuff[0]);
        P[] fistA={p(.98,2.34,.044),p(.99,2.31,-.01),p(1.00,2.20,.053),p(.97,2.22,.15)};
        P[] fistB={p(1.15,2.36,.14),p(1.19,2.31,.06),p(1.20,2.19,.13),p(1.135,2.23,.22)};
        sleeve(b,1,CHEEK,fistA,fistB);
        tri(b,1,VERMILION,fistB[0],fistB[1],fistB[2]);
        tri(b,1,CHEEK,fistB[0],fistB[2],fistB[3]);
        curve(b,1,.014,0xF0AD77,fistA[0],p(1.09,2.36,.11),fistB[0],fistB[1]);
        line(b,1,.011,OCHRE,p(1.05,2.255,.178),p(1.145,2.265,.199));
        line(b,1,.010,OCHRE,p(1.03,2.28,.15),p(1.15,2.286,.177));

        P[] haft={p(.23,.60,-.09),p(.62,1.37,.015),p(1.08,2.26,.11),p(1.56,3.10,.15),p(1.65,3.25,.16)};
        P[][] rings=new P[haft.length][4];
        for(int i=0;i<haft.length;i++) {
            P h=haft[i];
            rings[i]=new P[]{p(h.x-.035,h.y+.020,h.z),p(h.x,h.y,h.z+.040),
                    p(h.x+.035,h.y-.020,h.z),p(h.x,h.y,h.z-.040)};
            if(i>0) sleeve(b,1,0x705439,rings[i-1],rings[i]);
        }
        line(b,1,.014,0xCAB183,rings[0][0],rings[1][0],rings[2][0],rings[3][0],rings[4][0]);
        for(int i:new int[]{0,1,3,4}) line(b,1,.019,GOLD,rings[i][0],rings[i][1],rings[i][2]);
        // The cutting edge bows away from the concave back. The paired ridges
        // make a thick spine and keep a crescent silhouette from oblique views.
        P foot=p(1.63,3.19,.16), tip=p(2.76,4.18,.115);
        P[] cutting={p(1.79,3.145,.165),p(2.11,3.205,.17),p(2.39,3.39,.16),
                p(2.57,3.635,.15),p(2.69,3.91,.139)};
        P[] spine={p(1.56,3.42,.165),p(1.59,3.59,.165),p(1.89,3.49,.17),
                p(2.14,3.62,.155),p(2.43,3.84,.14)};
        P[] bevel={p(1.75,3.26,.215),p(1.96,3.34,.24),p(2.18,3.46,.25),
                p(2.38,3.62,.215),p(2.55,3.84,.185)};
        P[] underside=new P[bevel.length];
        for(int i=0;i<bevel.length;i++) underside[i]=p(bevel[i].x,bevel[i].y,bevel[i].z-.10);
        band(b,1,0x97C5BA,bevel,cutting);
        band(b,1,0x608982,spine,bevel);
        band(b,1,0x5F8D86,cutting,underside);
        band(b,1,0x436C68,underside,spine);
        tri(b,1,0x8BB1A5,foot,cutting[0],bevel[0]);
        tri(b,1,0x63847C,foot,bevel[0],spine[0]);
        int end=bevel.length-1;
        tri(b,1,0xB2D8C6,cutting[end],tip,bevel[end]);
        tri(b,1,0x709D93,bevel[end],tip,spine[end]);
        tri(b,1,0x81B4AB,spine[end],tip,underside[end]);
        tri(b,1,0x638E86,underside[end],tip,cutting[end]);
        curve(b,1,.022,KEEN,foot,cutting[0],cutting[1],cutting[2],cutting[3],cutting[4],tip);
        line(b,1,.014,0x94B3A1,foot,spine[0],spine[1],spine[2],spine[3],spine[4],tip);
        curve(b,1,.014,0xBCD4BB,bevel);
        curve(b,1,.010,0xA8864D,p(1.66,3.38,.197),p(1.75,3.43,.189),
                p(1.82,3.39,.213),p(1.79,3.355,.217),p(1.74,3.37,.21));
        // Hairs of the red horsehair tassel fall clear of the hand.
        P knot=p(1.62,3.18,.17);
        tri(b,1,0x984637,knot,p(1.75,3.09,.15),p(1.89,2.78,.20));
        tri(b,1,0xBB6246,knot,p(1.86,3.025,.18),p(2.06,2.94,.23));
        curve(b,1,.013,VERMILION,knot,p(1.77,3.13,.16),p(1.92,2.99,.20),p(2.06,2.94,.23));
    }

    private static void sleeve(Builder b,int group,int color,P[] start,P[] end) {
        for (int i=0;i<4;i++) {
            int next=(i+1)%4;
            tri(b,group,color,start[i],end[i],end[next]);
            tri(b,group,color,start[i],end[next],start[next]);
        }
    }

    private static P p(double x,double y,double z) { return new P(x,y,z); }

    private static void tri(Builder b,int group,int color,P a,P c,P d) {
        b.plate(group,color,SURFACE,a.x,a.y,a.z,c.x,c.y,c.z,d.x,d.y,d.z);
    }

    private static void band(Builder b,int group,int color,P[] upper,P[] lower) {
        for (int i=1;i<upper.length;i++) {
            tri(b,group,color,upper[i-1],upper[i],lower[i]);
            tri(b,group,color,upper[i-1],lower[i],lower[i-1]);
        }
    }

    private static double[] coords(P[] points) {
        double[] out=new double[points.length*3];
        for (int i=0;i<points.length;i++) {
            out[i*3]=points[i].x;
            out[i*3+1]=points[i].y;
            out[i*3+2]=points[i].z;
        }
        return out;
    }

    private static void line(Builder b,int group,double width,int color,P... points) {
        b.path(group,width,color,coords(points));
    }

    private static void curve(Builder b,int group,double width,int color,P... points) {
        b.curve(group,width,color,coords(points));
    }
}
