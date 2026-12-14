package com.tnc.tnc.client;
import static java.lang.Math.*;

/** Local coordinates around the altar. All strokes are double-sided ribbons. */
final class CrimsonFont {
    private static final double TAU=2*PI;
    private final TideSculpt.Surface out;
    private final double time,fade;
    CrimsonFont(TideSculpt.Surface out,double t,double f){this.out=out;time=t;fade=f;}
    static double ease(double x){x=max(0,min(1,x));return x*x*(3-2*x);}
    void v(double x,double y,double z,int c,double a){out.vertex(x,y,z,c,(float)min(1,max(0,fade*a)));}
    void radial(double r,double y,double a,int c,double f){v(r*cos(a),y,r*sin(a),c,f);}
    void step(double lo,double hi,double bottom,double top,int n,int side,int cap){
        for(int i=0;i<n;i++){
            double a=i*TAU/n,b=(i+1)*TAU/n;
            int c=i%2==0?side:((side&0xfefefe)>>1);
            radial(hi,bottom,a,c,1);radial(hi,bottom,b,c,1);radial(hi,top,b,side,1);radial(hi,top,a,side,1);
            radial(hi,top,a,cap,1);radial(hi,top,b,cap,1);radial(lo,top,b,cap,1);radial(lo,top,a,cap,1);
        }
    }
    private void stroke(double x,double y,double z,double a,double x1,double y1,double x2,double y2,double width,int c,double alpha){
        double k=atan2(y2-y1,x2-x1),dx=sin(k)*width,dy=-cos(k)*width;
        for(int i=0;i<4;i++){
            double h=i<2?1:-1,u=(i==0||i==3?x1:x2)+h*dx;
            v(x+u*cos(a),y+(i==0||i==3?y1:y2)+h*dy,z+u*sin(a),c,alpha);
        }
    }
    static final int[][] SIGILS={{2,8,1,5,5,7,3,5},{0,8,2,6,6,4,4,7},{1,7,0,4,4,2,4,8},{0,2,1,7,3,8,5,6},{0,4,2,4,4,6,4,8,6,8},{6,0,0,5,5,1,1,7},{2,6,1,4,4,8,3,7},{1,5,5,7,7,3,3,1,1,7}};
    void rune(int id,double r,double y,double a,double size,double alpha){
        double x=r*cos(a),z=r*sin(a);
        int[] shape=SIGILS[(id*17+id/7)%SIGILS.length];
        for(int pass=0;pass<2;pass++)for(int k=0;k<shape.length;k+=2){
            int l=shape[k],h=shape[k+1];
            stroke(x,y,z,a+PI*.5,(l%3-1)*size*.66,(l/3-1)*size,(h%3-1)*size*.66,(h/3-1)*size,
                size*(pass==0?.22:.075),pass==0?0xa00019:0xff4351,alpha*(pass==0?.61:1));
        }
    }
    void altar(){
        double rise=ease(time/14),collapse=ease((time-80)/10),lift=(rise-1)*1.4;
        for(int i=0;i<3;i++){
            double h=.12+i*.148+lift;
            step(i==2?0:6.6-i*.53,7.22-i*.53,h-.2,h,12,0x271728,0x3e2030);
            step(7.12-i*.53,7.24-i*.53,h-.095,h-.062,12,0x991328,0xff3e49);
        }
        for(int i=0;i<8;i++){
            double a=i*PI/4,base=6.34,x=cos(a)*base,z=sin(a)*base;
            double top=.42+ease((time-5-i%3*3)/19)*(i%2==0?3.65:2.53);
            for(int j=0;j<6;j++){
                double b=j*PI/3,k=b+PI/3;
                for(int l=0;l<4;l++){
                    double u=l==0||l==3?b:k,h=l<2?.18:top,w=l<2?.49:.3;
                    v(x+w*cos(u),h,z+w*sin(u),j%2==0?0x371327:0x150f1d,1);
                }
                v(x+.31*cos(b),top,z+.31*sin(b),0xad0920,1);v(x+.31*cos(k),top,z+.31*sin(k),0x600316,1);
                for(int l=0;l<2;l++)v(x,top+.83,z,0xff7270,1);
            }
            rune(i,5.9,top-.61,a,.33,rise);
        }
        for(int i=0;i<120;i++){
            double u=(i*.61803399+time*(.009+i%4*.0015))%1;
            double a=i*2.399963+time*.011*(i%2==0?1:-1);
            double r=(4.9+1.82*(i%7)/6.)*(1-.96*collapse);
            double opacity=ease((time-7-i%37)/10)*ease(u*7)*ease((1-u)*6);
            if(opacity>.005)rune(i,r,.65+u*(3.5+time*.045)*(1-.75*collapse),a,.14+.041*(i%5),opacity);
        }
        double width=.18+6.7*(1-collapse);
        if(time>=78)step(0,width,.5,.52+.09*collapse,48,0x890419,0xbe112c);
    }
    void blood(boolean self){
        for(int i=0;i<(self?8:26);i++){
            double phase=i*2.399963,age=(time*.039+i*.382)%1;
            double x=self?(i%2==0?.44:-.44):cos(phase)*.37,z=self?.59+.21*cos(phase):sin(phase)*.29;
            double y=self?.52+.13*sin(phase):.07+(i%5)*.245;
            double w=.07+.05*sin(phase)*sin(phase),height=(self?.61:.86)*(.74+.25*cos(phase+time*.2));
            for(int layer=0;layer<2;layer++)for(int j=0;j<6;j++)for(int k=0;k<4;k++){
                double f=(j+(k>1?1:0))/6.,u=age+f*.5,edge=(k==0||k==3?-1:1);
                double size=w*(1-f*f)*(layer==0?1.35:1);
                double q=edge*size+.098*f*sin(phase-u*10);
                v(x+q*cos(phase),y+height*(age*.46+f),z+q*sin(phase),layer==0?0xc01239:f>.77?0x330822:0x06030c,
                    sin(age*PI)*min(1,(1-f)*4)*(layer==0?.62:1));
            }
        }
    }
}
