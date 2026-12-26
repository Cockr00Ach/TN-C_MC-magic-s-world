package com.tnc.tnc.warrior.client;

import static java.lang.Math.*;
import static com.tnc.tnc.warrior.client.WarriorQiMesh.*;

import com.tnc.tnc.warrior.WarriorWaveStyle;

/** Decorative weapon fronts. Coordinates are across/up/forward relative to the actual hit. */
final class WarriorWeaponQi {
    private static final P X=new P(1,0,0), Y=new P(0,1,0), Z=new P(0,0,1);
    private final WarriorQiMesh m;
    private final boolean detail;
    private final double age, open;
    private final int variant, dark, tint, ice, light;

    WarriorWeaponQi(WarriorQiMesh mesh,boolean detail,double age,int core,int shell,int variant) {
        this.m=mesh; this.detail=detail; this.age=age; this.variant=variant;
        open=.46+.54*ease(age/1.6);
        dark=mix(shell,0x090d28,.65);
        tint=shell;
        ice=mix(shell,core,.53);
        light=mix(core,0xffffff,.66);
    }
    void draw(WarriorWaveStyle style,Form form,int hand) {
        switch(style) {
            case SWORD -> filigree(form,hand);
            case SABRE -> sabre(hand,form);
            case GREAT -> mountain(hand,form);
            case GUANDAO -> dragon(hand);
            case HAMMER -> pressure();
            case SPEAR -> lance(hand);
            case HALBERD -> trident(hand);
            case SCYTHE -> eclipse(hand,form);
            case BOW -> feathers();
        }
    }

    @FunctionalInterface private interface Path { P at(double t); }

    // Curved edge, folded coloured face, fullbright bevel and a transparent wake.
    private void blade(Path path,P across,double width,int colour,int shade,int count) {
        int n=detail?count:Math.max(6,count*2/5);
        P last=null,bevel=null,back=null,haze=null;
        double prev=0;
        for(int i=0;i<=n;i++) {
            double u=(double)i/n, k=pow(max(0,sin(PI*u)),.76);
            double pulse=.94+.06*cos(17*u-age*.7+variant);
            P p=path.at(u), d=across.mul(k*width);
            P q=p.add(d.mul(.18)), r=p.add(d), s=p.add(d.mul(1.94*pulse));
            double a=sqrt(k);
            if(i>0) {
                m.band(false,last,p,q,bevel,light,ice,1,.96,prev,a);
                m.band(false,bevel,q,r,back,colour,shade,.94,.68,prev,a);
                m.band(false,back,r,s,haze,shade,shade,.5,0,prev,a);
                m.band(true,last,p,r,back,colour,colour,.73,0,prev,a);
                m.band(true,last,p,p.add(d.mul(-.38)),last.add(bevel.add(last.mul(-1)).mul(-2.1)),
                        ice,colour,.51,0,prev,a);
            }
            last=p; bevel=q; back=r; haze=s; prev=a;
        }
    }
    private void silk(Path path,P axis,double width,int colour,double alpha,int steps) {
        int n=detail?steps:max(5,steps/2);
        P a=path.at(0), w=axis.mul(0);
        for(int i=1;i<=n;i++) {
            double u=(double)i/n;
            P b=path.at(u), v=axis.mul(width*sin(u*PI));
            m.stroke(a,b,w,v,colour,alpha);
            a=b; w=v;
        }
    }
    private void jewel(P center,double radius,int colour){
        P top=center.add(Y.mul(radius*1.8)),bottom=center.add(Y.mul(-radius*1.8));
        P left=center.add(X.mul(-radius)),right=center.add(X.mul(radius));
        m.band(false,top,right,bottom,left,light,colour,.98,.82,1,1);
        m.stroke(top,bottom,X.mul(radius*.12),X.mul(radius*.12),light,.82);
    }

