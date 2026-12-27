package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static com.tnc.tnc.client.StoneArt.polar;
import static com.tnc.tnc.client.WaterGeometry.*;

final class GaleArcade {
    private static final double TURN=2*PI;
    private static final Vec3 UP=new Vec3(0,1,0);
    private static final Vec3 FLOOR=new Vec3(0,.08,0);

    static void draw(PoseStack stack,MultiBufferSource buffers,String key,double age,double fade){
        var pose=stack.last().pose();
        var out=buffers.getBuffer(WaterRenderTypes.geometry());
        float alpha=(float)fade;
        if(key.equals("wind_exposed")){
            for(int i=0;i<2;i++)stream(out,pose,age,i*PI,.58,1,alpha,10);
            return;
        }
        boolean bloom=key.equals("wind_bloom");
        double open=bloom?1-pow(1-min(1,age/12),3):0;
        double y=1.25+.1*sin(age*.13);
        if(open<1){
            float strength=(float)((bloom?1:fade)*(1-open));
            double r=(.63+.03*sin(age*.22))*(1+open*1.8);
            for(int i=0;i<4;i++){
                double phase=i*TURN/4-age*.12;
                Vec3 prev=null,edge=null;
                for(int j=0;j<=24;j++){
                    double u=j/24.,lat=(u-.5)*2.8,a=phase+4*u;
                    Vec3 tip=polar(a,r*.72*cos(lat),y+r*.72*sin(lat));
                    Vec3 back=polar(a-.68*sin(PI*u),r*.64*cos(lat),y+r*.67*sin(lat));
                    if(j>0)feather(out,pose,prev,edge,tip,back,strength*.64f,.09);
                    prev=tip;edge=back;
                }
            }
            for(int i=0;i<3;i++)wing(out,pose,i*TURN/3+age*.083,r,y,strength,true);
            for(int i=0;i<2;i++){
                Vec3 last=null,inner=null;
                for(int j=0;j<=44;j++){
                    double a=TURN*j/44+age*.085+i*PI;
                    double h=.43*sin(a+age*.036);
                    double rr=r*(1.25-.17*h*h);
                    Vec3 next=polar(a,rr,y+h*r),rim=polar(a,rr-.018,y+h*r+.008);
                    if(j>0)quad(out,pose,last,next,rim,inner,1,.84f,.45f,strength*.8f);
                    if(j==0)spark(out,pose,next,.13,strength);
                    last=next;inner=rim;
                }
            }
            // Faceted eye inside the open shell.
            Vec3 top=new Vec3(0,y+.31,0),bottom=new Vec3(0,y-.31,0);
            for(int i=0;i<6;i++){
                double a=i*TURN/6-age*.13;
                quad(out,pose,top,polar(a,.14,y),bottom,polar(a+TURN/6,.14,y),
                    i%2==0?.92f:.22f,1,.79f,strength*.86f);
            }
        }
        if(!bloom)return;
        double radius=.65+7.35*open;
        ringColor(out,pose,FLOOR,UP,radius,.095,.32f,.94f,.74f,alpha*.62f,72);
        ringColor(out,pose,FLOOR,UP,radius*.5,.045,.78f,1,.8f,alpha*.42f,48);
        for(int i=0;i<6;i++){
            double phase=i*TURN/6+age*.027;
            wing(out,pose,phase,radius,0,alpha,false);
            if(i%2==0)wing(out,pose,phase-age*.09,radius*.43,0,alpha*.64f,false);
            for(int j=0;j<4;j++){
                double u=(age*.016+j*.25+i*.17)%1;
                spark(out,pose,polar(phase+u*1.5,radius*(1-.37*u),.17+3.7*u*open),
                    .09+.13*u,alpha*(float)sin(PI*u));
            }
            stream(out,pose,age,phase,radius,.65*open,alpha*.75f,24);
        }
        if(age<14)ringColor(buffers.getBuffer(WaterRenderTypes.glow()),pose,FLOOR,UP,
            radius,.36,.61f,1,.84f,(float)(alpha*(1-age/14)),72);
    }

    private static void spark(VertexConsumer out,Matrix4f pose,Vec3 p,double size,float alpha){
        Vec3 top=new Vec3(p.x,p.y+size,p.z),bottom=new Vec3(p.x,p.y-size,p.z);
        for(int i=0;i<2;i++){
            double x=i==0?size*.28:0,z=i==1?size*.28:0;
            quad(out,pose,top,new Vec3(p.x+x,p.y,p.z+z),bottom,new Vec3(p.x-x,p.y,p.z-z),
                1,.91f,.56f,alpha);
        }
    }

    // A swept primary and progressively shorter, overlapping flight feathers.
    private static void wing(VertexConsumer out,Matrix4f pose,double phase,double r,double y,float alpha,boolean orb){
        int count=orb?5:7;
        for(int i=count-1;i>=0;i--){
            double f=i/(double)count;
            Vec3 last=null,edge=null;
            int steps=i==0?26:14;
            for(int j=0;j<=steps;j++){
                double u=j/(double)steps,s=sin(PI*u),v=u*(1-.46*f);
                double a=phase+(orb?3.6:1.32)*v+f*.31;
                double lat=-1.32+v*2.76-.38*f*u;
                double h=orb?y+r*sin(lat):.13+r*(.52*v*v+.10*sin(PI*v)-.18*f*u);
                double d=orb?r*cos(lat)*(1+.09*s):r*(.77+.21*sin(PI*v*.68)+.05*f*u);
                double w=r*s*(orb?.26:.058)*(1-.35*f);
                Vec3 tip=polar(a,d,h);
                Vec3 back=polar(a+(orb?.32:.064)*s,d-w*(orb?.27:.33),h-w);
                if(j>0){
                    float opacity=alpha*(float)(.98-.34*f);
                    feather(out,pose,last,edge,tip,back,opacity,i==0?.17:.085);
                    if(i==0 || i==3){
                        quad(out,pose,last.lerp(edge,.26),tip.lerp(back,.26),
                            tip.lerp(back,.34),last.lerp(edge,.34),1,.79f,.32f,opacity);
                    }
                }
                last=tip;edge=back;
            }
            if(i==0)spark(out,pose,last,r*.043,alpha);
        }
    }

    private static void stream(VertexConsumer out,Matrix4f pose,double age,double phase,
                               double radius,double height,float alpha,int steps){
        Vec3 prev=null,edge=null;
        for(int j=0;j<=steps;j++){
            double u=j/(double)steps,s=sin(PI*u),a=phase+age*.06+u*2.45;
            double r=radius*(steps==10?1:.97-.85*u);
            double y=.14+height*(steps==10?u:.23*s+.48*u*u);
            Vec3 tip=polar(a,r,y);
            Vec3 back=polar(a,r-min(.47,r*.14)*s,y+.16*s);
            if(j>0)feather(out,pose,prev,edge,tip,back,alpha,.16);
            prev=tip;edge=back;
        }
    }

    private static void feather(VertexConsumer out,Matrix4f pose,Vec3 a,Vec3 b,Vec3 c,Vec3 d,
                                float opacity,double lip){
        Vec3 lo=a.lerp(b,lip),hi=c.lerp(d,lip);
        vertex(out,pose,lo,.04f,.56f,.48f,opacity*.84f);
        vertex(out,pose,hi,.15f,.86f,.64f,opacity*.76f);
        vertex(out,pose,d,.36f,1,.79f,opacity*.02f);
        vertex(out,pose,b,.36f,1,.79f,opacity*.02f);
        quad(out,pose,a,c,hi,lo,.86f,1,.85f,opacity*.93f);
    }
}
