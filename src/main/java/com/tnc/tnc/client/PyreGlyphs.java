package com.tnc.tnc.client;
import java.io.*;
import static java.lang.Math.*;

/** Original inscription paths, tessellated offline. Both sides use the same untextured pass. */
final class PyreGlyphs {
    private record Layer(int[] heat,float[] coords){}
    private static final Layer[] PARTS=read();
    private static final double[] SPIN={.0045,-.011,.018};
    private static Layer[] read(){
        Layer[] parts=new Layer[3];
        try(var in=new DataInputStream(PyreGlyphs.class.getResourceAsStream("/assets/tnc/models/pyre9.bin"))){
            for(int j=0;j<3;j++){
                int n=in.readInt();int[] heat=new int[n];float[] coords=new float[n*8];
                for(int i=0;i<n;i++){
                    heat[i]=in.readInt();
                    for(int k=0;k<8;k++)coords[i*8+k]=in.readFloat();
                }
                parts[j]=new Layer(heat,coords);
            }
            return parts;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    static void emit(TideSculpt.Surface out,double r,double t,double fade,WindEarthGeometry.Ground ground){
        for(int j=0;j<3;j++){
            Layer part=PARTS[j];
            double size=r*1.077*(j==2?1+.022*sin(t*.09):1);
            double a=SPIN[j]*t,cs=cos(a)*size,sn=sin(a)*size;
            double pulse=.92+.08*sin(t*.16+j*2);
            for(int i=0;i<part.heat.length;i++){
                int f=part.heat[i];
                int edge=f<215?0xff4408:0xff8912,core=f<215?0xffc333:0xfff5ac;
                float alpha=(float)(fade*pulse);
                for(int k=0;k<4;k++){
                    int n=i*8+k*2;
                    double u=part.coords[n],v=part.coords[n+1];
                    double x=cs*u-sn*v,z=-sn*u-cs*v;
                    double y=ground==null?-.036*j:ground.y(x,z)+.16+.026*j;
                    out.vertex(x,y,z,k<2?edge:core,alpha);
                }
            }
        }
    }
}
