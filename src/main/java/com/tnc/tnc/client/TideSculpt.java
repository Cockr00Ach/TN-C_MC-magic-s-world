package com.tnc.tnc.client;
import static java.lang.Math.*;
import com.tnc.tnc.magic.water.TideRhythm;
final class TideSculpt {
    static final double TAU=PI*2;
    interface Surface {void vertex(double x,double y,double z,int color,float opacity);}
    static void point(Surface v,double a,double r,double h,int c,float f){
        v.vertex(r*cos(a),h,r*sin(a),c,f);
    }
    static final int[] BLADE={0x81edff,0x1264b8,0x072e82,0x129ed8,0xb7ffff,0xffffff,0x37c5f2,0x063573};
    static final double[] CUT={1,.73,.51,.21,.055,0,.1,.65},BEVEL={0,.23,.34,.215,.07,0,-.12,-.22};
    static void blade(Surface v,double age,double limit,float alpha){
        double r=TideRhythm.ring(age,limit),spin=age*.071,side=age>=28?-1:1;
        if(r<.06)return;
        for(int i=0;i<144;i++){
            for(int j=0;j<8;j++){
                for(int k=0;k<4;k++){
                    int l=(j+(k>1?1:0))%8;
                    double a=(i+(k==1||k==2?1:0))*TAU/144;
                    double crest=pow(.5+.5*cos(9*a),3);
                    double w=min(r*.84,1.22+crest*1.96);
                    double h=(side>0?.82:1.22)+.14*sin(a*9+age*.13)+BEVEL[l]*(1+crest*.65);
                    point(v,a+spin+.046*CUT[l],r-w*CUT[l],h,BLADE[j],alpha*(j==0?.53f:.93f));
                }
            }
            for(int j=0;j<4;j++)for(int k=0;k<4;k++){
                double a=(i+(k==1||k==2?1:0))*TAU/144;
                double u=(i%16+(k==1||k==2?1:0))/16.;
                double q=(j+(k>1?1:0))*.25;
                double fin=sin(PI*u),step=.12+u*u*3.76+fin*1.53*q;
                double h=(side>0?.82:1.22)+fin*(.27+.84*q)+.12*sin(9*a+age*.13);
                int col=switch(j){case 0->0x084baf;case 1->0x0b9eda;case 2->0x37e2f4;default->0xdcffff;};
                point(v,a+spin-.09*fin*q,r-min(.86*r,step),h,col,alpha*.91f);
            }
            if(i%2==0){
                double a=spin+i*TAU/144,flow=(age*.09+i*.146)%1;
                double d=r-min(.8*r,1+3*flow);
                crystal(v,cos(a)*d,.77+sin(flow*PI)*1.33,sin(a)*d,.073+.04*sin(i),a,alpha*.8f);
            }
        }
    }
    // Distance from the leading lip, elevation and crest colours of a curling breaker.
    static final double[] X={3.75,2.85,2.07,1.48,.82,.18,-.39,-.64,-.39,.1,.6,.78,.53,-.22};
    static final double[] Y={0,.23,.97,1.84,2.48,2.72,2.58,2.03,1.73,2.04,1.91,1.19,.48,0};
    static final int[] SEA={0x164579,0x105a9b,0x167db9,0x26b4db,0x80efff,0xd2ffff,0xf1ffff,0x57e1ff,0x278acc,0x0750a4,0x072966,0x0c4c9b,0x26b6d5};
    static void burial(Surface v,double age,double radius,float alpha){
        burial(v,age,radius,alpha,false);
    }
    static void burial(Surface v,double age,double radius,float alpha,boolean abyss){
        double t=age%32,r=TideRhythm.inward(age,radius);
        float f=alpha*(float)min(1,min(t/5,(32-t)/4));
        double rise=min(1,t/9),scale=radius/12;
        for(int i=0;i<4;i++){
            double a=TAU*i/4+PI*.25,c=cos(a),s=sin(a);
            for(int b=0;b<28;b++)for(int j=0;j<X.length-1;j++)for(int k=0;k<4;k++){
                int l=j+(k>1?1:0);
                double u=(b+(k==1||k==2?1:0))/14.-1;
                double fall=sqrt(max(0,1-u*u));
                double froth=sin(u*17+t*.35+i)*.11+.07*cos(u*33-t*.24);
                double across=u*(3.2+2.2*sin(t*PI/32))*scale*(abyss?1.28:1);
                double x=min(radius*.92,r+(X[l]*rise+u*u*1.26+froth)*scale);
                double y=.09+Y[l]*scale*(abyss?1.48:1)*fall*rise*(1.1+froth+.15*sin(t*.27+u*3));
                v.vertex(c*x-s*across,y,s*x+c*across,abyss&&j<3?0x0754ae:SEA[j],f*(float)(fall*(j<3?.67:.91)));
            }
            for(int j=0;j<22;j++){
                double u=sin(j*78.12),p=(j*.618+age*.082)%1;
                double x=r-(.3+p*1.65)*scale,z=u*4.3*scale,h=rise*scale*(abyss?1.48:1)*(2.55*sqrt(1-u*u)+4*p*(1-p));
                crystal(v,c*x-s*z,h,s*x+c*z,.045+.09*(1-p),p*6,f);
            }
        }
        if(t>=26)for(int i=0;i<36;i++){
            double a=i*TAU/36,u=(t-26)/6,d=u*radius*.45;
            crystal(v,d*cos(a),.2+sin(u*PI)*scale*(abyss?1.62:1)*(2+3*abs(sin(i*45))),d*sin(a),(abyss?.34:.18)*(1-u),a,f);
        }
    }
    static final int[] ICE={0x629fcf,0xbdffff,0x77bde9,0xeaffff,0x3681c8};
    static void crystal(Surface v,double x,double y,double z,double r,double phase,float f){
        for(int i=0;i<5;i++){
            double a=phase+i*TAU/5,b=a+TAU/5;
            int col=ICE[i];
            v.vertex(x+.34*r,y+1.56*r,z,col,f);
            v.vertex(x+r*cos(a),y,z+r*sin(a),col,f);
            v.vertex(x-.26*r,y-1.2*r,z,col,f);
            v.vertex(x+r*cos(b),y,z+r*sin(b),col,f);
        }
    }
    // One solid spear of ice and a continuous, tapered wake. No offset copies of the tip.
    static void hail(Surface v,double x,double y,double z,double size,double a,float f,double length){
        crystal(v,x,y,z,size,a,f);
        for(int j=0;j<2;j++){
            double b=a+j*PI*.5,u=cos(b)*size*.69,w=sin(b)*size*.69;
            v.vertex(x-u,y,z-w,0x86dfff,f*.67F);
            v.vertex(x+u,y,z+w,0xc9fbff,f*.78F);
            v.vertex(x+u*.11,y+length,z+w*.11,0xeaffff,0);
            v.vertex(x-u*.11,y+length,z-w*.11,0xeaffff,0);
        }
    }
    static void winter(Surface v,int tier,double age,double r,double h,float f){
        int count=32+tier*26;
        for(int i=0;i<count;i++){
            double a=i*2.39996323,d=r*sqrt((i+.5)/count),p=(age*.016+i*.381966)%1;
            double x=d*cos(a)+.47*sin(p*9+i),y=(1-p)*h,z=d*sin(a)+.6*cos(p*13+i);
            double w=.125+.094*(.5+.5*sin(i*4.8));
            for(int j=0;j<3;j++){
                double b=a+j*PI/3+age*.03,u=cos(b)*w,l=sin(b)*w;
                v.vertex(x-u,y-l,z-w*.6,0xb8eeff,f);
                v.vertex(x-.24*l,y+.24*u,z,0xffffff,f);
                v.vertex(x+u,y+l,z+w*.6,0xdfffff,f);
                v.vertex(x+.24*l,y-.24*u,z,0xffffff,f);
            }
        }
        if(tier<3)return;
        for(int i=0;i<tier*14;i++){
            double t=(age+i*7)%20,p=min(1,t/16);
            double a=i*2.4+floor((age+i*7)/20)*.68,d=r*sqrt((i+.38)/(tier*14));
            double x=d*cos(a),z=d*sin(a),y=h*(1-p*p);
            double size=(.21+.068*(tier-2))*(1+.42*sin(i*13));
            if(t<16){
                hail(v,x,y+.14,z,size,t*.12,f*(float)min(1,t*2),size*3+p*p*1.85);
            }else for(int j=0;j<5;j++){
                double u=(t-16)*.25,q=j*TAU/5;
                crystal(v,x+cos(q)*u,.09+u*(1-u)*2.7,z+sin(q)*u,size*.5,q,f*(float)(1-u));
            }
        }
    }
}

