package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Builder;
import com.tnc.tnc.warrior.WarriorLineMotifs.Model;
import java.util.ArrayList;
import java.util.List;

/** Inked silhouettes with small fields of translucent colour. Local positive Z is forward. */
public final class WarriorForgeMotifs {
    private static final int COPPER = 0xA56B41, BRASS = 0xDCA758, GOLD = 0xFFE5A2;
    private static final int INDIGO = 0x273D56, SLATE = 0x42677A, SILVER = 0xAECBD0, ICE = 0xE1F5E9;
    private static final int PINE = 0x224D42, LEAF = 0x53865B, JADE = 0xA3C787, IVORY = 0xE7E8AC;

    private WarriorForgeMotifs() {}

    private record Point(double x, double y, double z) {
        Point toward(Point p, double t) {
            return new Point(x + (p.x - x) * t, y + (p.y - y) * t, z + (p.z - z) * t);
        }
    }

    private static Point p(double x, double y, double z) { return new Point(x, y, z); }

    private static double[] coords(Point... points) {
        double[] coords = new double[points.length * 3];
        int i = 0;
        for (var point : points) {
            coords[i++] = point.x;
            coords[i++] = point.y;
            coords[i++] = point.z;
        }
        return coords;
    }

    private static void facet(Builder b, int group, int colour, double opacity, Point a, Point c, Point d) {
        b.plate(group, colour, opacity, coords(a, c, d));
    }

    private static void seam(Builder b, int group, double radius, int colour, Point... points) {
        b.path(group, radius, colour, coords(points));
    }

    private static void brush(Builder b, int group, double radius, int colour, Point... points) {
        b.curve(group, radius, colour, coords(points));
    }

    // A pointed, creased surface. The unlit fold on one side gives a broad shape a turning edge.
    private static void fold(Builder b, int group, Point root, Point left, Point tip, Point right,
                             int light, int dark, double opacity) {
        facet(b, group, light, opacity, root, left, tip);
        facet(b, group, dark, opacity, root, tip, right);
    }

    public static Model tortoise() {
        var b = new Builder();
        carveShell(b);
        // Seven domed jade scutes with a brass bevel following the shell curvature.
        for (int i=0;i<7;i++) {
            double angle=i*Math.PI/3, radius=i==0?0:.49;
            double x=radius*Math.cos(angle), z=radius*Math.sin(angle);
            var apex=shellPoint(new Tile(x,z),.17);
            for (int j=0;j<6;j++) {
                double a=(j+.5)*Math.PI/3, c=(j+1.5)*Math.PI/3;
                var u=shellPoint(new Tile(x+.26*Math.cos(a),z+.26*Math.sin(a)),.057);
                var v=shellPoint(new Tile(x+.26*Math.cos(c),z+.26*Math.sin(c)),.057);
                var lip=u.toward(apex,.13);
                facet(b,0,j<3?0x15575B:0x3C9984,.95,apex,lip,v);
                facet(b,0,0xEAB85F,.96,u,lip,v);
            }
        }
        for (int side : new int[]{-1,1}) {
            var cheek=p(-.2+side*.30,.66,1.46+side*.12);
            brush(b,1,.018,0xFFE0A2,cheek,p(-.24+side*.48,.45,1.59),
                    p(-.23+side*.61,.34,1.35),p(-.17+side*.64,.47,1.19));
            fold(b,1,cheek,p(-.18+side*.29,.95,1.32),p(.11+side*.52,1.27,.95),
                    p(-.21+side*.34,.78,1.18),0xEBC16C,0x745135,.93);
        }
        var tailRoot = p(0,.44,-1.19);
        fold(b,0,tailRoot,p(-.24,.37,-1.19),p(.15,.13,-1.75),p(.24,.38,-1.19),0x706246,0x384237,.76);
        brush(b,0,.016,COPPER,p(.24,.38,-1.19),p(.30,.30,-1.43),p(.15,.13,-1.75));
        for (int side : new int[]{-1, 1}) {
            tortoiseFoot(b,side,.56,.89);
            tortoiseFoot(b,side,-.68,-1.02);
        }

        // The head curls out to one side. The dark jaw separates the overhanging hook
        // from the pale brow and leaves a visible mouth notch at viewing distance.
        var neck = p(0,.64,.80);
        var crownHead = p(-.19,1.00,1.40);
        var hook = p(-.56,.69,1.84);
        for (int side : new int[]{-1, 1}) {
            Point cheek = p(-.20 + side * .30,.66,1.46 + side * .12);
            Point brow = p(-.24 + side * .28,.89,1.51 + side * .12);
            Point hinge = p(-.36 + side * .20,.60,1.64 + side * .08);
            Point throat = p(-.13,.47,1.22);
            facet(b,1,0x50604A,.80,neck,crownHead,brow);
            facet(b,1,0x646D4E,.86,crownHead,brow,hook);
            facet(b,1,0x493F35,.84,cheek,hinge,hook);
            facet(b,1,0x87684A,.80,cheek,brow,hook);
            facet(b,1,0x554D38,.78,neck,cheek,throat);
            facet(b,1,0x6A5138,.82,cheek,throat,hinge);
            brush(b,1,.025,BRASS,neck,crownHead.toward(brow,.55),brow,hook);
            seam(b,1,.016,COPPER,throat,hinge,hook);
            brush(b,1,.014,COPPER,neck.toward(cheek,.18),neck.toward(brow,.42),
                    neck.toward(brow,.58),cheek.toward(brow,.33));
            Point pupil = brow.toward(cheek,.33);
            gem(b,1,p(pupil.x+side*.018,pupil.y,pupil.z),.10,.075,.11,0xEDBA6B,0x9B6D35);
            gem(b,1,p(pupil.x+side*.073,pupil.y+.008,pupil.z+.035),.048,.053,.066,0x243128,0x18231D);
            seam(b,1,.014,GOLD,p(pupil.x+side*.108,pupil.y+.03,pupil.z+.04),
                    p(pupil.x+side*.109,pupil.y+.038,pupil.z+.025));
            seam(b,1,.013,0x372D25,cheek.toward(hinge,.30),hinge,p(-.50,.67,1.79));
        }
        return b.build();
    }

