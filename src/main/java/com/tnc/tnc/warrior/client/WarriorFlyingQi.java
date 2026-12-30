package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorQiFlight;
import com.tnc.tnc.warrior.WarriorWaveStyle;
import static com.tnc.tnc.warrior.client.WarriorQiMesh.*;
import static java.lang.Math.*;

/** Independent qi weapons. Local origin is the damaging front, +Z follows the flight tangent. */
final class WarriorFlyingQi {
    private static final P X=new P(1,0,0), Y=new P(0,1,0), Z=new P(0,0,1);
    private final WarriorQiMesh mesh;
    private final int tint,deep,lit,white,gold;
    private final boolean detail;
    private final double age;
    private final int hand;
    private final WarriorWaveStyle.Pattern weapon;

    WarriorFlyingQi(WarriorQiMesh mesh,boolean detail,double age,int core,int shell,
                    WarriorWaveStyle.Pattern weapon,int hand) {
        this.mesh=mesh;
        this.detail=detail;
        this.age=age;
        this.weapon=weapon;
        this.hand=hand==0?1:hand;
        tint=shell;
        deep=mix(shell,0x090d33,.73);
        lit=mix(core,shell,.34);
        white=mix(core,0xffffff,.75);
        gold=mix(0xffce70,core,.22);
    }

    void draw(WarriorQiFlight flight) {
        if (flight.returning()) {
            wheel();
        } else if (flight==WarriorQiFlight.CROSS_LEFT || flight==WarriorQiFlight.CROSS_RIGHT) {
            hook();
        } else if (flight==WarriorQiFlight.PIN_LEFT || flight==WarriorQiFlight.PIN_RIGHT) {
            dart();
        } else {
            sword(flight.feather());
        }
    }

    // Raised point and dipped pommel make the blade readable looking straight down the cast.
    private void sword(boolean feather) {
        double bank=hand*((feather?.61:.31)+.21*sin(age*.56+weapon.variant()*.76));
        double rake=.45+.09*sin(age*.43);
        P side=new P(cos(bank),sin(bank),0);
        P up=new P(-sin(bank),cos(bank),0);
        P axis=Z.mul(cos(rake)).add(up.mul(sin(rake)));
        P normal=up.mul(cos(rake)).add(Z.mul(-sin(rake)));
        double width=weapon.style()==WarriorWaveStyle.GREAT?.246:.135+.008*(weapon.variant()%4);
        double length=1.76+.08*(weapon.variant()%3);
        P tip=axis.mul(.32), root=tip.add(axis.mul(-length));
        P end=root.add(axis.mul(-.54));
        for(int s=-1;s<=1;s+=2) {
            P flank=side.mul(s);
            P prev=tip, ridge=tip, lip=tip;
            for(int j=1;j<=4;j++) {
                double u=switch(j){case 1->.27;case 2->.76;case 3->.9;default->1;};
                double breadth=width*switch(j){case 1->.74;case 2->1;case 3->.66;default->.84;};
                P mid=tip.add(axis.mul(-length*u));
                P fold=mid.add(normal.mul(.058));
                P edge=mid.add(flank.mul(breadth));
                mesh.band(false,ridge,fold,edge,lip,white,s>0?lit:tint,1,.89,1,1);
                mesh.band(false,prev,mid,edge,lip,s>0?tint:deep,lit,.67,.44,1,1);
                mesh.band(true,lip,edge,edge.add(flank.mul(.18)),lip.add(flank.mul(.18)),lit,tint,.67,0,1,1);
                mesh.stroke(lip,edge,flank.mul(.01),flank.mul(.017),white,.94);
                prev=mid;ridge=fold;lip=edge;
            }
            P quillon=root.add(flank.mul(.43)).add(axis.mul(.19));
            P wing=root.add(flank.mul(.3)).add(axis.mul(-.05));
            mesh.band(false,root,root.add(axis.mul(.105)),quillon,wing,gold,white,1,.94,1,1);
            mesh.stroke(wing,quillon,axis.mul(.045),axis.mul(.004),gold,1);
            mesh.stroke(root,end,flank.mul(.05),flank.mul(.029),lit,.84);
            mesh.stroke(end,end.add(axis.mul(-.16)),flank.mul(.082),flank.mul(.004),gold,.91);
            if(feather) {
                for(int j=0;j<4;j++) {
                    P base=root.add(axis.mul(.12-.095*j)).add(flank.mul(.16));
                    P point=base.add(flank.mul(.62-.09*j)).add(axis.mul(.38-.18*j));
                    P vane=base.add(flank.mul(.28)).add(axis.mul(-.12));
                    mesh.band(false,base,point,point,vane,white,tint,.92,.69,1,1);
                    mesh.stroke(base,point,axis.mul(.027),axis.mul(.002),lit,1);
                }
            }
            if(detail) {
                P last=tip;
                for(int j=1;j<=20;j++) {
                    double u=j/20., a=u*5.2-age*.51;
                    double r=sin(u*PI)*(.32+.07*sin(a*2));
                    P p=tip.add(axis.mul(-u*2.65)).add(flank.mul(r*cos(a))).add(normal.mul(s*r*sin(a)));
                    mesh.stroke(last,p,side.mul(.012),side.mul(.01),s>0?lit:gold,.62);
                    last=p;
                }
            }
        }
        mesh.stroke(tip,root,side.mul(.005),side.mul(.024),white,1);
        mesh.shine(root,.26,gold);
        if(detail)mesh.shine(tip,.25,white);
    }

