package com.tnc.tnc.client;

import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** World-space surfaces, shared by the renderer and the offline motion checks. */
final class TempestMesh {
    interface Sink { void vertex(Vec3 v,int rgb,double opacity); }
    final Sink out;
    final double t,fade;
    final int tier;
    static final double TAU=2*PI;
    TempestMesh(Sink sink,int rank,double time,double alpha){out=sink;tier=rank;t=time;fade=alpha;}
    static Vec3 polar(double r,double a,double h){return new Vec3(r*cos(a),h,r*sin(a));}
    static Vec3 sphere(double r,double a,double b){return polar(r*cos(b),a,r*sin(b));}
    void patch(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int col,double x,double y){
        out.vertex(a,col,x*fade);out.vertex(b,col,x*fade);out.vertex(c,col,y*fade);out.vertex(d,col,y*fade);
    }
    static int mix(int a,int b,double f){
        f=max(0,min(1,f));
        return ((int)((a>>16)*(1-f)+(b>>16)*f)<<16)|((int)((a>>8&255)*(1-f)+(b>>8&255)*f)<<8)|(int)((a&255)*(1-f)+(b&255)*f);
    }
    // One closed anvil with an irregular, stationary lip. Only inner illumination changes.
    static double billow(double x,double z){
        return .34*sin(6*x+3*z+sin(z*7))+.22*cos(9*z-4*x)+.18*sin(15*x-11*z)
            +.12*sin(21*z+6*x)+.07*cos(27*x+23*z);
    }
    Vec3 cloudPoint(double u,double v){
        double a=u*TAU,r=sin(PI*v),x=r*cos(a),z=r*sin(a);
        double scallop=.082*sin(5*a)+.05*cos(9*a)+.035*sin(17*a);
        double h=(tier==2?16:23)+(tier==2?3:4.2)*(cos(PI*v)*(1+.54*billow(x,z))+.18*billow(z,x));
        return polar((tier==2?18:29)*r*(1+scallop),a,h).multiply(1,1,.87);
    }
    int shadow(Vec3 p){
        double r=tier==2?18:29,x=p.x/r,z=p.z/r,h=p.y-(tier==2?16:23);
        double glint=pow(max(0,cos(t*.22+4*x+sin(z*5))),8)*pow(max(0,cos(t*.098)),4);
        int base=mix(0x0c1024,0x8d9fbe,.33+.31*billow(x,z)+.064*h+.33*pow(x*x+z*z,2));
        return mix(base,0x99ccff,glint*.82);
    }
    void cloud(){
        for(int i=0;i<88;i++){
            double u=i/88.,v=(i+1)/88.;
            Vec3 a=cloudPoint(u,0),b=cloudPoint(v,0);
            for(int j=1;j<=24;j++){
                Vec3 c=cloudPoint(v,j/24.),d=cloudPoint(u,j/24.);
                out.vertex(a,shadow(a),fade);out.vertex(b,shadow(b),fade);
                out.vertex(c,shadow(c),fade);out.vertex(d,shadow(d),fade);
                a=d;b=c;
            }
        }
    }
    static Vec3 cloth(double x,double u,double t,double run){
        double wave=7*u-.37*t,edge=pow(u,6)*(.12*cos(5*PI*x)-.19*abs(x));
        double fold=cos(3*PI*x+.5*sin(wave)*u);
        double length=u*1.29+edge;
        return new Vec3(x*(.33+.34*u)+.12*u*u*sin(wave),
            1.48-.085*abs(x)-length*(.97-.51*run)+.1*u*sin(wave+x*2),
            -.215-length*(.26+.82*run)-(.032+.069*u)*fold-.11*u*sin(wave+x));
    }
    void mantle(double run){
        for(int i=0;i<32;i++){
            double x=i/16.-1,y=x+.0625;
            Vec3 a=cloth(x,0,t,run),b=cloth(y,0,t,run);
            for(int j=1;j<=28;j++){
                double v=j/28.;
                Vec3 c=cloth(y,v,t,run),d=cloth(x,v,t,run);
                double ridges=.5+.5*cos(3*PI*(x+.03125)+.5*v*sin(7*v-.37*t));
                int col=mix(0x100e36,0x5344b5,ridges*(1-v*.56));
                boolean trim=i==0||i==31||j==28||j==3+(int)(abs(x)*4);
                if(trim)col=mix(0x528bff,0xdffaff,.5+.5*sin(10*v-t*.4+x));
                if(j==1)col=0xfde1a4;
                patch(a,b,c,d,col,trim?1:.93,trim?1:.93);
                a=d;b=c;
            }
        }
    }
    // Tapered rolling wave. The crest folds inward and breaks apart behind the leading edge.
    Vec3 curl(double angle,double f,double h,double r,double phase,int side){
        double strength=pow(max(0,sin(PI*f)),.48);
        double wave=angle*4+phase+f*3;
        double top=(tier==1?1.82:side<0?1.02:4.05)*strength*(1+.12*sin(wave)+.08*cos(7*angle-phase));
        double spread=tier==1?.4+.57*strength:.67+.33*strength;
        double dist=r*spread*(.88+.14*sin(PI*h)-.33*pow(h,4)+.04*cos(wave));
        return polar(dist,angle+side*(h*.51-.22*h*h),.075+top*h+.18*f);
    }
    void gale(){
        int count=tier==1?1:3;
        for(int k=0;k<count;k++){
            int side=k==2?-1:1;
            double base=t*TAU/24*side+PI*k;
            for(int i=0;i<48;i++){
                double x=i/48.,y=(i+1)/48.,a=base-side*x*(tier==1?4.95:k==2?4.8:2.12),b=base-side*y*(tier==1?4.95:k==2?4.8:2.12);
                double r=tier*1.9*(k==2?.72:1);
                Vec3 p=curl(a,x,0,r,base,side),q=curl(b,y,0,r,base,side);
                for(int j=1;j<=10;j++){
                    double v=j*.1;
                    Vec3 s=curl(b,y,v,r,base,side),z=curl(a,x,v,r,base,side);
                    double opacity=(j==10?.9:j==7?.56:.23+.1*cos(j*2+x*17))*sin(PI*y);
                    int color=j==10?0xf2fff8:j==7?0xbcffed:mix(k==1?0x168ac7:0x319e91,0x8affce,v);
                    patch(p,q,s,z,color,opacity*.85,opacity);
                    p=z;q=s;
                }
            }
        }
        for(int i=0;i<32*tier;i++){
            double f=(i*.618+t*.045)%1,a=i*2.4+t*.28,r=tier*1.85*(.63+.38*sin(i*13));
            Vec3 p=polar(r,a,.1+f*f*2.35);
            shard(p,polar(.27,a+PI/2,.1),polar(.054,a,.055),i%3==0?0xffefad:0xbaffdd,sin(PI*f));
        }
    }
    void shard(Vec3 p,Vec3 d,Vec3 w,int col,double alpha){
        patch(p.subtract(d),p.add(w),p.add(d),p.subtract(w),col,alpha*.47,alpha);
    }
    void shell(double r,double f,int color,double alpha){
        for(int j=0;j<16;j++){
            double v=(j-8)*PI/16,w=v+PI/16;
            Vec3 p=sphere(r,0,v),q=sphere(r,0,w);
            for(int i=1;i<=36;i++){
                double a=i*TAU/36;
                Vec3 s=sphere(r,a,w),z=sphere(r,a,v);
                double glint=.5+.5*cos(v*9+sin(a*3+t*.09)*1.3+t*.24);
                double value=alpha*(.24+.76*glint*glint);
                patch(p,q,s,z,mix(color,0xe1fff8,glint*.56+f*.22),value*.55,value);
                p=z;q=s;
            }
        }
    }
    void pressure(double maxR,double radius,double f,boolean flight){
        double r=max(radius,.055*maxR);
        if(tier!=5||flight)shell(r,f,0x128486,.27+.22*f);
        int n=flight?12:18+tier*6;
        for(int i=0;i<n;i++){
            double a=i*2.39996,b=asin(2*(i+.5)/n-1),u=(t*.037+i*.38197)%1;
            double span=(flight?.4:1.18)*maxR*(1-.66*f);
            double d=r*.93+span*pow(1-u,1.6);
            double width=(.18+.07*sin(i*14))*sin(PI*u);
            double theta=a+.22*sin(u*PI+i);
            for(int j=0;j<5;j++){
                double k=j*.2,l=k+.2;
                Vec3 v=sheet(d,span,theta,b,width,k,-1),w=sheet(d,span,theta,b,width,k,1);
                Vec3 x=sheet(d,span,theta,b,width,l,1),y=sheet(d,span,theta,b,width,l,-1);
                patch(v,w,x,y,j==0?0xdffff7:0x58efc9,(1-k)*sin(PI*u)*.8,(1-l)*sin(PI*u)*.62);
            }
        }
        if(tier!=5&&f>.72)shell(r*1.11,f,0xc4fff4,(f-.72)*2.5);
    }
    Vec3 sheet(double d,double span,double a,double b,double width,double u,int side){
        double k=width*(1-u*.87)*side;
        return sphere(d+span*u*.56,a+k+.23*u*u,b+.12*sin(u*PI)+k*.51);
    }
    void burst(double reach,double f){
        double r=reach*(1-pow(1-f,3));
        shell(max(.02,r),1,0x73fbd3,.44*(1-f));
        if(f<.42)shell(reach*(.04+.29*f),1,0xe0fffb,1-f/.42);
        for(int i=0;i<3;i++)for(int j=0;j<64;j++){
            double a=j*TAU/64,b=(j+1)*TAU/64,d=r*(1-i*.16),h=r*(i-1)*.135;
            patch(polar(d,a,h),polar(d,b,h),polar(d*.9,b,h+r*.033),polar(d*.9,a,h+r*.033),i==0?0xefffff:0x89ffdf,1-f,0);
        }
        for(int i=0;i<96;i++){
            Vec3 dir=sphere(1,i*2.4,asin((i+.5)/48-1));
            double len=r*(.68+.31*sin(i*5.7));
            shard(dir.scale(len),dir.scale(len*.26),polar(.014*r,i*2.4+PI/2,.008*r),i%4==0?0xffffff:0x74fcd5,1-f);
        }
    }
}