    // In plan, the vertebral, costal and marginal scutes tile the entire elliptical
    // carapace. Lift their carved faces onto a dome, recess the edge of every scute
    // and run one brass lip along the forward-facing part of its boundary.
    private record Tile(double x, double z) {}

    private static Point shellPoint(Tile tile,double inset) {
        double r2=tile.x*tile.x+tile.z*tile.z;
        return p(1.18*tile.x,.54+.84*Math.pow(Math.max(0,1-r2),.64)+inset,-.12+1.24*tile.z);
    }

    private static void carveShell(Builder b) {
        List<Tile> seeds=new ArrayList<>();
        for(double z:new double[]{-.67,-.24,.20,.66}) seeds.add(new Tile(0,z));
        for(int side:new int[]{-1,1})
            for(double z:new double[]{-.49,.0,.49}) seeds.add(new Tile(side*(.47-.10*Math.abs(z)),z));
        var rim=new ArrayList<Tile>();
        for(int i=0;i<16;i++) {
            double a=i*Math.PI/8;
            var pt=new Tile(Math.sin(a),Math.cos(a));
            rim.add(pt);
            seeds.add(new Tile(pt.x*.90,pt.z*.90));
        }
        for(int i=0;i<seeds.size();i++) {
            var center=seeds.get(i);
            List<Tile> cell=new ArrayList<>(rim);
            for(var neighbor:seeds) if(neighbor!=center) cell=clip(cell,center,neighbor);
            var heart=shellPoint(center,.035);
            var ring=new Point[cell.size()];
            for(int j=0;j<ring.length;j++) {
                var v=cell.get(j);
                ring[j]=shellPoint(new Tile(.055*center.x+.945*v.x,.055*center.z+.945*v.z),0);
            }
            int[] colours={0x8D7050,0x746748,0x677058,0x97805B,0x61523C};
            for(int j=0;j<ring.length;j++)
                facet(b,0,colours[(i+(j<ring.length/2?0:1))%5],.90,heart,ring[j],ring[(j+1)%ring.length]);
            if(i<10) {
                Point a=ring[0],mid=ring[1],c=ring[2];
                seam(b,0,.015,i<4?BRASS:COPPER,a.toward(heart,.08),mid.toward(heart,.08),c.toward(heart,.08));
                seam(b,0,.012,COPPER,a.toward(heart,.37),mid.toward(heart,.37),c.toward(heart,.37));
            }
        }
        for(int i=0;i<rim.size();i++) {
            var l=rim.get(i);var r=rim.get((i+1)%rim.size());
            var a=shellPoint(l,.015);var d=shellPoint(r,.015);
            var c=p(d.x*.97,.38+.035*r.z,d.z*.97);
            var e=p(a.x*.97,.38+.035*l.z,a.z*.97);
            facet(b,0,0x5C4932,.85,a,d,e);
            facet(b,0,0x66553A,.85,d,c,e);
            if(i%2==0) seam(b,0,.023,BRASS,a,d,shellPoint(rim.get((i+2)%rim.size()),.015));
        }
        seam(b,0,.018,GOLD,p(-.19,1.397,-.03),p(-.18,1.414,-.11),p(.035,1.418,-.12),
                p(.09,1.394,.0),p(.20,1.392,.0));
    }