    // Retain the original sword and crescent. The sword school adds a separate moving mark.
    private void filigree(Form form,int hand) {
        if(variant==0 || !detail)return;
        boolean tall=form==Form.VERTICAL;
        double tilt=form==Form.CUT?.54*hand:form==Form.CRESCENT?.32*hand:0;
        int count=1+(variant-1)%3;
        for(int j=0;j<count;j++){
            double phase=age*.48+2*PI*j/count;
            int side=(j%2==0?1:-1)*hand;
            Path path=u->{
                double f=sin(PI*u), t=u*2-1, v=.31+.052*variant;
                double curl=switch((variant-1)/3) {
                    case 0 -> v*f*(.72+.28*sin(phase+u*5));
                    case 1 -> v*sin(u*PI*2+phase)*f;
                    default -> v*f*sin(u*PI*4+phase);
                };
                return tall?new P(side*(.25+curl),.19+u*2.58,-.35-.52*f)
                        :new P(1.82*t,1.1+tilt*t+side*curl,-.16-.49*f-.32*t*t);
            };
            silk(path,tall?X:Y,.018+.005*count,tint,.9,19);
            if(variant>=4)jewel(path.at(.5+.21*sin(phase)),variant==4?.115:.073,ice);
        }
    }
    private void sabre(int hand,Form form) {
        double tilt=hand*(form==Form.SWEEP?.15:form==Form.VERTICAL?1.01:
                form==Form.CRESCENT?.38+.33*sin(age*.54):.58);
        double radius=(1.9+.065*variant)*open;
        P axis=new P(cos(tilt),sin(tilt),0), across=new P(sin(tilt),-cos(tilt),-1);
        Path lip=u->{
            double t=2*u-1;
            return axis.mul(radius*t).offset(0,1.58-.68*t*t,.12-1.48*t*t);
        };
        blade(lip,across,.39+.047*variant,tint,dark,38);
        int n=variant==3?3:variant==2?2:1;
        for(int j=0;j<n;j++){
            double gap=.25+j*.15;
            silk(u->lip.at(.06+u*.91).add(across.mul(gap+.09*cos(7*u+age*.4))),
                    across,.027,j==0?light:ice,.8,26);
        }
        if(detail)for(int i=0;i<(variant==3?9:4);i++){
            double u=(i+.5)/(variant==3?9:4);
            P p=lip.at(u).add(across.mul(.19+.13*sin(age*.41+17*u)));
            if(variant==3)jewel(p.offset(0,-.2,-.26),.07+.03*cos(i),tint);
            silk(t->p.offset(t*.2*hand,.07*sin(t*5+age),-t*(.87+.44*sin(u*16))),
                    Y,.017,ice,.72,11);
        }
    }
    private void mountain(int hand,Form form) {
        double lean=form==Form.CUT?.16*hand:.06*hand;
        Path front=u->{
            double t=2*u-1;
            return new P(t*2.46*open,.21+.21*(1-t*t)+lean*t,.09-1.18*abs(t));
        };
        blade(front,new P(0,.78,-.83),.66,tint,dark,34);
        int teeth=3+variant*2;
        for(int i=0;i<teeth;i++){
            double u=(i+.5)/teeth, t=2*u-1, h=(1-t*t)*open;
            P foot=front.at(u).offset(0,-.13,-.23);
            double height=h*(.62+.66*abs(cos(2*PI*u*3))+.19*sin(age*.56+4*i));
            P crown=foot.offset(t*.32,height,-.51);
            double dx=2.74/teeth;
            P l=foot.offset(-dx,0,0),r=foot.offset(dx,0,0), mid=foot.offset(0,.12,.18);
            m.band(false,l,mid,crown,crown,dark,ice,.83,.72,1,1);
            m.band(false,mid,r,crown,crown,tint,dark,.95,.84,1,1);
            m.stroke(mid,crown,X.mul(.024),X.mul(.005),light,.93);
            if(detail) {
                silk(v->crown.offset(t*v*.13,.18*sin(PI*v),-v*(.65+h)),Y,.017,ice,.61,8);
                m.stroke(l,mid,Y.mul(.009),Y.mul(.022),light,.9);
            }
        }
        if(detail)m.shine(front.at(.5),.37,ice);
    }
    // A jade crescent with gold horns, whiskers and paired ridges along the blade.
    private void dragon(int hand) {
        int gold=0xffce69, jade=mix(tint,0x00c898,.68);
        double roll=.17*hand*sin(age*.45);
        Path front=u->{
            double t=2*u-1;
            return new P(2.54*open*t,1.49-1.01*t*t+t*roll,.15-1.64*t*t);
        };
        blade(front,new P(0,-.73,-1),.75,jade,0x063934,42);
        for(int side:new int[]{-1,1}){
            Path horn=u->new P(side*(.12+.73*u-.24*sin(PI*u)),1.41+.87*u-.15*sin(PI*u),-.16-.48*u);
            blade(horn,new P(-side*.68,-.35,-.52),.19,gold,0x835218,14);
            P eye=front.at(.5+side*.054).offset(0,-.18,-.33);
            jewel(eye,.063,gold);
            silk(u->eye.offset(side*(2.1*u+.34*sin(7*u)),.26*sin(7*u)-.41*u,-.3-1.37*u),
                    Y,.024,gold,.93,30);
            if(detail)for(int j=0;j<3;j++) {
                double lag=.12+j*.12;
                silk(u->front.at(.5+side*u*.49).offset(0,-lag+.08*sin(14*u+age*.44),-lag*2),
                        Y,.021,j==0?gold:ice,.67,20);
            }
        }
        m.shine(new P(0,1.42,-.24),.23,gold);
    }

