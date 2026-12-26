package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import static com.tnc.tnc.magic.fire.TitanTiming.*;
import static java.lang.Math.*;
import com.tnc.tnc.boss.fire.FlameTitanMotion;
import com.tnc.tnc.magic.fire.TitanTiming;
import static com.tnc.tnc.boss.fire.FlameTitanMotion.*;

/** One skeletal pose for basalt plates, incandescent fissures and fire jets. */
final class CinderTitan {
    interface Sink {void face(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color,float opacity);}
    private static final int COAL=0x32141a, RUST=0x74211b, HOT=0xff480a, GOLD=0xffac22, WHITE=0xffed95;
    private static final Vec3 UP=new Vec3(0,1,0);
    private final double t,clock,age;
    private final int move;
    private final Sink sink;
    CinderTitan(double t,Sink sink){this(-1,t,t,sink);}
    CinderTitan(int move,double age,double clock,Sink sink){
        this.t=move<0?age:FlameTitanMotion.pose(move,age);
        this.move=move;
        this.age=age;
        this.clock=clock;
        this.sink=sink;
    }
    static void render(PoseStack pose,MultiBufferSource buffers,float yaw,double age){
        render(pose,buffers,yaw,-1,age,age);
    }
    static void render(PoseStack pose,MultiBufferSource buffers,float yaw,int move,double age,double clock){
        pose.pushPose();
        try{
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.scale(SCALE,SCALE,SCALE);
            if(move>=0)pose.translate(0,0,OFFSET);
            Matrix4f m=pose.last().pose();
            var rock=buffers.getBuffer(StoneParts.SCORIA);
            CinderTitan titan=new CinderTitan(move,age,clock,skin(rock,m,pose.last().normal()));
            titan.body();
            var glow=buffers.getBuffer(WaterRenderTypes.glow());
            new CinderTitan(move,age,clock,output(glow,m)).fire();
            titan.radiance((p,w,h,c,a)->{
                var pos=m.transformPosition((float)p.x,(float)p.y,(float)p.z,new org.joml.Vector3f());
                if(pos.z>-.55)return;
                for(int j=0;j<16;j++){
                    double f=j*PI/8;
                    for(int k=0;k<4;k++){
                        double r=k==1||k==2?1:0,angle=f+(k==2?PI/8:0);
                        glow.vertex(pos.x+r*w*SCALE*cos(angle),pos.y+r*h*SCALE*sin(angle),pos.z)
                            .color(c>>16,(c>>8)&255,c&255,r==0?(int)(a*255):0).endVertex();
                    }
                }
            });
        }finally{pose.popPose();}
    }
    private static Sink output(VertexConsumer out,Matrix4f m){
        return (a,b,c,d,color,alpha)->WaterGeometry.quad(out,m,a,b,c,d,
                (color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha);
    }
    private double ease(double start,double length){
        double f=min(1,max(0,(t-start)/length));return f*f*(3-2*f);
    }
    private static Vec3 v(double x,double y,double z){return new Vec3(x,y,z);}
    private void tube(Vec3 a,Vec3 b,double w,double r,int color,double opacity,int n){
        if(opacity<.005||a.distanceToSqr(b)<1.e-6)return;
        Vec3 axis=b.subtract(a).normalize(),u=axis.cross(abs(axis.y)>.92?v(1,0,0):UP).normalize(),side=u.cross(axis);
        Vec3 left=a.add(u.scale(w)),right=b.add(u.scale(r));
        for(int j=1;j<=n;j++){
            double angle=j*2*PI/n;
            Vec3 d=u.scale(cos(angle)).add(side.scale(sin(angle)));
            Vec3 p=a.add(d.scale(w)),q=b.add(d.scale(r));
            int tint=color==COAL?(j%4==0?0x551e1a:j%3==0?0x20121a:COAL):color;
            sink.face(left,p,q,right,tint,(float)opacity);
            if((color==COAL||color==RUST)&&r>.26)sink.face(b,right,q,b,tint,(float)opacity);
            left=p;right=q;
        }
    }
    private static Sink skin(VertexConsumer out,Matrix4f m,org.joml.Matrix3f normal){
        var n=new org.joml.Vector3f();
        return (a,b,c,d,color,alpha)->{
            StoneParts.normal(n,normal,(float)(b.x-a.x),(float)(b.y-a.y),(float)(b.z-a.z),
                (float)(c.x-a.x),(float)(c.y-a.y),(float)(c.z-a.z));
            vertex(out,m,a,color,n);vertex(out,m,b,color,n);vertex(out,m,c,color,n);vertex(out,m,d,color,n);
        };
    }
    private static void vertex(VertexConsumer out,Matrix4f m,Vec3 p,int rgb,org.joml.Vector3f n){
        float x=(float)p.x,y=(float)p.y,z=(float)p.z;
        boolean lit=(rgb>>16)==255;
        out.vertex(m,x,y,z).color(rgb>>16,(rgb>>8)&255,rgb&255,255)
            .uv((x+.48f*z)*.52f,(y-.37f*z)*.52f)
            .overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
            .uv2(lit?15728880:net.minecraft.client.renderer.LightTexture.pack(12,12)).normal(n.x,n.y,n.z).endVertex();
    }
    private record Part(int[] colors,Vec3[] points){}
    private static Part[] load(){
        Part[] parts=new Part[14];
        try(var in=new java.io.DataInputStream(java.util.Objects.requireNonNull(
                CinderTitan.class.getResourceAsStream("/assets/tnc/models/cinder_regent.bin")))){
            for(int i=0;i<parts.length;i++){
                int count=in.readInt();
                if(count<1||count>4096)throw new java.io.IOException("Invalid sculpt");
                var part=parts[i]=new Part(new int[count],new Vec3[count*4]);
                for(int k=0;k<count;k++){
                    part.colors[k]=in.readInt();
                    for(int j=0;j<4;j++)part.points[4*k+j]=v(in.readFloat(),in.readFloat(),in.readFloat());
                }
            }
            if(in.read()!=-1)throw new java.io.IOException("Unexpected sculpt data");
        }catch(java.io.IOException e){throw new java.io.UncheckedIOException(e);}
        return parts;
    }
    private static final Part[] PARTS=load();
    private void draw(int id,Vec3 origin,Vec3 x,Vec3 y,Vec3 z){
        Part part=PARTS[id];
        Vec3[] q=new Vec3[4];
        for(int k=0;k<part.colors.length;k++){
            for(int j=0;j<4;j++){
                Vec3 a=part.points[k*4+j];
                q[j]=v(origin.x+x.x*a.x+y.x*a.y+z.x*a.z,origin.y+x.y*a.x+y.y*a.y+z.y*a.z,origin.z+x.z*a.x+y.z*a.y+z.z*a.z);
            }
            sink.face(q[0],q[1],q[2],q[3],part.colors[k],1);
        }
    }
    private void limb(int id,int s,Vec3 a,Vec3 b){
        Vec3 axis=b.subtract(a),side=axis.cross(v(0,0,1)).normalize();
        if(side.lengthSqr()<.01)side=v(1,0,0);
        draw(id,a,side.scale(s),axis,side.cross(axis).normalize());
    }
    private double rise(){return ease(39,30);}
    private double jaw(){return ease(92,11)*(move==GRAB?1-smooth(age,90,13):1);}
    private Vec3 head(){
        double reach=move==GRAB?1-smooth(age,90,16):1;
        return v(0,8.4-11.8*(1-rise())+.12*sin(clock*.14)+.32*FlameTitanMotion.lift(move,age),-3.52+ease(70,22)*.47*reach);
    }
    private Vec3 face(double x,double y,double z){
        float pitch=(float)(.54*ease(60,13)-.23*TitanTiming.lift(t)+.08*jaw());
        if(move>=0 && move!=GRAB)pitch=(float)(.48*rise()-.42*FlameTitanMotion.lift(move,age)+.03*sin(clock*.1));
        return head().add(v(x,y,z).xRot(-pitch));
    }
    private Vec3 mouth(){return face(0,-.47,.99);}
    private Vec3 palm(int sign){
        double start=sign<0?8:26,up=ease(start,9),plant=ease(start+9,9);
        Vec3 p=v(sign*(2.2+2.2*plant),-1.3+4.6*up-2.64*plant,-3+4*plant);
        if(move>=0)return move==RISE?p:hand(move,age,sign);
        if(sign>0)return p;
        return p.lerp(v(0,grip(t)/SCALE-.43,-.51),ease(53,9));
    }
    void body(){
        if(t>=GIANT_END)return;
        double g=rise(),jaw=jaw();
        Vec3 x=v(1,0,0),z=v(0,0,1);
        for(int s=-1;s<=1;s+=2){
            if(t<(s<0?8:26))continue;
            Vec3 hand=palm(s),shoulder=v(s*3.32,6.12-10*(1-g),-4);
            Vec3 elbow=v(s*(4.1+1.06*g),-.74+4.06*g+max(0,hand.y-1)*.34,-2.74);
            if(g>.18)limb(10,s,shoulder,elbow);
            limb(11,s,elbow,hand);
            double close=s<0?ease(66,8):0;
            if(move>=0)close=s<0&&move==GRAB?close*(1-smooth(age,90,10)):
                    move==SLAM?.86*smooth(age,0,18)*(1-smooth(age,IMPACT,11)):0;
            Vec3 end=z.xRot((float)(.43*close));
            draw(12,hand,x.scale(s),UP.xRot((float)(.43*close)),end);
            float curl=(float)(1.48*close);
            draw(13,hand.add(end.scale(.57)),x.scale(s),UP.xRot(curl),z.xRot(curl));
        }
        if(g<=0)return;
        Vec3 base=v(0,-11.8*(1-g),-4);
        draw(0,base,x,UP,z);
        for(int i=3;i<10;i++){
            double f=i==3?0:.075*sin(clock*.21+i)+.26*jaw;
            draw(i,base.add(0,-4.55*f,.1*jaw),x.scale(1+f),UP.scale(1+f),z);
        }
        Vec3 up=face(0,1,0).subtract(head()),front=face(0,0,1).subtract(head());
        draw(1,head(),x,up,front);
        draw(2,face(0,-jaw*.68,-jaw*.17),x,up,front);
    }
    interface Bloom {void dab(Vec3 p,double w,double h,int color,double opacity);}
    void radiance(Bloom glow){
        if(t>=GIANT_END){
            double f=ease(GIANT_END,14);
            glow.dab(v(0,3,0),3+6*f,3+5*f,HOT,.85*(1-f));return;
        }
        for(int s:new int[]{-1,1}){
            if(t>(s<0?10:28))glow.dab(palm(s).add(0,.5,.72),1.55,1.12,HOT,.47);
            if(rise()<.5)continue;
            Vec3 eye=face(.46*s,.11,1.37);
            glow.dab(eye,.75,.085,WHITE,.79);
            glow.dab(eye,.8,.64,HOT,.69);
            for(int j=0;j<4;j++){
                double f=sin(clock*.26+j*4+s);
                glow.dab(face(s*(1.14+.28*j),.41+.59*j+.16*f,.11),.9,1.4+.26*f,HOT,.33);
            }
        }
        if(rise()>.5){
            glow.dab(v(0,4.55-11.8*(1-rise()),-.94),1.8,1.75,HOT,.51+.21*sin(clock*.28));
            if(t>=92)glow.dab(mouth().add(0,-.21,.48),1.92,1.6,GOLD,.82*jaw());
        }
    }
    private void flame(Vec3 base,double h,double seed){
        Vec3 prev=base;
        int segments=h>1.8?8:3;
        for(int j=1;j<=segments;j++){
            double f=(double)j/segments,a=seed-clock*.24+f*5;
            Vec3 p=base.add(h*f*(.18*sin(a)+.19*sin(seed)+.08*sin(clock*.2)),h*f,h*.085*f*cos(a));
            double w=h*(1+1./segments-f);
            tube(prev,p,w*.19,(1-f)*h*.19,HOT,.24,3);
            tube(prev,p,w*.068,(1-f)*h*.068,f<.55?WHITE:GOLD,.73,3);
            prev=p;
        }
    }
    void fire(){
        if(t>=GIANT_END){
            double f=ease(GIANT_END,14);
            for(int j=0;j<32;j++){
                double a=j*PI/16,r=(.6+8.4*sqrt(f))*(1+.085*sin(7*j));
                Vec3 base=v(r*cos(a),.16,r*sin(a));
                flame(base,(.6+2.7*(1-f))*(1+.39*cos(j*3.6))*(1-f),j);
                tube(base,base.add(-sin(a)*r*.21,.07,cos(a)*r*.21),.25*(1-f),.08,HOT,.77*(1-f),3);
            }
            Vec3 center=v(0,3.24,0);
            for(int i=0;i<46;i++){
                double a=i*2.4,y=1-2*(i+.5)/46,r=sqrt(1-y*y);
                Vec3 dir=v(r*cos(a),y,r*sin(a));
                tube(center.add(dir.scale(f*6)),center.add(dir.scale(1+f*(8+i%5))),.43*(1-f),0,i%3==0?WHITE:HOT,1-f,4);
            }
            return;
        }
        double split=ease(0,14);
        Vec3 prev=v(-7*split,.056,-3.4);
        for(int i=1;i<=28;i++){
            double w=sin(i*PI/28)*split;
            Vec3 p=v((i*.5-7)*split,.056,-3.4+sin(i*42)*.45);
            for(int s=-1;s<=1;s+=2){
                Vec3 edge=v(0,0,s*(.14+w*1.4));
                sink.face(prev,p,p.add(edge),prev.add(edge),0xf51b02,.68f);
            }
            tube(prev,p,.088,.089,GOLD,.98,4);
            if(i%3==0)flame(p,w*(1.2+.53*sin(i+clock*.27)),i);
            prev=p;
        }
        if(rise()>.1){
            for(int i=-7;i<=7;i++){
                double h=1.54+.76*sin(clock*.23+i*8)+.59*cos(i*1.86)+.42*ease(90,13);
                if(abs(i)<4)h+=1.74-.27*abs(i);
                if(abs(i)>=2&&abs(i)<=4)flame(face(i*.55,.08,.55),h*.87,i+3);
                flame(head().add(i*.53,.43-abs(i)*.31,-.97+.32*cos(i*4)),h,i);
                
            }
            flame(v(0,4.31-11.8*(1-rise()),-1.22),2.55+.3*sin(clock*.26),4);
        }
        for(int s=-1;s<=1;s+=2)if(t>(s<0?10:28))
            for(int i=-2;i<=2;i++)flame(palm(s).add(i*.32,.38,.35),.89+.29*sin(clock*.3+i),i+3*s);
        if((move<0||move==GRAB)&&t>=GIANT_PULL-2&&t<GIANT_GRAB+7){
            Vec3 core=v(0,grip(t)/SCALE,0);
            double pull=ease(GIANT_PULL-2,4)*(1-ease(GIANT_GRAB,7));
            for(int i=0;i<7;i++){
                Vec3 last=core;
                for(int j=1;j<=12;j++){
                    double u=j/12.,angle=i*2*PI/7+u*2.7+clock*.31;
                    double r=u*(2.3+.77*cos(i*1.3))*pull;
                    Vec3 next=core.add(r*cos(angle),-u*(.68+.51*cos(i)),r*sin(angle));
                    tube(last,next,.04*(1-u),.026*(1-u),i%2==0?GOLD:HOT,pull*(1-u),3);
                    last=next;
                }
            }
        }
        if(t>=92 && (move<0||age<=90)){
            double f=jaw();
            Vec3 a=mouth().add(0,-.27,0),b=v(0,HEIGHT/SCALE,0);
            tube(a,a.add(0,.21,0),.57*f,.39*f,WHITE,.89,9);
            if(t<GIANT_BREATH)return;
            tube(a,b,.36,1.12,HOT,.53,10);
            tube(a,b,.19,.54,WHITE,.88,9);
            for(int i=0;i<6;i++){
                Vec3 start=a;
                for(int j=1;j<=7;j++){
                    double u=j/7.,angle=i*PI/3+u*5-clock*.38,r=.28+.67*u;
                    Vec3 next=a.lerp(b,u).add(r*cos(angle),r*sin(angle)*.61,r*sin(angle)*.68);
                    tube(start,next,.084,.115,i%2==0?GOLD:HOT,.64,3);
                    start=next;
                }
            }
            for(int i=0;i<6;i++)flame(b.add(cos(i*2.4),-.36,sin(i*2.4)),1.35,i);
        }
    }
}