    private static List<Tile> clip(List<Tile> cell,Tile a,Tile b) {
        double dx=b.x-a.x,dz=b.z-a.z,t=(b.x*b.x+b.z*b.z-a.x*a.x-a.z*a.z)/2;
        var result=new ArrayList<Tile>();
        var prev=cell.get(cell.size()-1);
        for(var curr:cell) {
            double f=dx*prev.x+dz*prev.z-t,g=dx*curr.x+dz*curr.z-t;
            if((f<0)!=(g<0)) {
                double q=f/(f-g);
                result.add(new Tile(prev.x+q*(curr.x-prev.x),prev.z+q*(curr.z-prev.z)));
            }
            if(g<0) result.add(curr);
            prev=curr;
        }
        return result;
    }

    private static void gem(Builder b,int group,Point c,double rx,double ry,double rz,int top,int low) {
        Point[] ring={p(c.x-rx,c.y,c.z),p(c.x,c.y,c.z+rz),p(c.x+rx,c.y,c.z),p(c.x,c.y,c.z-rz)};
        for(int i=0;i<4;i++) {
            facet(b,group,top,.94,ring[i],ring[(i+1)%4],p(c.x,c.y+ry,c.z));
            facet(b,group,low,.92,ring[i],ring[(i+1)%4],p(c.x,c.y-ry,c.z));
        }
    }

    private static void tortoiseFoot(Builder b,int side,double rootZ,double footZ) {
        Point hip=p(side*.73,.52,rootZ), knee=p(side*1.11,.36,footZ-.03),
                heel=p(side*1.32,.18,footZ), toe=p(side*1.27,.08,footZ+.27);
        fold(b,0,hip,p(side*.94,.28,rootZ-.14),heel,knee,0x4C4C36,0x756345,.80);
        fold(b,0,knee,p(side*1.11,.12,footZ+.13),toe,p(side*1.42,.12,footZ+.12),0x877854,0x524D35,.84);
        brush(b,0,.021,BRASS,hip,knee,heel,toe);
        for (int claw = 0; claw < 2; claw++) {
            double x=(1.18 + claw*.14)*side;
            seam(b,0,.014,GOLD,p(x,.16,footZ+.16),p(x+.025*side,.10,footZ+.29),p(x+.07*side,.08,footZ+.33));
        }
    }

