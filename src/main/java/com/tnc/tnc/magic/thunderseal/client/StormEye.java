package com.tnc.tnc.magic.thunderseal.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.client.lightning.LightningTheme;
import com.tnc.tnc.magic.thunderseal.*;
import org.joml.Matrix4f;
import static com.tnc.tnc.client.lightning.LightningBoltGeometry.*;
import static java.lang.Math.*;

final class StormEye {
    static double height(int tier){return 7+2.4*tier;}
    static void draw(ThunderSealEntity seal,VertexConsumer out,Matrix4f m,double age,int theme,
                     float fade,double x,double y,double z){
        int t=seal.tier(),blue=LightningTheme.BLUE;
        double h=height(t),r=ThunderSealRules.radius(t);
        double beat=age-ThunderSealRules.charge(t),end=age-ThunderSealRules.finish(t);
        double phase=beat<0?12:beat%12;
        double rise=min(1,age/14),pull=max(0,min(1,1+end/11));
        long seed=seal.getId()*113L+(long)(age/3);
        boolean near=x*x+y*y+z*z<64*64;
        if(end<9){
            float a=fade*(float)(rise*min(1,1-end/9));
            double crown=(3+r*.76)*rise*(1-.82*pull*pull);
            billboardFlash(out,m,0,h,0,(float)(2+t*.33+pull*2),blue,.73f*a,x,y,z);
            // Forked sky currents spiral inward and pinch off before the main strike.
            int arms=near?3+t:3;
            for(int i=0;i<arms;i++){
                double angle=age*.041+2*PI*i/arms+pull*1.55;
                double dx=crown*cos(angle),dz=crown*sin(angle);
                double bx=.54*crown*cos(angle+.84),bz=.54*crown*sin(angle+.84);
                double high=h+rise*(2+1.5*cos(angle*3));
                arc(out,m,dx,high,dz,bx,h+1,bz,seed+47*i,.14f,a,theme,x,y,z);
                arc(out,m,bx,h+1,bz,0,h,0,seed+53*i,.19f,a,blue,x,y,z);
                if(near)arc(out,m,dx,high,dz,dx*1.46,high+3,dz*1.46,
                    seed+79*i,.073f,a*.64f,blue,x,y,z);
            }
            if(beat>=0&&end<0&&phase<6){
                float force=a*(float)(1-phase/6);
                int slot=((int)beat/12)%ThunderSealRules.count(t);
                var node=seal.node(slot,age);
                bolt(out,m,0,h,0,node.x,node.y+ThunderSealRules.height(t)*.73,node.z,
                    seed+83,.24f+.035f*t,force,blue,near?2:0,x,y,z);
                arc(out,m,node.x,node.y+.18,node.z,0,.2,0,seed+19,.22f,force,theme,x,y,z);
                SealLattice.ring(out,m,r*(.1+.9*phase/6),.23,blue,.12f,force,x,y,z);
            }
            if(end<0&&pull>0){
                int count=ThunderSealRules.count(t);
                for(int i=0;i<count;i++){
                    var node=seal.node(i,age);
                    arc(out,m,node.x,node.y+ThunderSealRules.height(t)*.73,node.z,0,h,0,
                        seed+i*61,.08f+.13f*(float)pull,a*(float)pull,theme,x,y,z);
                }
                bolt(out,m,0,40,0,0,h,0,seed,.44f,a*(float)pull,blue,2,x,y,z);
            }
        }
        if(end<0)return;
        double wave=1-pow(1-min(1,end/17),3);
        float energy=fade*(float)(1-.65*wave);
        double radius=.45+(r+1.55)*wave;
        SealLattice.ring(out,m,radius,.18,blue,.24f,energy,x,y,z);
        SealLattice.ring(out,m,.88*radius,.36,theme,.09f,energy,x,y,z);
        int spokes=near?6+t:4;
        for(int i=0;i<spokes;i++){
            double angle=2*PI*i/spokes+seal.getId();
            double dx=radius*cos(angle),dz=radius*sin(angle);
            double lift=(2+t*.87)*sin(PI*min(1,end/19))*(.8+.2*cos(i*17));
            if(lift>.1)arc(out,m,dx,.14,dz,dx*1.17,lift,dz*1.17,seed+127*i,
                .18f,energy,i%2==0?theme:blue,x,y,z);
        }
    }
}
