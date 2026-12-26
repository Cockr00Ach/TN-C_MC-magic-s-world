package com.tnc.tnc.client;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

/** Local-space rock surfaces. Shared with the baked missile and Blockbench exporters. */
final class LithicMesh {
    interface Sink {void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,double alpha);}
    interface Ground {double y(double x,double z);}
    final Sink sink;
    final double t,alpha;
    final int rank;
    static final double TAU=2*PI, GOLD=2.39996323;
    static final int[] SHALE={0x29242c,0x49383b,0x765044,0xa77a55,0xceaa76,0xf6cb81};
    static final int[] SLATE={0x171c26,0x2d303e,0x464457,0x70666a,0x998272,0xb9a692};
    static final int[] JADE={0x153330,0x25564b,0x399c78,0x86e0a3,0xd7ffd2};
    LithicMesh(Sink s,int k,double t,double fade){sink=s;rank=k;this.t=t;alpha=fade;}
    static double sat(double x){return min(1,max(0,x));}
    static double ease(double x){x=sat(x);return x*x*(3-2*x);}
    static double noise(int n){int a=n*0x9e3779b9;a=(a^(a>>>16))*0x7feb352d;a=(a^(a>>>15))*0x846ca68b;return ((a^(a>>>16))&65535)/65535.;}
    static Vec3 pol(double a,double r,double y){return new Vec3(r*cos(a),y,r*sin(a));}
    static Vec3 dir(int i,int n){double y=2*(i+.5)/n-1;return pol(i*GOLD,sqrt(1-y*y),y);}
    static int mix(int a,int b,double s){return TempestMesh.mix(a,b,s);}
    void face(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb,double f){if(f*alpha>.002)sink.quad(a,b,c,d,rgb,min(1,f*alpha));}
    void solid(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int rgb){face(a,b,c,d,rgb,1);}
    // Faceted stone, with distinct sides and no overlapping interior cubes.
    void chip(Vec3 at,double w,double h,double z,double spin,int color){
        Vec3 x=pol(spin,w,0),v=pol(spin+PI/2,z,0),u=new Vec3(.17*w,h,0);
        Vec3 a=at.subtract(x).subtract(v),b=at.add(x).subtract(v),c=at.add(x).add(v),d=at.subtract(x).add(v);
        Vec3 e=a.add(u),f=b.add(u),g=c.add(u),j=d.add(u);
        int dark=mix(color,0x151121,.44),light=mix(color,0xffdcac,.23);
        solid(a,e,f,b,color);solid(b,f,g,c,dark);solid(c,g,j,d,color);solid(d,j,e,a,dark);
        solid(e,j,g,f,light);solid(a,b,c,d,dark);
    }
    Vec3 shell(int i,int j,int n,int rows,double r,int seed){
        i=Math.floorMod(i,n);
        double a=i*TAU/n,lat=PI*(j/(double)rows-.5);
        double v=r*(1+.12*(noise(i+37*j+seed)-.5)*cos(lat));
        return pol(a+.08*sin(j*3+seed),cos(lat)*v,sin(lat)*v);
    }
    void orb(double r,int n,int rows,int seed,int hot,int[] pal,double gap){
        for(int i=0;i<n;i++)for(int j=0;j<rows;j++){
            Vec3 a=shell(i,j,n,rows,r,seed),b=shell(i,j+1,n,rows,r,seed),c=shell(i+1,j+1,n,rows,r,seed),d=shell(i+1,j,n,rows,r,seed);
            int id=i*59+j*31+seed;
            Vec3 mid=a.add(b).add(c).add(d).scale(.25);
            int shade=(int)min(pal.length-1,max(0,noise(id)*2.95+1.05+mid.normalize().dot(new Vec3(-.8,1.3,.44))));
            if(gap>0){
                double f=gap*(.38+noise(id+1));
                solid(a,b,c,d,hot);
                a=a.lerp(mid,f);b=b.lerp(mid,f);c=c.lerp(mid,f);d=d.lerp(mid,f);
                double lift=1.012+.07*noise(id+2);
                Vec3 e=a.scale(lift),g=b.scale(lift),h=c.scale(lift),l=d.scale(lift);
                if(j>0)solid(a,e,l,d,pal[1]);
                solid(b,g,e,a,pal[0]);
                if(j<rows-1)solid(c,h,g,b,pal[2]);
                solid(d,l,h,c,pal[0]);
                a=e;b=g;c=h;d=l;
            }
            solid(a,b,c,d,pal[shade]);
        }
    }
    // Convex fragments from a spherical Voronoi diagram. Each plate has an independent
    // recessed foot, bevel and fractured crown. No edges parallel to latitude rings.
    void geode(Vec3[][] cells,double radius,int type){
        for(int i=0;i<cells.length;i++){
            Vec3[] pts=cells[i];Vec3 mid=Vec3.ZERO;
            for(Vec3 p:pts)mid=mid.add(p);
            mid=mid.normalize();
            boolean fire=type==5,seed=type==2;
            double height=fire?.98+.086*noise(i+16):.98+.24*noise(77+i);
            if(type==3&&i%5==0)height+=.16;
            double gap=(fire?.29:seed?.19:type==1?.023:.083)*(.33+noise(i+6));
            Vec3 crown=mid.scale(radius*(height+.062));
            int hot=fire?0xffff99:seed?0xffcb55:type==3?0xff7d22:0x291b18;
            int[] pal=fire?new int[]{0x9b2818,0xcd3c12,0xff6a13,0xff9420,0xffb630,0xffe968}:
                type==1?SHALE:seed||i%4!=0?SLATE:SHALE;
            int shade=(int)max(0,min(5,1.65+.86*mid.y-.87*mid.x+2.55*noise(i+47)));
            if(type==1&&i%5==0)pal=new int[]{0x473124,0x67472b,0x6f6631,0x928347,0xb3a251,0xd4b583};
            double depth=radius*(fire?.92:.83);
            for(int j=0;j<pts.length;j++){
                Vec3 a=pts[j],b=pts[(j+1)%pts.length];
                Vec3 l=a.lerp(mid,gap).scale(radius*height),r=b.lerp(mid,gap).scale(radius*height);
                Vec3 x=a.scale(depth),y=b.scale(depth);
                int index=(int)max(0,min(5,shade+floor((a.y-mid.y)*2+noise(i+j*3))));
                int flank=fire?mix(0xff7518,0xffed56,noise(j+i*21)):seed?mix(0x80471f,hot,noise(i+17)):pal[0];
                solid(x,y,mid.scale(depth),mid.scale(depth),hot);
                solid(x,y,r,l,flank);
                Vec3 s=l.lerp(crown,.15),u=r.lerp(crown,.15);
                solid(l,r,u,s,pal[max(0,index-1)]);
                solid(s,u,crown,crown,pal[index]);
            }
        }
    }
    void missile(){
        geode(rank==1?LithicCells.LOAM:LithicCells.BASALT,rank==1?.42:.45,rank);
        if(rank==2)for(int i=0;i<5;i++){
            double a=i*GOLD;
            pinnacle(pol(a,.28,-.25),.11,.53,.94,a,1+i,true);
        }
    }

    // Oblique basalt cleavage, five beds with different slopes, narrow mineral seams.
    void pinnacle(Vec3 foot,double width,double h,double tilt,double angle,int seed,boolean vein){
        int n=7;
        double[] y={-.025,.135,.34,.38,.69,.74,1};
        double[] w={.54,.51,.405,.429,.272,.28,0};
        Vec3[] prev=new Vec3[n],next=new Vec3[n];
        for(int j=0;j<y.length;j++){
            for(int i=0;i<n;i++){
                double a=i*TAU/n+angle;
                double f=y[j]+(j==0||j==6?0:(.105*sin(a+seed)+.039*noise(i+seed))*(1-y[j]*.4));
                next[i]=foot.add(pol(angle,tilt*width*f*f,h*f)).add(pol(a+f*.23,width*w[j]*(.84+.3*noise(seed+i)),0));
            }
            if(j>0)for(int i=0;i<n;i++){
                int k=(i+1)%n;
                int shade=(int)min(5,max(1,2.05+1.41*cos(angle+TAU*i/n+1)+j*.25+noise(i*13+j+seed)));
                int color=j==3||j==5?(vein&&i%3!=1?(j==3?0xc98132:0xffda79):SLATE[0]):(seed%3==0?SHALE:SLATE)[shade];
                solid(prev[i],next[i],next[k],prev[k],color);
            }
            Vec3[] tmp=prev;prev=next;next=tmp;
        }
    }
    void spire(double w,double h,int seed){
        pinnacle(Vec3.ZERO,w,h,.29,seed,seed,true);
        int count=rank>=4?6:3;
        for(int i=0;i<count;i++){
            double a=TAU*i/count+seed;
            pinnacle(pol(a,w*.36,0),w*(.36+.22*noise(i)),h*(.26+.43*noise(seed+i+3)),.69,a,seed+i+1,i%2==1);
        }
    }
    // Individual split shield lamellae with deep bevels, basalt sidewalls and geode.
    void plate(double x,double y,double z,double w,double h,double tilt,int[] palette,int seed){
        Vec3[] prev=new Vec3[6],next=new Vec3[6];
        for(int j=0;j<3;j++){
            double s=j==2?.73:j==1?1:.84;
            for(int i=0;i<6;i++){
                double a=i*PI/3,v=h*cos(a)*s,u=w*sin(a)*s;
                next[i]=new Vec3(x+u+v*tilt,y+v,z+(j==2?.105:j==1?.045:-.075)-.18*abs(x+u)+.017*sin(i*7+seed));
            }
            if(j>0)for(int i=0;i<6;i++){
                int k=(i+1)%6;
                solid(prev[i],next[i],next[k],prev[k],palette[j==1?0:1+(i+2)%4]);
            }
            if(j==0)for(int i=1;i<5;i++)solid(next[0],next[i],next[i+1],next[i+1],palette[1]);
            var tmp=prev;prev=next;next=tmp;
        }
        Vec3 mid=new Vec3(x,y,z+.15-.18*abs(x));
        for(int i=0;i<6;i++)solid(prev[i],mid,prev[(i+1)%6],prev[(i+1)%6],palette[min(palette.length-1,new int[]{4,2,1,2,3,4}[i])]);
    }
    // Soul-like palette.  The core is deliberately restrained so the shield reads as
    // a heavy relic instead of a bright gold toy.
    static final int[] BASALT={0x090b12,0x141821,0x222936,0x343846,0x4b4a53};
    static final int[] AMBER={0x3c2118,0x704022,0xa66a32,0xc38d4c,0xe6c078};
    void shield(){
        // A battered kite shield: deep rim, recessed boss and a broken mineral vein.
        plate(0,0,0,.50,.82,.045,BASALT,3);
        plate(0,.02,.12,.365,.63,.12,BASALT,1);
        plate(.025,.09,.205,.19,.39,.16,AMBER,2);
        plate(-.01,.10,.235,.11,.24,.16,new int[]{0x211720,0x49302a,0x775438,0xa37a48,0xd0a866},4);
        for(int s:new int[]{-1,1}){
            plate(s*.34,.12,.19,.18,.45,s*.31,BASALT,5+s);
            plate(s*.245,-.31,.205,.17,.37,s*.46,BASALT,7+s);
            plate(s*.365,.43,.115,.09,.35,s*.52,AMBER,9+s);
            if(rank>=2)plate(s*.46,.18,.09,.075,.24,s*.62,BASALT,8+s);
            if(rank>=4)plate(s*.37,-.10,.239,.055,.22,s*.37,AMBER,3+s);
        }
        plate(-.12,.44,.22,.30,.29,.48,BASALT,2);
        plate(.18,.34,.25,.16,.18,.63,BASALT,4);
        plate(-.06,-.58,.144,.14,.22,-.18,BASALT,3);
        plate(.012,.015,.31,.072,.18+.024*sin(t*.19),.24,AMBER,7);
        if(rank>=3)plate(-.26,.60,.155,.10,.36,.48,BASALT,8);
        // Hairline cracks are kept narrow and asymmetrical, like chipped relic metal.
        crack(-.06,.28,.18,.02,.018,0xc08b4d);
        crack(.18,.02,.30,-.28,.014,0x775034);
        crack(-.13,-.06,-.27,-.34,.014,0x9c6b3c);
        crack(.02,.29,-.10,.54,.012,0x5b3d2c);
    }
    void sovereign(){
        // The armor is a relic cuirass, not a symmetric block.  Shoulder fragments
        // sit at different elevations and the core is recessed behind a black collar.
        plate(0,4.7,0,2.9,3.65,0,BASALT,4);
        plate(-.34,4.82,.78,1.18,2.54,-.08,BASALT,2);
        plate(.40,4.66,.84,1.05,2.28,.11,BASALT,3);
        for(int s:new int[]{-1,1}){
            for(int i=0;i<3;i++){
                plate(s*(1.28-.29*i),5.78-.99*i,.75,1.13,.96,s*.76,BASALT,i+1);
                plate(s*(1.31-.29*i),5.19-.99*i,.83,.72,.20,s*1.36,AMBER,i);
                plate(s*(3.18+.21*i),6.58-.56*i,.13,1.20,.96,s*.48,BASALT,4+i);
                plate(s*(.90+i*.47),8.18-.2*i,.1,.30,1.72-.28*i,s*.46,i==1?AMBER:BASALT,i);
            }
            plate(s*3.62,3.80,.46,.94,1.82,-s*.26,BASALT,2);
            plate(s*.49,7.46,1.28,.39,.14,s*1.32,AMBER,2);
            plate(s*.71,7.13,1.31,.27,.67,s*.51,BASALT,5);
        }
        plate(0,7.60,.92,1.20,1.56,0,BASALT,3);
        plate(0,7.98,1.38,.29,.92,0,new int[]{0x11131a,0x252936,0x3d3b44,0x57505a,0x796f73},3);
        plate(0,5.30,1.22,.70,1.36,0,AMBER,1);
        plate(0,5.30,1.43,.35,.83+.1*sin(t*.17),0,BASALT,2);
        crack(-1.8,4.25, -.62,5.05,.028,0xa77643);
        crack(.44,4.90,1.74,5.66,.021,0x7b5637);
        crack(-.2,6.10,.42,7.04,.018,0xc28d4d);
    }
    private void crack(double x1,double y1,double x2,double y2,double width,int color){
        Vec3 a=new Vec3(x1,y1,.46),b=new Vec3(x2,y2,.46),d=b.subtract(a).normalize(),n=new Vec3(-d.y*width,d.x*width,0);
        solid(a.add(n),b.add(n),b.subtract(n),a.subtract(n),color);
    }
    static Vec3 seam(int i){
        return new Vec3(com.tnc.tnc.magic.FaultRules.offset(i),0,i*1.55);
    }
    void fault(Ground g,double length,double width){
        for(int i=0;i<length;i++){
            double q=ease((t-i*1.35)/6);
            if(q==0)continue;
            Vec3 a=seam(i),b=seam(i+1);
            double wa=width*(.69+.51*noise(i))*q,wb=width*(.69+.51*noise(i+1))*q;
            Vec3 l=new Vec3(a.x-wa,g.y(a.x,a.z)+.068,a.z),r=l.add(2*wa,0,0);
            Vec3 n=new Vec3(b.x-wb,g.y(b.x,b.z)+.068,b.z),m=n.add(2*wb,0,0);
            solid(l,n,m,r,0x100f19);
            if(rank>=3){
                double fa=.27+noise(i+145)*.33,fb=.27+noise(i+146)*.33;
                face(l.lerp(r,fa).add(0,.016,0),n.lerp(m,fb).add(0,.016,0),n.lerp(m,fb+.09).add(0,.016,0),l.lerp(r,fa+.09).add(0,.016,0),0xff9826,q*.97);
            }
            for(int side:new int[]{-1,1}){
                Vec3 x=side<0?l:r,z=side<0?n:m;
                Vec3 p=x.add(side*.13,q*width*(.18+.55*noise(i*11+side)),0),v=z.add(side*.13,q*width*(.18+.55*noise((i+1)*11+side)),0);
                solid(x,z,v,p,i%2==0?0x482e27:0x624132);
                solid(p,v,z.add(side*width,0,0),x.add(side*width,0,0),SHALE[2+i%3]);
                if(i%3==1){
                    Vec3 tail=x.add(side*(width+1.8*q),0,1);
                    solid(x,x.add(0,.002,.26),tail,tail,0x1d1318);
                }
                double f=sat((t-i*1.35)/19);
                if(f<1)chip(p.add(side*f*1.5,5*f*(1-f),0),.18,.44,.27,i+f*5,SHALE[i%4]);
            }
        }
    }
    Vec3 mudPoint(Ground g,double r,double a,double f){
        double d=r*f*(.97+.023*sin(7*a)+.025*cos(11*a)),x=d*cos(a),z=d*sin(a);
        double wave=.044*sin(d*3+t*.12+sin(a*4));
        if(rank==2)wave+=1.14*exp(-pow((f-.69)*7,2))*(.9+.26*cos(6*a+t*.09));
        if(rank==3)wave+=.38*sin(a*3+d*1.4+t*.15)*f;
        if(rank==4||rank==5)wave+=1.26*pow(.5+.5*cos(z*1.2-t*.165),3);
        return new Vec3(x,g.y(x,z)+.105+wave,z);
    }
    void bog(Ground g,double r){
        int[] mud={0x342724,0x44302b,0x543a30,0x634536,0x725440,0x836345};
        for(int i=0;i<56;i++){
            double a=i*TAU/56,b=(i+1)*TAU/56;
            Vec3 p=mudPoint(g,r,0,0),q=p;
            for(int j=1;j<=14;j++){
                Vec3 x=mudPoint(g,r,a,j/14.),z=mudPoint(g,r,b,j/14.);
                double band=sin(3*a+j*.87+t*.084);
                double light=rank==4?(x.y-g.y(x.x,x.z))*3:rank==3?band*1.4:0;
                int k=(int)max(0,min(5,1.4+light+noise(i*87+j)*2.7));
                int soil=rank==3?mix(mud[k],0xedb862,.32+.22*band):rank==2&&j<9?mix(0x160f19,mud[k],.42*j/9):mud[k];
                if(rank==2&&j>=9&&j<=11)soil=mix(soil,0xc68145,.36);
                if(rank>=4&&light>2.55)soil=mix(soil,0xfcd79a,.54);
                solid(p,q,z,x,soil);
                if(j==14){
                    solid(x,z,z.add(0,-.94,0),x.add(0,-.94,0),mud[1]);
                    if(i%3!=0)chip(x,.28,.17,.48,a,mud[2+i%4]);
                    if(i%4==0)for(int blade=0;blade<5;blade++){
                        Vec3 tip=x.add(.31*sin(blade+i),.32+.68*noise(i*6+blade),.27*cos(blade));
                        Vec3 base=x.add(pol(blade,.18,-.13));
                        solid(base,base.add(.09,0,.07),tip,tip,blade%2==1?0x76803e:0x484c2b);
                    }
                }
                p=x;q=z;
            }
        }
        for(int i=0;i<22+rank*6;i++){
            double f=(t*.024+noise(i))%1;
            double a=GOLD*i-(rank==3?t*.037:0),v=.15+.71*noise(65+i);
            Vec3 at=mudPoint(g,r,a,v).add(0,.05,0);
            double size=.12+.26*noise(i+17);
            for(int k=0;k<8;k++){
                double u=k*TAU/8,w=u+TAU/8;
                double rad=size*(.45+f),h=size*max(0,sin(f*PI*1.42));
                Vec3 s=at.add(pol(u,rad,0)),e=at.add(pol(w,rad,0));
                if(f<.7)solid(s,e,at.add(pol(w,rad*.53,h)),at.add(pol(u,rad*.53,h)),k<3?0x916c4a:0x50372b);
                else face(s,e,at.add(pol(w,rad*.86,.025)),at.add(pol(u,rad*.86,.025)),0xc29e63,(1-f)*2.6);
            }
            if(f<.7)chip(at.add(0,size*sin(f*PI*1.42),0),size*.38,.028,size*.38,a,0x906843);
            if(rank>=4&&i%2==0)chip(at,.51,.43,.47,a+t*.04,SLATE[i%4]);
        }
    }
    void corona(double radius,int col,double opacity){
        for(int j=0;j<10;j++)for(int i=0;i<24;i++){
            double a=TAU*i/24,b=a+TAU/24,l=PI*(j/10.-.5),h=l+PI/10;
            face(TempestMesh.sphere(radius,a,l),TempestMesh.sphere(radius,a,h),
                TempestMesh.sphere(radius,b,h),TempestMesh.sphere(radius,b,l),col,opacity);
        }
    }
    void entry(double r){
        for(int i=0;i<132;i++){
            double a=i*GOLD,f=(noise(i*19)+t*(.019+.012*noise(i)))%1;
            double h=f*(1.56+noise(i+55)),w=.12*(1-f);
            Vec3 prev=null,right=null;
            for(int j=0;j<=5;j++){
                double u=j*.2,y=h-.28+u*.87,angle=a+.16*sin(y*5+i+t*.09),d=r*(1.02+.18*sin(y*2)-.16*y);
                Vec3 v=pol(angle,d,y*r),side=pol(angle+PI/2,w*r*(1-u),0);
                Vec3 l=v.subtract(side),b=v.add(side);
                if(j>0)face(prev,right,b,l,mix(0xfff7aa,0xff3a07,sat(y+.2)),(.8-.55*u)*(1-f));
                prev=l;right=b;
            }
        }
        if(t<66)for(int i=0;i<74;i++){
            double a=i*TAU/74,b=a+TAU/74;
            Vec3 v=pol(a,r*1.14,r*.54),w=pol(b,r*1.14,r*.54);
            Vec3 split=pol(a,r*(1.3+noise(i)*.94),r*(.67+noise(i)*.34));
            face(v,w,split,split,0x470e12,1-ease((t-25)/41));
            face(v,v.lerp(w,.18),split,split,0xffba54,1-ease((t-25)/41));
        }
    }
    void meteor(double r){
        geode(LithicCells.FIRE,r,5);
        for(int k=0;k<4;k++)corona(r*(1.09+.092*k),k<2?0xffb21d:0xff6822,.19/(k+1));
        for(int i=0;i<97;i++){
            double a=i*GOLD,f=(noise(i)+t*(.017+.012*noise(i+41)))%1;
            double d=r*(.56+.49*noise(i+11));
            Vec3 start=pol(a,d*(1-.26*f),r*f*1.7),side=pol(a+PI/2,r*.104*(1-f),0);
            Vec3 end=start.add(pol(a+.43,-r*.15,r*(.23+noise(i+31)*.88)));
            face(start.subtract(side),start.add(side),end,end,i%3==0?0xfff8a4:0xff771b,.84*(1-f));
            if(i%4==0)chip(start,r*.026,r*.067,r*.035,a+t*.12,0xffad39);
        }
    }
    // The same block index follows a continuous lift, lock and ballistic trajectory.
    void satellite(double age,double burst,double lift,Ground ground){
        double f=ease((age-18)/92),r=2+12*f;
        if(burst<0){
            if(age<48){
                orb(r*1.01,16,10,63,0x351451,new int[]{0x06030d,0x0b0413,0x100820,0x140c20,0x100b1a,0x0a0615},0);
                for(int i=0;i<84;i++){
                    double a=i*TAU/84+t*.126,b=a+TAU/84,rr=r*(1.65+.25*sin(2*a+t*.09));
                    face(pol(a,r,0),pol(b,r,0),pol(b,rr,.2*r*sin(b)),pol(a,rr,.2*r*sin(a)),i%5==1?0xffce78:0xa171d0,.83*(1-ease((age-30)/18)));
                }
            }else orb(r,16,11,63,0xffb944,SLATE,.115);
            if(f<.85)corona(r*1.09,0xb285ff,.22*(1-f));
        }
        for(int i=0;i<384;i++){
            Vec3 normal=dir(i,384);
            double a=i*GOLD,d=9+24*noise(i*13+1),delay=noise(i+61)*60;
            double u=ease((age-delay)/(39+noise(i*91)*18));
            if(age<delay&&burst<0)continue;
            double h=1.12+.75*noise(i*89);
            Vec3 dest=normal.scale(r*(.96+.083*noise(i+22))),at;
            double spin=a+u*4.72;
            if(burst<0){
                double angle=a+u*1.83;
                Vec3 base=pol(angle,d,0);
                at=base.add(0,ground.y(d*cos(a),d*sin(a))-lift+sin(u*PI)*6,0).lerp(dest,u);
                h*=.44+.56*u;
            }else{
                double b=burst/42.;
                at=dest.add(normal.scale((15+noise(i*77)*37)*b)).add(0,14*b-38*b*b,0);
                spin+=b*6;h*=1-ease((b-.51)/.49);
            }
            if(h>.025)chip(at.add(0,-h,0),h,2*h,h,spin,(i%4==0?SHALE:SLATE)[1+i%4]);
        }
    }
    void blast(double age,double r,boolean fire){
        double f=sat(age/42),d=r*(1-pow(1-f,3));
        if(f<.52)corona(.1+d*.77,fire?0xffde6b:0xffdaa3,.84*(1-f/.52));
        if(fire){
            for(int i=0;i<148;i++){
                double a=i*GOLD,v=.35+noise(i)*.9,h=r*noise(i+93)*.93;
                Vec3 pos=pol(a,d*v,h*4*f*(1-f));
                Vec3 tail=pol(a,d*v*.83,h*4*f*(1-f)*.84);
                Vec3 side=pol(a+PI/2,.61,0);
                face(pos,pos.add(side),tail,tail,mix(0xfff4bd,0xff4612,f),1-f);
                chip(pos,.38,.74,.48,a+t*.14,mix(0xffb623,0x281923,ease(f*1.6)));
            }
            // A low white flash, followed by rising, cooling convection columns.
            for(int i=0;i<24;i++){
                double phase=sat((f-noise(3+i)*.21)*1.27);
                if(phase<=0||phase>=1)continue;
                double size=r*(.063+.13*noise(i+2))*pow(sin(PI*phase),.48);
                double h=r*(.45+.64*noise(i*16))*ease(phase*1.13);
                double a=i*GOLD+.21*phase;
                Vec3 cap=pol(a,r*(.12+.34*noise(i+8))*sqrt(phase),h);
                int c=mix(0xffef9a,0xff6914,sat(phase*2.9));
                c=mix(c,0x432d34,ease((phase-.21)/.57));
                for(int j=0;j<7;j++){
                    double s=j*TAU/7,k=s+TAU/7;
                    Vec3 p=cap.add(pol(s,size,0)),q=cap.add(pol(k,size,0));
                    Vec3 x=cap.add(pol(s,size*.55,size*.63)),z=cap.add(pol(k,size*.55,size*.63));
                    Vec3 bottom=cap.scale(.44);
                    face(p,q,bottom.add(pol(k,size*.37,0)),bottom.add(pol(s,size*.37,0)),c,.62*(1-phase));
                    face(p,x,z,q,mix(c,0x91462a,.21),.88*(1-phase));
                    face(x,z,cap.add(0,size*.89,0),cap.add(0,size*.89,0),mix(c,0xffd57c,.3),1-phase);
                }
            }
            for(int i=0;i<112;i++){
                double v=(noise(i)+f*1.47)%1;
                Vec3 at=pol(i*GOLD,d*noise(177+i)*.71,r*v*.91);
                Vec3 wing=pol(i*GOLD+PI/2,.24,0),tip=at.add(0,1.65*(1-v),0);
                face(at.subtract(wing),at.add(wing),tip,tip,0xffef94,1-f);
            }
        }
        for(int i=0;i<72;i++){
            double a=i*TAU/72,b=a+TAU/72,h=(.08+.17*noise(i))*r*sin(f*PI);
            Vec3 p=pol(a,d,.21),q=pol(b,d,.21);
            face(p,q,pol(b,d*.77,h),pol(a,d*.77,h),fire?0xff9d29:0xb28466,.8*(1-f));
            face(p,q,pol(b,d*.94,.45),pol(a,d*.94,.45),0xffefb3,1-f);
            double x=d*(.4+.65*noise(i+13));
            Vec3 foot=pol(a,x,r*(.38+.75*noise(i+4))*4*f*(1-f));
            double s=(.17+noise(i))*(1-f);
            chip(foot,s,2*s,s,a+f*6,i%4==0?0xffad37:SLATE[i%4]);
            Vec3 tail=foot.scale(.74),w=pol(a+1.57,s,0);
            face(foot.subtract(w),foot.add(w),tail,tail,fire?0xffca45:0xe2b991,.79*(1-f));
        }
    }

}