    public static Model falcon() {
        var b=new Builder();
        Point tail=p(.03,1.61,-1.46), back=p(0,1.70,-.18), breast=p(0,1.04,.32);
        Point crown=p(-.22,1.65,.88), throat=p(-.18,1.22,.91);
        for(int side:new int[]{-1,1}) {
            Point shoulder=p(.31*side,1.45,.30), hip=p(.20*side,1.51,-.62),
                    face=p(-.18+.21*side,1.52,.93+.055*side), nape=p(-.09+.17*side,1.59,.54);
            fold(b,0,back,hip,breast,shoulder,INDIGO,SLATE,.84);
            facet(b,0,0x557986,.82,shoulder,breast,throat);
            facet(b,0,SLATE,.87,back,shoulder,nape);
            facet(b,0,0x243544,.88,nape,crown,face);
            facet(b,0,0x385263,.88,nape,face,throat);
            facet(b,0,0xD1CAB2,.87,face,throat,p(-.18+.23*side,1.32,.86));
            facet(b,0,0x2C3944,.87,face,p(-.18+.20*side,1.24,.84),p(-.18+.23*side,1.43,.76));
            brush(b,0,.021,SILVER,hip,back,nape,crown);
            seam(b,0,.017,ICE,nape,face,p(-.30+.14*side,1.48,1.01+.04*side));
            Point orbital=p(-.22+side*.246,1.50,.88+.055*side);
            gem(b,0,orbital,.071,.105,.142,0xD5A45A,0xA97947);
            gem(b,0,p(orbital.x+side*.046,orbital.y,orbital.z+.02),.047,.070,.085,0x1A2B36,0x101B27);
            seam(b,0,.015,ICE,p(orbital.x+side*.082,orbital.y+.030,orbital.z+.037),
                    p(orbital.x+side*.084,orbital.y+.039,orbital.z+.018));
            Point baseNose=p(-.32+side*.11,1.51,1.035+side*.03);
            facet(b,0,0x97A5A0,.93,crown,face,baseNose);
            facet(b,0,0xC7BFA7,.91,throat,face,baseNose);
            facet(b,0,0xB69C69,.91,baseNose,throat,p(-.41,1.41,1.14));
            for(int i=0;i<3;i++) {
                double z=.52-i*.16;
                Point stripe=p(side*(.265+i*.013),1.26+.027*i,z);
                facet(b,0,0xA4A79C,.92,stripe,p(stripe.x-side*.038,stripe.y-.10,stripe.z+.035),
                        p(stripe.x-side*.028,stripe.y-.018,stripe.z-.11));
            }
            brush(b,0,.015,SILVER,hip,breast,throat);
            // Tucked kestrel feet show two recurved claws tight under the breast.
            brush(b,0,.014,BRASS,p(side*.14,1.12,.18),p(side*.19,.99,-.02),p(side*.16,1.03,-.19));
            for(int i=0;i<2;i++) {
                Point root=p(side*(.05+i*.09),1.55,-.53), edge=p(side*(.18+i*.18),1.59,-1.15),
                        tip=p(side*(.10+i*.16),1.57,-1.62+i*.13);
                fold(b,0,root,edge,tip,tail,SLATE,INDIGO,.83);
                brush(b,0,.014,SILVER,root,edge,tip);
            }
            falconWing(b,side);
        }
        var beakBase=p(-.32,1.52,1.01);
        var beakEdge=p(-.43,1.44,1.16);
        var beakTip=p(-.43,1.29,1.18);
        gem(b,0,p(-.32,1.48,1.04),.13,.07,.12,0xDBAF61,0x9C774C);
        fold(b,0,beakBase,p(-.42,1.48,.99),beakTip,beakEdge,0xC69861,0x6C543E,.90);
        seam(b,0,.021,GOLD,beakBase,beakEdge,beakTip);
        return b.build();
    }

    private static void falconWing(Builder b,int side) {
        int group=side<0?1:2;
        // A bird cutting across the arrow line: one wrist raised, the other wing
        // dropped. Three broad overlapping primaries, not a fan of parallel rays.
        boolean high=side<0;
        Point root=p(side*.19,1.44,.30), backRoot=p(side*.18,1.47,-.55);
        Point elbow=p(side*.80,high?1.93:1.14,.18), wrist=p(side*1.40,high?2.27:.90,-.04);
        Point fold=p(side*.88,high?1.86:1.12,-.62), edge=p(side*1.14,high?2.05:.98,-.70);
        for (int i=0;i<9;i++) {
            double t=(i%5)*.21+.04;
            var start=i<5?root.toward(elbow,t):elbow.toward(wrist,t);
            var end=p(start.x+side*(.29+.028*i),start.y+(high?.10:-.16),-.88-.06*(i%3));
            var mid=start.toward(end,.48);
            fold(b,group,start,p(mid.x-side*.115,mid.y+.095,mid.z),end,
                    p(mid.x+side*.13,mid.y+.04,mid.z),i%4==0?0xFFD182:0x679FD1,0x223862,.95);
        }
        var eye=p(-.22+side*.246,1.50,.88+.055*side);
        fold(b,0,eye,p(eye.x,1.66,.77),p(eye.x+side*.23,1.79,.28),
                p(eye.x+side*.09,1.55,.68),0xFFCE70,0x71422A,.96);
        facet(b,group,0x597A88,.89,root,elbow,fold);
        facet(b,group,INDIGO,.84,root,fold,backRoot);
        facet(b,group,0x799197,.89,elbow,wrist,edge);
        facet(b,group,SLATE,.87,elbow,edge,fold);
        brush(b,group,.026,ICE,root,elbow,wrist);
        brush(b,group,.016,SILVER,backRoot,fold,edge);
        seam(b,group,.014,SILVER,elbow,wrist.toward(edge,.38),wrist.toward(edge,.78));
        for(int i=0;i<3;i++) {
            double t=i/3.;
            Point quill=wrist.toward(fold,t*.85);
            Point tip=p(side*(1.88-.24*i),high?2.52-.19*i:.08+.23*i,-1.07-.13*i);
            Point vane=p(side*(1.64-.24*i),high?2.37-.19*i:.42+.20*i,-.93-.12*i);
            Point notch=p(side*(1.43-.22*i),high?2.20-.17*i:.74+.13*i,-.85-.09*i);
            fold(b,group,quill,vane,tip,notch,i==1?0x4C7181:SLATE,INDIGO,.89);
            brush(b,group,.017,i==0?ICE:SILVER,quill,vane,tip);
            seam(b,group,.012,SLATE,tip,notch);
        }
    }