    private void pressure() {
        double pulse=.5+.5*sin(age*.92);
        int rings=detail?3:2;
        for(int i=0;i<rings;i++){
            double r=open*(2.31-.45*i+.09*pulse), y=.18+i*.25;
            int n=detail?40:18;
            P a=null,b=null,c=null;
            for(int j=0;j<=n;j++){
                double t=2*PI*j/n, ripple=.046*sin(t*(variant+3)+age*.8);
                P p=new P(r*cos(t),y+ripple,.55*r*sin(t)-.74);
                P q=p.offset(-.16*cos(t),.28-.045*i,-.1*sin(t)), s=q.offset(0,.3+ripple,0);
                if(j>0){
                    m.band(false,a,p,q,b,ice,dark,.67,.16,1,1);
                    m.band(true,a,p,s,c,tint,tint,.35,0,1,1);
                    m.stroke(a,p,Y.mul(.017),Y.mul(.017),light,.79);
                }
                a=p;b=q;c=s;
            }
        }
        // Octagonal shock seal leaves the middle open, so the victim remains visible.
        int spokes=4+variant;
        for(int i=0;i<spokes;i++){
            double t=i*2*PI/spokes+age*.08;
            P a=new P(1.71*cos(t),.2,.96*sin(t)-.74);
            P b=a.offset(.24*cos(t),.41+.33*sin(age*.79+i*3),.16*sin(t));
            m.stroke(a,b,new P(.049*sin(t),.01,.049*cos(t)),X.mul(.012),ice,.78);
            if(detail)jewel(b,.05+.034*pulse,light);
        }
        if(detail)for(int i=0;i<3;i++){
            double theta=i*PI/3+.13*age;
            silk(u->new P(cos(theta)*(u-.5)*2.85,.22+sin(u*PI)*.06,
                    -.74+sin(theta)*(u-.5)*1.66),Y,.019,tint,.86,12);
        }
    }
    private void lance(int hand) {
        double length=.67+3.44*ease(age/2);
        int strands=variant==7 || variant==8?3:variant==1?1:2;
        double radius=.38+.05*(variant%5);
        P tip=new P(0,1.09,.44), tail=tip.offset(0,0,-length);
        for(int i=0;i<4;i++){
            double a=PI*.5*i+age*.27;
            P wing=new P(cos(a),sin(a),0);
            P shoulder=tip.add(wing.mul(.25)).offset(0,0,-1.16);
            P spine=tip.offset(0,0,-.79);
            m.band(false,tip,tip,shoulder,spine,light,i%2==0?tint:ice,1,.85,1,1);
            m.band(false,spine,shoulder,tail,tail,tint,dark,.68,0,1,1);
            m.stroke(tip,shoulder,wing.mul(.01),wing.mul(.027),light,.87);
            m.stroke(tip,tail,wing.mul(.049),wing.mul(.003),ice,.7);
        }
        for(int j=0;j<strands;j++){
            double phase=2*PI*j/strands+hand*age*.54;
            Path spiral=u->{
                double a=phase+hand*u*(6.8+.86*variant);
                double r=radius*pow(sin(u*PI),.73);
                return tip.offset(r*cos(a),r*sin(a),-u*length);
            };
            int accent=variant==4?0xff5439:variant==7?0xffcc62:tint;
            blade(spiral,new P(.23,.36,-1),.103,accent,dark,detail?32:24);
            if(detail)silk(u->spiral.at(u).offset(0,.075,-.12),Y,.013,ice,.83,28);
        }
        if(detail)m.shine(tip,.23,light);
    }

