package com.tnc.tnc.client;
import com.tnc.tnc.magic.water.GlacierFall;
import static java.lang.Math.*;

/** Cached unit spheres. Shared vertices carry continuous snow illumination, never per-face random colours. */
final class SnowGlobe {
    private record Sample(double x,double y,double z,int rgb){}
    private static final Sample[] NEAR=mesh(40,22), FAR=mesh(26,14);
    private static Sample[] mesh(int cols,int rows){
        Sample[] grid=new Sample[cols*(rows+1)],faces=new Sample[cols*rows*4];
        for(int j=0;j<=rows;j++)for(int i=0;i<cols;i++){
            double u=2*PI*i/cols,v=PI*(j/(double)rows-.5);
            double x=cos(u)*cos(v),z=sin(u)*cos(v),y=sin(v);
            double light=.78*y-.43*x+.29*z;
            double velvet=.025*sin(x*12+sin(z*9))*cos(y*14-z*4)+.017*cos(x*27-y*19)*cos(z*23);
            double k=max(0,min(1,.54+.58*light+velvet));
            double bloom=min(1,k*1.35);
            int r=(int)(122+133*k),g=(int)(174+81*(k*.66+bloom*.34)),b=(int)(216+39*bloom);
            grid[j*cols+i]=new Sample(x,y,z,r<<16|g<<8|b);
        }
        int n=0;
        for(int j=0;j<rows;j++)for(int i=0;i<cols;i++){
            int a=j*cols+i,b=j*cols+(i+1)%cols;
            faces[n++]=grid[a];faces[n++]=grid[a+cols];faces[n++]=grid[b+cols];faces[n++]=grid[b];
        }
        return faces;
    }
    static double centre(int i,double t,double height){
        double r=GlacierFall.size(i);
        return r+(height-r)*(1-GlacierFall.fall(t));
    }
    static void draw(TideSculpt.Surface out,int i,double t,double h,float alpha,boolean far){
        if(alpha<.004f)return;
        double r=GlacierFall.size(i)*LithicMesh.ease((t+1)/7);
        for(Sample p:far?FAR:NEAR)out.vertex(r*p.x,h+r*p.y,r*p.z,p.rgb,alpha);
    }
}
