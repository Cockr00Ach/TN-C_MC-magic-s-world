package com.tnc.tnc.client;

import com.tnc.tnc.magic.water.GlacierFall;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.client.LithicMesh.*;
import static java.lang.Math.*;

/** Geometry for the wind aperture, compressed snow and the pyre's raised flame tips. */
final class RitualMesh {
    static final int[] SNOW={0x5483bb,0x82b2dc,0xb2d8ee,0xd3eefb,0xeafaff,0xffffff};
    static final int[] ICE={0x436ca0,0x719ac9,0x91d1eb,0xacf4ff,0xdbffff,0xffffff};
    static final Vec3 UP=new Vec3(0,1,0);
    private RitualMesh(){}
    static void flares(LithicMesh m,double r,boolean sky){
        for(int i=0;i<48;i++){
            double a=i*TAU/48+m.t*.0045;
            double h=r*(i%6==0?.18:.065)*(.85+.28*sin(i*33+m.t*.36));
            Vec3 base=pol(a,r*.946,0);
            Vec3 normal=pol(a+PI*.5,r*.019,0);
            Vec3 bend=base.add(pol(a+.84,.39*h,(sky?-1:1)*h*.55));
            Vec3 tip=base.add(pol(a+1.7,.34*h,(sky?-1:1)*h));
            m.face(base.subtract(normal),base.add(normal),bend.add(normal.scale(.53)),bend.subtract(normal.scale(.53)),0xff8218,.86);
            m.face(bend.subtract(normal.scale(.53)),bend.add(normal.scale(.53)),tip,tip,0xffdc69,.92);
        }
    }
    static void iris(LithicMesh m,double r){
        // Closed oblate core stays visible to observers above, below and at eye level.
        for(int i=0;i<72;i++){
            double a=TAU*i/72,b=a+TAU/72;
            for(int side=-1;side<=1;side+=2){
                Vec3 centre=new Vec3(0,side*.20*r,0);
                Vec3 x=pol(a,.31*r,side*.145*r),y=pol(b,.31*r,side*.145*r);
                Vec3 u=pol(a,.41*r,0),v=pol(b,.41*r,0);
                m.solid(centre,x,y,centre,0x031220);
                m.solid(x,u,v,y,0x063a45);
                Vec3 l=pol(a,.454*r,side*.026*r),n=pol(b,.454*r,side*.026*r);
                m.solid(u,l,n,v,0xdbfff9);
                m.face(l,n,pol(b,.57*r,side*.045*r),pol(a,.57*r,side*.045*r),0x35e6ce,.68);
            }
        }
        for(int i=0;i<11;i++)for(int j=0;j<26;j++){
            double u=j/26.,v=(j+1)/26.;
            double phase=i*TAU/11-m.t*.067;
            double k=(.12+.08*cos(i*2+m.t*.07));
            double dh=.055*sin(i*13);
            Vec3 a=lip(phase,u,dh,r),b=lip(phase,v,dh,r);
            Vec3 c=lip(phase+k*(1-v),v,dh+.064,r),d=lip(phase+k*(1-u),u,dh+.064,r);
            m.face(a,b,c,d,i%3==0?0xe1fff8:0x6affcb,.91*(1-u));
            m.face(d,c,lip(phase+.51*(1-v),v,dh+.08,r),lip(phase+.51*(1-u),u,dh+.08,r),0x168f9c,.5*(1-u));
        }
    }
    private static Vec3 lip(double phase,double u,double dy,double r){
        double a=phase+u*2.15;
        return pol(a,r*(.432+.78*u),r*(dy+.21*u*sin(2*a)+.17*u));
    }
    static void powder(LithicMesh m,int index,double t,double height){
        double radius=GlacierFall.size(index);
        double f=GlacierFall.fall(t),reach=GlacierFall.reach(index);
        if(t<GlacierFall.CONTACT){
            double h=radius+(height-radius)*(1-f);
            double size=radius*ease((t+1)/7);
            for(int i=0;i<22;i++){
                double q=(noise(i+9)+t*.077)%1;
                double a=i*GOLD+.053*t;
                Vec3 p=pol(a,size*(.85+.24*q),h+q*size*2.45);
                m.chip(p,.095,.12+q*.35,.12,a,ICE[2+i%4]);
            }
        }else{
            double u=(t-GlacierFall.CONTACT)/(GlacierFall.PERIOD-GlacierFall.CONTACT);
            double d=reach*(1-pow(1-u,3));
            for(int i=0;i<42;i++){
                double a=i*TAU/42,b=(i+1)*TAU/42;
                double y=4*u*(1-u)*radius*(.31+.67*noise(i*3));
                Vec3 l=pol(a,d,.07),n=pol(b,d,.07);
                m.face(l,n,pol(b,d*.76,y),pol(a,d*.76,y*.84),ICE[3+i%3],1-u);
                Vec3 p=pol(a,d*(.65+.43*noise(i+37)),y*1.24);
                double w=(1-u)*.33;
                m.chip(p,w,2*w,w,a+t*.23,SNOW[i%4+2]);
            }
        }
    }
}