    private void trident(int hand) {
        double tilt=.13*hand*cos(age*.5);
        int gold=mix(0xffca53,tint,.29);
        for(int side:new int[]{-1,1}){
            double spread=(variant==2 && side*hand<0?.82:1.66)*open;
            double height=.66+.065*variant;
            Path hook=u->{
                double t=u*2-1;
                double x=side*(.29+spread*pow(1-t*t,.83));
                return new P(x,1.04+height*t+tilt*x,-.9+.88*(1-t*t)-.18*t);
            };
            blade(hook,new P(-side*.89,.13,-.64),.32,tint,dark,28);
            silk(u->hook.at(u).offset(-side*.12,.015,-.18),X,.023,gold,.9,19);
            if(detail)for(int j=0;j<2;j++){
                double d=.38+j*.15;
                silk(u->hook.at(.04+.9*u).offset(-side*d,.1*sin(7*u+age),-d*1.45),
                        X,.018,ice,.7,21);
            }
            P top=new P(0,2.28,-.1), mid=new P(side*.22,1.2,.1), foot=new P(0,.16,-.13);
            m.band(false,top,mid,foot,foot,light,tint,.96,.72,1,1);
            m.stroke(top,mid,X.mul(.003),X.mul(.024),gold,1);
            m.stroke(new P(0,1.03,0),hook.at(.5),Y.mul(.066),Y.mul(.009),gold,.92);
        }
        jewel(new P(0,1.06,-.16),.14,light);
    }
    private void eclipse(int hand,Form form) {
        int violet=mix(tint,0x9933f5,.53), ink=0x170c28;
        double angle=hand*((form==Form.SWEEP?.16:.48)+.13*sin(age*.58));
        for(int side:new int[]{-1,1}){
            double bank=angle*side;
            Path cut=u->{
                double t=u*2-1;
                return new P(t*2.24*open,1.23+bank*t*1.64+side*(.42*t*t-.11),
                        .12-1.28*t*t+side*.13);
            };
            P width=new P(side*.26,-side*.82,-.86);
            blade(cut,width,.37+.03*variant,violet,ink,34);
            silk(u->cut.at(u).add(width.mul(.38*sin(PI*u))),width,.023,tint,.87,26);
            if(detail)for(int j=0;j<variant+1;j++){
                double offset=.17+j*.115;
                P origin=cut.at(.5+side*(.31-.06*j));
                silk(u->origin.offset(side*(.13*sin(7*u+age*.5)-.42*u),
                        offset*sin(4*u+age*.35)*u,-u*(1.22+offset*1.53)),Y,.019,
                        j==0?light:violet,.74,17);
            }
        }
        if(detail)m.shine(new P(0,1.22,0),.28,violet);
    }
    /** Local +Z is the actual arrow velocity. All quills recede from the nock. */
    private void feathers() {
        double beat=.12*sin(age*.85);
        int quills=detail?switch(variant){case 2,4 -> 3; case 5 -> 5; case 6 -> 6; default -> 2;}:2;
        if(variant==3 || variant==6) {
            int accent=variant==6?0xffdb66:0xcbadff;
            Path halo=u->{
                double a=PI*(variant==6?2:1.51)*(u-.5);
                return new P(.68*sin(a),.68*cos(a),-.8+.12*sin(age*.47));
            };
            blade(halo,new P(0,-.65,-.6),.11,accent,dark,30);
        }
        for(int side:new int[]{-1,1})for(int i=0;i<quills;i++){
            double span=(.97-i*.115)*(variant==1?.68:variant==4?1.21:1);
            double root=-.18-i*.15, drop=i*.055;
            Path p=u->new P(side*span*(u+.12*sin(PI*u)),
                    span*(.31+beat)*u+.15*sin(PI*u)-drop
                            +(variant==2?.18*sin(PI*u*2):variant==4?.42*u*u:0),
                    root-u*(.89+.075*variant));
            blade(p,new P(-side*.49,-.53,-1),.118,tint,dark,12);
        }
        if(detail)for(int i=-1;i<=1;i++){
            int s=i;
            silk(u->new P(s*.14*sin(PI*u),.055*sin(u*6+age)*u,-.27-u*(2.1-.31*abs(s))),
                    Y,.024,s==0?light:tint,.81,14);
        }
    }
}