    public static Model mantis() {
        var b=new Builder();
        Point abdomen=p(0,.83,-.74), tail=p(.10,.63,-1.34), back=p(0,1.25,-.17),
                neck=p(0,1.95,.28), chin=p(-.06,2.03,.64), brow=p(-.04,2.30,.57);
        for(int side:new int[]{-1,1}) {
            Point flank=p(side*.35,.90,-.73), hip=p(side*.22,1.12,-.20),
                    ridge=p(side*.20,1.48,-.01), collar=p(side*.13,1.88,.28);
            fold(b,0,back,flank,tail,abdomen,side<0?0x5B7848:0x658752,PINE,.85);
            fold(b,0,back,hip,neck,ridge,PINE,LEAF,.86);
            facet(b,0,LEAF,.86,ridge,collar,neck);
            brush(b,0,.021,JADE,tail,flank,back,ridge,collar);
            brush(b,0,.014,0x7FAE75,tail,abdomen,back);
            for(int i=0;i<2;i++) {
                double t=.30 + i*.25;
                Point rib=back.toward(tail,t), lip=back.toward(flank,t*1.17);
                seam(b,0,.012,JADE,p(rib.x,rib.y+.021,rib.z),p(lip.x,lip.y+.025,lip.z),lip.toward(tail,.11));
            }
            // The face is cantilevered from the collar; large separate eyes make its triangle readable.
            Point eye=p(-.045+side*.38,2.27,.49+.045*side);
            Point ear=p(-.045+side*.33,2.20,.40+.045*side);
            Point cheek=p(-.05+side*.20,2.13,.61+.02*side);
            if(side<0) gem(b,0,p(-.015,2.045,.42),.135,.18,.16,0x68894F,PINE);
            facet(b,0,side<0?0x709A59:LEAF,.92,brow,eye,chin);
            facet(b,0,PINE,.86,eye,ear,chin);
            facet(b,0,0x466949,.86,ear,chin,neck);
            Point browTip=p(eye.x+side*.065,eye.y+.035,eye.z+.025);
            fold(b,0,browTip,p(eye.x-.095,eye.y-.025,eye.z+.04),p(eye.x,eye.y-.095,eye.z+.06),
                    p(eye.x+.095,eye.y-.025,eye.z+.04),0xDCCD77,0x799559,.94);
            seam(b,0,.022,JADE,brow,eye,cheek,chin);
            gem(b,0,eye,.130,.115,.16,0xCBD583,0x7D9759);
            gem(b,0,p(eye.x+side*.085,eye.y+.013,eye.z+.054),.055,.057,.072,0x364F40,0x183930);
            seam(b,0,.014,IVORY,p(eye.x+side*.11,eye.y+.050,eye.z+.06),p(eye.x+side*.123,eye.y+.035,eye.z+.063));
            Point socket=p(side*.30,1.65,.30);
            fold(b,0,p(0,1.69,.16),p(side*.22,1.57,.16),socket,p(side*.20,1.79,.22),LEAF,0x6F9458,.96);
            gem(b,0,socket,.113,.115,.135,0x8EA266,0x416D4C);
            brush(b,0,.013,JADE,eye.toward(brow,.56),p(side*.21,2.48,.47),p(side*.41,2.64,.26),p(side*.54,2.70,.09));
            mantisLeg(b,side,p(side*.18,1.17,-.20),p(side*.86,.95,-.77),p(side*1.16,.08,-1.08));
            mantisLeg(b,side,p(side*.18,1.28,-.10),p(side*.95,.92,.10),p(side*1.28,.08,.43));
            mantisArm(b,side);
        }
        return b.build();
    }

