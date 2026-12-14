package com.tnc.tnc.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.TNNightGripEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.tnc.tnc.client.LithicMesh.*;

final class Hollow {
    static final Vec3 UP=new Vec3(0,1,0);
    // Parallel transported rings keep the tendrils continuous through vertical bends.
    static void cord(LithicMesh m,Vec3 a,Vec3 b,Vec3 c,Vec3 d,double w,double tip,int color,int n){
        Vec3 side=null;Vec3[] last=null;
        for(int i=0;i<=n;i++){
            double u=i/(double)n,v=1-u;
            Vec3 x=a.lerp(b,u).lerp(b.lerp(c,u),u),y=b.lerp(c,u).lerp(c.lerp(d,u),u);
            Vec3 mid=x.lerp(y,u),axis=y.subtract(x).normalize();
            if(side==null||abs(side.dot(axis))>.99)side=abs(axis.y)<.93?UP:new Vec3(1,0,0);
            side=side.subtract(axis.scale(side.dot(axis))).normalize();
            Vec3 other=axis.cross(side);
            Vec3[] ring=new Vec3[6];
            double r=(w*v+tip*u)*(1+.064*sin(21*u-m.t*.17));
            for(int j=0;j<6;j++)ring[j]=mid.add(side.scale(r*cos(j*PI/3))).add(other.scale(r*sin(j*PI/3)));
            if(last!=null)for(int j=0;j<6;j++){
                int k=(j+1)%6;
                m.solid(last[j],last[k],ring[k],ring[j],mix(color,0,.17*(1+sin(j*1.047+i*.23))));
            }
            last=ring;
        }
    }
    static void palm(LithicMesh m,Vec3 wrist,Vec3 forward,Vec3 right,double curl,double scale,int col){
        Vec3 f=forward.normalize(),r=right.normalize(),z=r.cross(f).normalize();
        Vec3 palm=wrist.add(f.scale(.57*scale));
        cord(m,wrist,wrist.add(f.scale(.2*scale)),palm,palm.add(f.scale(.17*scale)),.14*scale,.21*scale,col,4);
        for(int j=0;j<5;j++){
            double s=(j-2)*.15,l=(j==0?.64:1.11-.092*abs(j-2))*scale;
            Vec3 from=palm.add(r.scale(s*scale)).subtract(f.scale(abs(s)*.65*scale));
            Vec3 knuckle=from.add(f.scale(.3*scale));
            cord(m,wrist,wrist.lerp(from,.55),from,knuckle,.105*scale,.074*scale,col,4);
            Vec3 joint=knuckle.add(f.scale(l*(.68-.45*curl))).add(r.scale(s*l*(1.4-curl))).add(z.scale(l*curl*.55));
            Vec3 end=joint.add(z.scale(l*(.27+.29*curl))).add(f.scale(l*(.34-1.13*curl)));
            cord(m,knuckle,knuckle.lerp(joint,.87),joint,end,.082*scale,.008*scale,col,7);
        }
    }
    static int hands(int tier,int slot){
        return switch(tier){case 1->2;case 2->3;case 3->5;case 4->slot<4?9:8;default->1;};
    }
    static void crush(LithicMesh m,double elapsed){
        double close=ease(elapsed/18),lift=11.4-7.15*close;
        Vec3 wrist=new Vec3(0,lift+4,-8.8),heel=new Vec3(0,lift+1,-4.2);
        // The forearm vanishes into tapered, torn strands above the wrist.
        cord(m,wrist,wrist.add(-.3,5,-4),wrist.add(-1,11,-6),wrist.add(1,29,-9),4.35,.03,0,22);
        for(int j=0;j<13;j++){
            double a=j*GOLD,h=13+noise(j)*21;
            Vec3 from=wrist.add(pol(a,2.1,0));
            cord(m,from,from.add(pol(a,4,7)).add(0,0,-5),from.add(pol(a+.73,6,h*.67)).add(0,0,-8),
                from.add(pol(a+1.6,4+2*sin(m.t*.053+j),h)).add(0,0,-9),1.47,.008,0,18);
        }
        cord(m,wrist,heel,heel.add(0,-.7,3),new Vec3(0,lift,2.8),4.7,4.35,0,12);
        for(int i=0;i<4;i++){
            double s=i-1.5,x=s*3.71,reach=1-.085*abs(s)+(i==1?.08:0);
            double q=ease((elapsed-i*.74)/(18-i*.74)),spread=1-q;
            Vec3 base=new Vec3(x,lift+.35,3.65-.54*s*s);
            cord(m,wrist,wrist.add(x*.58,-2,3),base.add(-x*.16,.13,-4),base,2.72,1.94,0,10);
            Vec3 knee=new Vec3(x*(1.03+.69*spread),lift-1.17,base.z+(4.2+2.85*spread)*reach);
            Vec3 joint=new Vec3(x*(.88+.98*spread),1.8+3.76*spread,3.62+(2.28+5.34*spread)*reach);
            Vec3 tip=new Vec3(x*(.43+1.22*spread),.58,1.04+8.45*spread*reach);
            cord(m,base,base.add(0,.86,2),knee.add(0,.61,-1),knee,2.04,1.72,0,7);
            cord(m,knee,knee.add(0,-.74,1.14),joint.add(0,1.1,.52),joint,1.86,1.4,0,7);
            cord(m,joint,joint.add(0,-1.35,0),tip.add(0,.34,1.67),tip,1.46,.71,0,7);
            cord(m,tip,tip.add(0,-.48,-.54),tip.add(-.06*x,-.42,-1.52),tip.add(-.12*x,.12,-2.56),.77,.01,0,6);
        }
        Vec3 arch=new Vec3(-8.3-3.1*(1-close),lift*.59,-5.4);
        Vec3 knuckle=new Vec3(-6.5-6*(1-close),lift*.23,-.82);
        cord(m,heel,heel.add(-4,-1,-2),arch.add(.62,1,-1),arch,3.52,2.25,0,9);
        cord(m,arch,arch.add(-1,-2,1),knuckle.add(-.84,1,-1),knuckle,2.36,1.61,0,8);
        cord(m,knuckle,knuckle.add(.31,-1.8,1.1),new Vec3(-2.7-7*(1-close),.26,2),
            new Vec3(-.31-7*(1-close),.56,.24),1.68,.015,0,9);
    }
    static void swarm(TNNightGripEntity e,float pt,PoseStack p,MultiBufferSource b){
        double t=e.tickCount+pt,close=ease((e.curlAge(pt)-10)/10);
        if(e.skyfall()){
            double elapsed=max(0,(e.curlAge(pt)-10)/.56);
            double size=e.radius()/16.5*ease(t/19);
            if(size<.001)return;
            p.pushPose();
            p.scale((float)size,(float)size,(float)size);
            crush(LithicDraw.surface(p,b,5,t,1-ease((elapsed-31)/17)),elapsed);
            p.popPose();return;
        }
        var owner=e.level().getEntity(e.ownerEntityId());if(owner==null)return;
        int tier=e.tier(),n=hands(tier,e.handSlot());
        var m=LithicDraw.surface(p,b,tier,t,1);
        var look=owner.getViewVector(pt).multiply(1,0,1).normalize();
        Vec3 root=owner.getPosition(pt).subtract(e.getPosition(pt)).add(0,owner.getBbHeight()*.68,0).subtract(look.scale(.38));
        Vec3 right=look.cross(UP).normalize();
        for(int i=0;i<n;i++){
            double a=(i+e.handSlot()*n+(tier==4&&e.handSlot()==4?4:0))*GOLD+.19*sin(t*.074+i),s=cos(a),h=sin(a);
            double spread=(1.45+noise(i+13+e.handSlot()*9)*tier*1.72)*ease(t/14);
            Vec3 fan=right.scale(s).add(0,h*.65+.56,0);
            Vec3 dst=fan.scale((i==0?0:spread*(.61-.33*close))).add(look.scale(-noise(i)*1.5));
            Vec3 control=root.subtract(look.scale(2.6)).add(fan.scale(spread*1.68)).add(0,.6,0);
            Vec3 bend=root.lerp(dst,.68).add(fan.scale(spread)).add(0,.8*sin(t*.1+a),0);
            double grow=ease((t-i%6*1.45)/17);
            if(grow<.01)continue;
            Vec3 a1=root.lerp(control,grow),a2=a1.lerp(control.lerp(bend,grow),grow);
            Vec3 end=a2.lerp(control.lerp(bend,grow).lerp(bend.lerp(dst,grow),grow),grow);
            Vec3 axis=end.subtract(a2).normalize();
            Vec3 fingers=axis.add(0,.63+.45*sin(a),0).add(right.scale(s*.72)).normalize();
            Vec3 wrist=end.subtract(fingers.scale(.71*grow));
            cord(m,root,a1,a2,wrist,.105,.16,0,15);
            palm(m,wrist,fingers,fingers.cross(abs(fingers.y)<.95?UP:right),close,grow,0);
        }
    }
    static void mist(LithicMesh m,double r,int tier){
        for(int i=0;i<6+tier*4;i++){
            double u=(noise(i)+m.t*.012)%1,a=i*GOLD+u*1.48;
            Vec3 base=pol(a-.86,r*(.54+.42*noise(i+15)),-.72);
            Vec3 end=pol(a,r*(.92-.68*u),-.55+sin(u*PI)*(1.8+noise(i+92)*2.2));
            Vec3 k=pol(a-.19,r*(1-.68*u),end.y-.34);
            double g=sin(PI*u);
            cord(m,base,base.add(0,2,0),k,end,.034,g*.135,0x630517,11);
            palm(m,end,end.subtract(k),end.subtract(k).cross(UP),ease((u-.42)*3),g,0x870914);
        }
    }
    static void hunt(LithicMesh m,Vec3 hit,double u){
        double reach=ease((u-.19)/.41)*(1-ease((u-.67)/.33));
        int k=m.rank;
        for(int i=0;i<(k==5?6:k==2?8:k==4?5:3);i++){
            double a=i*GOLD+u*(k==3?4:.63);
            Vec3 base=k==5?pol(a,5,21+i*4):new Vec3(0,k==1?.6:1.35,0);
            Vec3 mid=base.lerp(hit,.55);
            if(k==5){
                Vec3 hook=mid.add(pol(a,13+6*sin(u*PI),-12));
                Vec3 tip=hook.lerp(hit.add(pol(a,1,0)),reach);
                Vec3 elbow=base.add(pol(a+1,28,16)),bend=hook.add(0,8,0);
                Vec3 last=base;
                for(int h=1;h<=28;h++){
                    double segment=h/28.,w=1.62-1.28*segment;
                    Vec3 x=base.lerp(elbow,segment).lerp(elbow.lerp(bend,segment),segment);
                    Vec3 y=elbow.lerp(bend,segment).lerp(bend.lerp(tip,segment),segment);
                    Vec3 at=x.lerp(y,segment).add(pol(18*segment+a+m.t*.13,1.88*sin(segment*PI),sin(13*segment)*1.6*sin(segment*PI)));
                    cord(m,last,last.lerp(at,.33),last.lerp(at,.66),at,w*1.12,w,0x1c2020,2);
                    Vec3 barb=at.add(pol(a+segment*18,w*2.47,-w*1.87));
                    cord(m,at,barb,barb.add(0,w,0),barb.add(pol(a,w,1.3*w)),w*.36,0,h%5==0?0x6d5446:0x262427,5);
                    if(h%6==0)cord(m,at,barb.add(0,3,0),at.add(pol(a,5,-2)),at.add(pol(a,7,3*sin(segment*22+m.t*.21))),w*.32,0,0x181d1f,11);
                    last=at;
                }
                cord(m,tip,tip.add(pol(a,.7,-3)),tip.add(pol(a,-1,-2)),tip.add(pol(a,-2,.5)),.46,0,0x77102a,9);
                if(u>.56)m.chip(hit.add(pol(a,(u-.56)*17,4*sin((u-.56)*7))),.3,1.15,.25,a,0xa71934);
            }else if(k==4){
                Vec3 crown=hit.add(pol(a,2.6*(1-reach),6*(1-reach)));
                cord(m,base,mid.add(pol(a,3,4)),crown,crown.add(0,-1,0),.09,.03,0x91102e,12);
                m.chip(crown,.22,1.44,.22,a,0xff3044);
            }else if(k==2){
                Vec3 tip=base.lerp(hit,reach).add(pol(a,.67,sin(a)*.85));
                cord(m,base,mid.add(pol(a,2,2)),tip,tip.add(pol(a+2,.7,.3)),.046,.024,0x776866,10);
            }else{
                Vec3 at=base.lerp(hit,reach);
                double s=k==1?.65:2.7;
                cord(m,at.add(pol(a,s,-s*.36)),at.add(pol(a+1,1.6*s,0)),at.add(pol(a+2,s,s*.44)),at.add(pol(a+3,s,s*.5)),.12,0,0x9f180c,12);
            }
        }
    }
    static Vec3 lip(double a,double r,double z){
        return new Vec3(cos(a)*r,sin(a)*r*.89,z);
    }
    static void maw(LithicMesh m,double t){
        double bite=ease((t-48)/10),r=6.6*ease((t-9)/31)*(1-ease((t-64)/19));
        if(r<.01)return;
        Vec3[] last=null;
        int sides=96;
        for(int k=0;k<=34;k++){
            double u=k/34.,f=min(1,u*1.32);
            Vec3[] ring=new Vec3[sides];
            for(int j=0;j<sides;j++){
                double a=j*TAU/sides+u*.37;
                double d=r*(.011+(.98-.91*bite)*pow(f,.67)+f*(.044*sin(a*9+u*5+t*.13)+.035*sin(u*55+a*2)+.072*sin(a*3+u*9)));
                if(k>26)d+=r*.17*sin((k-26)*PI/8);
                double z=r*(-1.39+1.84*f+.078*f*sin(a*7+u*8)+.048*sin(a*3)-max(0,u-.765)*5.4);
                ring[j]=lip(a,d,z);
                if(k<11||k>27||k%5!=1||j%3!=0||noise(j+k)<.17)continue;
                double h=r*(.086+.27*noise(k*97+j))*(1-.47*bite);
                Vec3 base=ring[j],tip=lip(a+.04,d-.77*h,z+.52*h);
                cord(m,base,base.add(0,0,h*1.21),tip.add(0,0,h*.34),tip,h*.184,0,mix(0x594334,0xd1be95,noise(j*5+k)*f),7);
            }
            if(last!=null)for(int j=0;j<sides;j++){
                int q=(j+1)%sides;
                int c=mix(0x020304,k>28?0x25201e:0x6d231b,f*(.57+.23*sin(j*.52+k*.19)+.18*sin(k*1.31+j*.15)));
                m.solid(last[j],last[q],ring[q],ring[j],c);
                if(k>=22&&k<=29&&j%4==0){
                    Vec3 x=ring[j],y=last[j];
                    cord(m,x,x.lerp(y,.3),x.lerp(y,.6),y,r*.015,r*.019,0x451915,2);
                }
            }
            last=ring;
        }
    }
}
