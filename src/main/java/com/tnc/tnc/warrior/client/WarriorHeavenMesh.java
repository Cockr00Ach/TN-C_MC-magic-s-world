package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.client.WarriorQiMesh.P;
import static java.lang.Math.*;

/** Local mesh for the two signature cuts. Depth is along the server's attack axis. */
final class WarriorHeavenMesh {
    private static final int GOLD=0xffbd59, WHITE=0xfffce4, JADE=0x4be9ec, TEAL=0x187799, FIRE=0xff6427;
    private static final P X=new P(1,0,0), Y=new P(0,1,0), Z=new P(0,0,1);
    private final WarriorQiMesh.Output out;
    private final double age,fade;
    private final boolean near;

    WarriorHeavenMesh(WarriorQiMesh.Output out,double age,boolean near){
        this.out=out;
        this.age=age;
        this.near=near;
        fade=ease(8,25)*(1-ease(90,96));
    }
    private double ease(double a,double b){
        double t=max(0,min(1,(age-a)/(b-a)));
        return t*t*(3-2*t);
    }
    private void quad(boolean glow,P a,P b,P c,P d,int color,double alpha,double end){
        out.vertex(glow,a,color,alpha*fade);
        out.vertex(glow,b,color,alpha*fade);
        out.vertex(glow,c,color,end*fade);
        out.vertex(glow,d,color,end*fade);
    }
    private void ray(P a,P b,P axis,double width,int color,double strength){
        P w=axis.mul(width);
        quad(false,a.add(w),a.add(w.mul(-1)),b.add(w.mul(-1)),b.add(w),color,strength,strength);
        for(int s=-1;s<=1;s+=2)
            quad(true,a,b,b.add(w.mul(s*4.6)),a.add(w.mul(s*4.6)),color,strength*.56,0);
    }
    private void sword(P h,P dir,P side,double size,int color,double power){
        P tip=h.add(dir.mul(size)),shoulder=h.add(dir.mul(size*.79));
        for(int sign=-1;sign<=1;sign+=2){
            P width=side.mul(size*.047*sign);
            quad(false,h,tip,shoulder.add(width),h.add(width.mul(.66)),sign>0?WHITE:color,power,power*.55);
            quad(true,h,tip,shoulder.add(width.mul(3)),h.add(width.mul(1.6)),color,power*.79,0);
            ray(h,h.add(width.mul(3.6)).add(dir.mul(-.045*size)),dir,size*.017,GOLD,power);
        }
        ray(h,h.add(dir.mul(-.19*size)),side,.021*size,GOLD,power);
    }
    void gate(){
        double rise=ease(11,46),open=ease(53,84),y=-8*(1-rise),z=10;
        double peak=7.78+y;
        int segments=near?64:32;
        // A rotating broken sun disk behind the paired eaves.
        P sun=new P(0,peak-2,11);
        for(int i=0;i<segments;i++){
            double angle=i*2*PI/segments+age*.009, end=angle+2*PI/segments;
            P r=new P(cos(angle),sin(angle),0),q=new P(cos(end),sin(end),0);
            quad(true,sun,sun,sun.add(q.mul(5.4)),sun.add(r.mul(5.4)),TEAL,.27,0);
            ray(sun.add(r.mul(4.85)),sun.add(q.mul(4.85)),r,.022,GOLD,.7*rise);
            if(i%2==0)ray(sun.add(r.mul(4.52)),sun.add(r.mul(i%8==0?5.25:4.76)),
                    new P(-sin(angle),cos(angle),0),.026,WHITE,.76*rise);
        }
        for(int sign=-1;sign<=1;sign+=2){
            double x=sign*(.11+open*2.85);
            P base=new P(x,.1+y,z);
            quad(false,base,base.offset(sign*1.65,0,0),base.offset(sign*1.65,7.6,0),base.offset(0,7.6,0),TEAL,.3,.72);
            for(int i=0;i<3;i++){
                P p=base.offset(sign*i*.82,0,0);
                ray(p,p.offset(0,7.7,0),X,i==1?.035:.087,i==0?WHITE:GOLD,i==1?.62:.96);
            }
            for(int i=0;i<4;i++){
                double h=i<2?.2+i*.34:6.72+(i-2)*.54;
                ray(base.offset(-sign*.26,h,0),base.offset(sign*1.96,h,0),Y,.05,GOLD,.95);
            }
            for(int j=0;j<2;j++){
                P prev=null;
                for(int i=0;i<=12;i++){
                    double u=i/12.0;
                    P cur=base.offset(sign*(-.75+3.6*u),7.66+j*.66+.78*pow(2*u-1,4)-.22*j,0);
                    if(prev!=null){
                        quad(false,prev,cur,cur.offset(0,-.45,0),prev.offset(0,-.45,0),TEAL,.87,.6);
                        ray(prev,cur,Y,.055,GOLD,.96);
                    }
                    prev=cur;
                }
            }
            for(int i=0;i<4;i++){
                double fall=ease(67+i*2,86+i)*.60;
                P hilt=new P(sign*(1.18+i*.86)*(1-fall*.87),3.6+i*.32+.28*sin(age*.19+i)-1.9*fall,4.5+i+fall*4);
                double a=.25+.12*i+fall*1.2;
                sword(hilt,new P(sign*cos(a),sin(a),0),new P(-sign*sin(a),cos(a),0),1.6+i*.19,JADE,.87*rise);
            }
        }
        double lift=ease(51,85);
        sword(new P(0,.34,8.65),Y,X,1.2+lift*10.7,JADE,.98*rise);
        double flash=ease(81,86)*(1-ease(86,96));
        if(flash>0){
            ray(new P(0,.1,8.6),new P(0,12.2,8.6),X,.17,WHITE,flash);
            ray(new P(0,.23,.5),new P(0,.23,14),X,.32,JADE,flash);
            ray(new P(-6,6.4,8.55),new P(6,6.4,8.55),Y,.065,WHITE,flash);
        }
    }
    private void saber(P hilt,P dir,P normal,double length){
        P edge=hilt,spine=hilt;
        int n=near?30:16;
        for(int i=1;i<=n;i++){
            double t=i/(double)n;
            double width=pow(sin(PI*t),.55)*(.5+.98*t);
            P root=hilt.add(dir.mul(t*length)).add(normal.mul(1.5*pow(t,5)));
            P nextEdge=root.add(normal.mul(-.75*width));
            P nextSpine=root.add(normal.mul(.30*width));
            quad(false,edge,nextEdge,nextSpine,spine,0xffb43f,.96,.36);
            quad(true,edge,nextEdge,nextSpine,spine,FIRE,.7,0);
            ray(edge,nextEdge,normal,.087,WHITE,.97);
            ray(spine,nextSpine,normal,.054,GOLD,.85);
            edge=nextEdge;spine=nextSpine;
        }
        ray(hilt.add(normal.mul(-.8)),hilt.add(normal.mul(.8)),dir,.091,GOLD,.96);
        ray(hilt,hilt.add(dir.mul(-1.22)),normal,.098,GOLD,.88);
    }
    void mountain(){
        double lift=ease(12,58),swing=ease(75,86),slam=ease(83,86);
        double a=.87+lift*.82-swing*1.78;
        P hilt=new P(0,1.42,.52);
        int n=near?36:18;
        // The heated blade sweeps a vertical sector with a very short white cutting edge.
        for(int i=0;i<n;i++){
            double t=i/(double)n,b=a+(.12+1.46*swing)*t,d=b+(.12+1.46*swing)/n;
            P first=new P(0,sin(b),cos(b)),last=new P(0,sin(d),cos(d));
            double size=3+8.5*lift;
            P p=hilt.add(first.mul(size)),q=hilt.add(last.mul(size));
            quad(true,p,q,hilt.add(last.mul(1.3)),hilt.add(first.mul(1.3)),FIRE,.66*(1-t),0);
            ray(p,q,first,.1,GOLD,.92*(1-t));
        }
        P dir=new P(0,sin(a),cos(a));
        saber(hilt,dir,new P(0,cos(a),-sin(a)),3+8.5*lift);
        ray(hilt,hilt.add(dir.mul(3+8.5*lift)),X,.062,GOLD,.52);
        if(slam<=0)return;
        double fly=ease(84,96);
        P previous=new P(0,.095,.45);
        for(int i=1;i<=24;i++){
            double z=.45+11.55*i/24;
            P p=new P(sin(i*37)*.18,.1,z);
            ray(previous,p,X,.088,WHITE,slam);
            for(int sign=-1;sign<=1;sign+=2){
                double phase=sin(i*31+sign*7);
                if(phase<-.52)continue;
                P split=p.offset(sign*(.83+.56*sin(i*11+sign)),0,.27+.62*phase);
                P bend=p.offset(sign*.39,0,-.24*phase);
                ray(p,bend,Z,.044,GOLD,slam);
                ray(bend,split,Z,.031,GOLD,slam);
                if(phase>.08){
                    P end=split.offset(sign*(1+.7*cos(i+sign)),0,-.23);
                    ray(split,end,Z,.028,FIRE,slam);
                    P top=split.offset(sign*.6,(1.3+sin(i*5+sign))*slam*(1-.72*fly),0);
                    quad(true,split,end,top,top,FIRE,.86,0);
                    P shard=split.offset(sign*fly*2,(.6+.28*sin(i*13))*sin(fly*PI)*3,0);
                    P left=shard.offset(-.27,0,.17),right=shard.offset(.28,0,-.24),tip=shard.offset(.19*phase,.23+.37*phase,0);
                    quad(false,left,right,tip,tip,0x623028,.94,.94);
                    quad(false,left,right,shard.offset(0,0,.48),left,0xb35b2b,.95,.78);
                    ray(left,tip,Z,.03,GOLD,.86*slam);
                }
            }
            previous=p;
        }
    }
}