    // Two hooked blades revolve around an open hub; gaps reveal the target behind them.
    private void wheel() {
        boolean scythe=weapon.style()==WarriorWaveStyle.SCYTHE;
        int accent=scythe?mix(tint,0xb078ff,.65):gold;
        P up=new P(0,.81,.59);
        double spin=hand*age*.59, radius=scythe?1.05:.83;
        int count=detail?24:12;
        for(int s=-1;s<=1;s+=2){
            P lip=null,back=null,flare=null;
            for(int i=0;i<=count;i++){
                double t=(double)i/count, a=spin+hand*t*(scythe?2.81:2.54), k=sin(PI*t);
                P ray=X.mul(cos(a)*s).add(up.mul(sin(a)*s));
                double r=radius*(.72+.27*t+.09*k);
                P p=ray.mul(r),q=ray.mul(r-(.25+.14*t)*k);
                P f=ray.mul(r+.19*k);
                if(i>0) {
                    mesh.band(false,lip,p,q,back,lit,deep,1,.83,1,1);
                    mesh.band(true,lip,p,f,flare,accent,tint,.68,0,1,1);
                    mesh.stroke(lip,p,ray.mul(.014),ray.mul(.025),white,1);
                    mesh.stroke(back,q,ray.mul(.019*k),ray.mul(.009*k),accent,.93);
                }
                if(i==count/2) {
                    P inner=ray.mul(.16);
                    mesh.stroke(inner,q,X.mul(.057),up.mul(.119),accent,.84);
                }
                lip=p;back=q;flare=f;
            }
            if(detail)mesh.shine(lip,.18,white);
        }
        mesh.shine(new P(0,0,0),.29,accent);
    }

    private void hook() {
        int count=detail?30:14;
        P lip=null,ridge=null,back=null;
        P across=new P(.67,-hand*.74,-.38);
        int green=weapon.style()==WarriorWaveStyle.GUANDAO?mix(tint,0x19e99b,.63):tint;
        for(int i=0;i<=count;i++) {
            double t=2.*i/count-1,k=1-t*t;
            P p=new P(hand*t*.74,.83*t+.23*k,-1.01*t*t+.12);
            P q=p.add(across.mul(.08*hand*k)),r=p.add(across.mul(.36*hand*k)).add(Z.mul(-.49*k));
            if(i>0) {
                mesh.band(false,lip,p,q,ridge,white,gold,1,.93,1,1);
                mesh.band(false,ridge,q,r,back,green,deep,.93,.34,1,1);
                mesh.band(true,lip,p,r,back,lit,green,.56,0,1,1);
                mesh.stroke(back,r,across.mul(.014*k),across.mul(.018*k),gold,.79);
            }
            lip=p;ridge=q;back=r;
        }
        mesh.shine(new P(0,.23,.12),.21,white);
    }

    private void dart() {
        P tip=Z.mul(.23),root=Z.mul(-1.35);
        for(int i=0;i<4;i++) {
            double a=i*PI*.5+hand*age*.4;
            P fin=new P(cos(a),sin(a),0);
            P edge=Z.mul(-.58).add(fin.mul(.23)),mid=Z.mul(-.85);
            mesh.band(false,tip,edge,mid,root,white,i%2==0?tint:deep,1,.68,1,1);
            mesh.stroke(tip,edge,fin.mul(.003),fin.mul(.024),white,.95);
            mesh.stroke(edge,root,fin.mul(.019),fin.mul(.005),gold,.8);
            P p=tip;
            int count=detail?16:8;
            for(int j=1;j<=count;j++){
                double u=(double)j/count,b=a+hand*4.8*u,r=.28*sin(PI*u);
                P q=tip.offset(cos(b)*r,sin(b)*r,-2.4*u);
                mesh.stroke(p,q,Y.mul(.013),Y.mul(.018),i%2==0?lit:tint,.76);
                p=q;
            }
        }
        mesh.shine(tip,.19,white);
    }
}