    private static void mantisLeg(Builder b,int side,Point hip,Point knee,Point ankle) {
        var tip=p(ankle.x + side*.23,.11,ankle.z+.06);
        facet(b,0,LEAF,.74,hip,knee,p(knee.x-side*.08,knee.y-.13,knee.z+.04));
        facet(b,0,PINE,.82,knee,p(knee.x-side*.08,knee.y-.13,knee.z+.04),ankle);
        brush(b,0,.017,JADE,hip,knee,ankle);
        seam(b,0,.014,JADE,ankle,tip);
        seam(b,0,.012,0x699763,knee,p(knee.x-side*.08,knee.y-.13,knee.z+.04),ankle);
    }

    private static void mantisArm(Builder b,int side) {
        int g=side<0?1:2;
        double reach=side<0?.14:-.10;
        Point shoulder=p(side*.30,1.65,.30), elbow=p(side*.83,1.20,.65+reach),
                wrist=p(side*1.04,2.04,1.01+reach), tip=p(side*.39,1.52,1.30+reach);
        Point elbowWing=p(side*.58,1.32,.73+reach), edge=p(side*.57,1.65,.92+reach),
                spur=p(side*1.20,1.72,1.00+reach), knuckle=p(side*1.07,1.83,1.15+reach);
        for (int i=0;i<4;i++) {
            var base=p(side*.12,1.36-.085*i,-.09);
            var tipWing=p(side*(1.07-.21*i),1.68-.31*i,-1.32-.11*i);
            var mid=base.toward(tipWing,.5);
            fold(b,0,base,p(mid.x+side*.14,mid.y+.12,mid.z),tipWing,
                    p(mid.x-side*.11,mid.y-.13,mid.z),i%2==0?0x92CE58:0x56BD89,0x15554B,.79);
            seam(b,0,.012,0xC2DF7B,base,mid,tipWing);
        }
        fold(b,0,p(-.06+side*.18,2.16,.62),p(-.06+side*.20,2.05,.71),
                p(-.06+side*.035,1.93,.78),p(-.06+side*.07,2.08,.75),0xFFF1B6,0x917135,.97);
        for (int j=0;j<4;j++) {
            var start=elbow.toward(wrist,.19+j*.17);
            fold(b,g,start,p(start.x+side*.14,start.y+.06,start.z),p(start.x+side*.23,
                    start.y+.23,start.z+.06),p(start.x,start.y+.16,start.z+.08),0xABDF62,0x397257,.92);
        }
        // The short upper arm sits behind a thick recurved fighting femur. Its light
        // inner tibia closes back over an open pocket with three widely spaced teeth.
        facet(b,g,0x729254,.91,shoulder,p(side*.37,1.68,.39),elbowWing);
        facet(b,g,0x507A4D,.88,shoulder,p(side*.21,1.57,.27),elbow);
        fold(b,g,shoulder,elbowWing,elbow,p(side*.60,1.36,.42+reach),LEAF,PINE,.92);
        gem(b,g,elbow,.15,.135,.16,0xA4B277,0x47694C);
        gem(b,g,wrist,.11,.14,.14,0x95A96C,LEAF);
        fold(b,g,elbow,edge,wrist,spur,0x6E9457,0x3A6D50,.91);
        fold(b,g,wrist,knuckle,tip,p(side*.51,1.82,1.18+reach),0xCEC589,0x8CA16B,.94);
        brush(b,g,.023,JADE,shoulder,p(side*.62,1.40,.46+reach),elbow);
        brush(b,g,.025,JADE,elbow,spur,wrist);
        seam(b,g,.016,IVORY,elbow,edge,wrist);
        brush(b,g,.026,IVORY,wrist,p(side*.80,1.90,1.16+reach),p(side*.57,1.76,1.26+reach),tip);
        for(int i=0;i<3;i++) {
            double t=.25+i*.21;
            Point root=elbow.toward(edge,Math.min(1,t*1.6));
            Point barb=p(root.x-side*.18,root.y+.13,root.z+.13);
            facet(b,g,0xB5BA77,.87,root,barb,root.toward(wrist,.12));
            seam(b,g,.012,JADE,root,barb);
        }
    }
}
