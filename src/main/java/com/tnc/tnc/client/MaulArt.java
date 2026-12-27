package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.magic.StoneScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import static java.lang.Math.*;
import static com.tnc.tnc.client.StoneArt.polar;
import static com.tnc.tnc.client.WaterGeometry.*;

final class MaulArt {
    private static final Vec3 UP=new Vec3(0,1,0);
    static void draw(PoseStack stack,MultiBufferSource buffers,StoneScene scene,double t){
        var m=stack.last().pose();
        var out=buffers.getBuffer(WaterRenderTypes.geometry());
        float alpha=(float)min(1,max(0,(scene.duration()-t)/4));
        double yaw=toRadians(scene.tier());
        if(scene.key().equals("maul_spire") || scene.key().equals("maul_reverse") || scene.key().equals("maul_ridge")){
            eruption(buffers,out,m,scene,t,alpha);
            return;
        }
        if(scene.key().equals("maul_hit")){
            double u=t/7;
            for(int i=0;i<14;i++){
                double a=i*2.4,r=(.2+u)*(1+.12*(i%4));
                var tip=polar(a,r,(i%5-2)*r*.52-.38*u*u);
                Vec3 side=polar(a+PI/2,.045*(1-u),0);
                quad(out,m,tip,tip.scale(.68).add(side),tip.scale(.26),tip.scale(.68).subtract(side),
                    1,.84f,.37f,alpha);
            }
            return;
        }
        if(!scene.key().equals("maul_slam")){
            int sign=scene.key().equals("maul_cut")?1:-1;
            double head=min(1,t/5),tail=max(0,(t-3)/6);
            for(int layer=0;layer<6;layer++){
                Vec3 last=null,inner=null;
                for(int j=0;j<=32;j++){
                    double f=j/32.,u=tail+(head-tail)*f;
                    double a=yaw+sign*(1.18-2.36*u);
                    double r=2.94+.42*sin(PI*u)+layer*.135;
                    double y=.93+sign*(.52-u)*.84+layer*.052;
                    double width=(layer==0?.65:layer==1?.086:.032)*sin(PI*f)*1.15;
                    Vec3 tip=polar(a,r,y),base=polar(a,r-width,y+width*.34);
                    if(j>0){
                        if(layer==0){
                            vertex(out,m,last,.94f,.43f,.055f,alpha*.85f);
                            vertex(out,m,tip,1,.61f,.09f,alpha*.85f);
                            vertex(out,m,base,.25f,.09f,.04f,0);
                            vertex(out,m,inner,.25f,.09f,.04f,0);
                        }else if(layer<3)quad(out,m,last,tip,base,inner,1,layer==1?.91f:.65f,.38f,alpha);
                        else quad(out,m,last,tip,base,inner,.95f,.96f,1,alpha*(float)(.88*sin(PI*f)));
                    }
                    last=tip;inner=base;
                }
            }
            for(int i=0;i<10;i++){
                double f=(i+.5)/10;
                if(f>head||f<tail)continue;
                double a=yaw+sign*(1.18-2.36*f);
                shard(out,m,polar(a,2.78+.16*sin(17*i),.9+sign*(.52-f)+.17*sin(i*3.8+t)),
                    .065+.025*(i%3),a+t*.38,alpha);
            }
            return;
        }
        for(int i=0;i<3;i++){
            double u=min(1,t/5),a=yaw+i*.38;
            ringColor(out,m,polar(a,.28,2.7*(1-u)+.16+i*.32),UP,.15+u*(1.35+i*.3),.068*(1-u),1,.94f,.78f,alpha*.78f,28);
        }
        double wave=1-pow(1-min(1,t/8),3);
        for(int i=0;i<11;i++){
            double a=i*2.4+yaw,r=wave*(2.4+.65*sin(41*i+.23));
            Vec3 prev=new Vec3(0,.055,0);
            for(int j=1;j<=6;j++){
                Vec3 end=polar(a+.13*sin(i*27+j*4),r*j/6,.055);
                Vec3 side=polar(a+PI/2,.019*(7-j),0);
                quad(out,m,prev.add(side),end.add(side),end.subtract(side),prev.subtract(side),
                    .19f,.095f,.055f,alpha);
                if(j==2||j==4){
                    Vec3 fork=end;
                    for(int k=0;k<3;k++){
                        Vec3 tip=fork.add(polar(a+(i%2==0?1:-1)*(.56+.26*cos(i+j+k*4)),r*(.12-.023*k),0));
                        Vec3 lip=side.scale(.43-.13*k);
                        quad(out,m,fork.add(lip),tip.add(lip.scale(.42)),tip.subtract(lip.scale(.42)),fork.subtract(lip),.095f,.067f,.052f,alpha);
                        fork=tip;
                    }
                }
                side=side.scale(.19);
                prev=prev.add(0,.003,0);end=end.add(0,.003,0);
                quad(out,m,prev.add(side),end.add(side),end.subtract(side),prev.subtract(side),
                    1,.69f,.13f,alpha);
                prev=end;
            }
            double flight=min(1,t/(12+i%6));
            shard(out,m,polar(a,r*.88,(.68+.39*(i%3))*4*flight*(1-flight)),
                (.14+.06*(i%3))*(1-flight*flight),a+t*.27,alpha);
        }
        var glow=buffers.getBuffer(WaterRenderTypes.glow());
        var at=new Vec3(0,.09,0);
        ringColor(glow,m,at,UP,2.9*wave,.16,.99f,.62f,.15f,alpha*.73f,56);
        ringColor(glow,m,at,UP,2.62*wave,.038,1,.89f,.5f,alpha*.8f,56);
    }

    private static void eruption(MultiBufferSource buffers,VertexConsumer out,Matrix4f m,StoneScene fx,double t,float alpha){
        boolean slam=fx.key().equals("maul_ridge");
        int sign=fx.key().equals("maul_reverse")?-1:1;
        boolean column=slam&&fx.tier()>=3;
        int count=column?1+(fx.tier()-3)*3:slam?4:2;
        double phase=fx.start()*.73;
        for(int i=0;i<count;i++){
            double age=t-i*.55;
            if(age<0)break;
            double rise=1-pow(1-min(1,age/3.4),3);
            double sink=min(1,max(0,(t-fx.duration()+7)/7));
            double a=phase+sign*i*2.4;
            double h=(.94+.14*fx.tier())*(slam?1.72:1)*(i==0?1:.48+.10*(i%3))*rise*(1-sink*sink);
            double r=(i==0?.34:.18)*(slam?1.32:1);
            if(column&&i==0){h=(3.9+.8*(fx.tier()-3))*rise*(1-sink*sink);r=.82+.08*(fx.tier()-3);}
            Vec3 base=polar(a,i==0?0:.48+.13*i,-.08);
            Vec3 top=base.add(polar(a,h*(i==0?.035:.36),h));
            for(int j=0;j<6;j++){
                double b=a+j*PI/3;
                Vec3 l=polar(b,r,0),q=polar(b+PI/3,r,0);
                Vec3 x=base.add(l),y=base.add(q);
                Vec3 u=top.add(l.scale(.71)).add(0,h*.13*sin(b),0);
                Vec3 v=top.add(q.scale(.71)).add(0,h*.13*sin(b+PI/3),0);
                float stone=.24f+.055f*((i+j)%4);
                quad(out,m,x,y,v,u,stone,stone*.78f,stone*.63f,alpha);
                quad(out,m,u,v,top.add(0,h*.12,0),top.add(0,h*.12,0),.65f,.48f,.29f,alpha);
                Vec3 seam=x.lerp(u,.55+.11*sin(b*3.0+.5*j));
                Vec3 end=y.lerp(v,.55+.11*sin((b+PI/3)*3+.5*((j+1)%6)));
                Vec3 offset=l.add(q).scale(.016);
                quad(out,m,seam.add(offset),end.add(offset),end.add(offset).add(0,.038,0),
                        seam.add(offset).add(0,.038,0),1,.65f,.13f,alpha);
            }
            double f=min(1,age/12);
            if(f<1)shard(out,m,base.add(polar(a,.24+f,.1+4*f*(1-f)*(slam?1.7:.92))),
                    .13*(1-f*f),a+age*.31,alpha);
        }
        double u=min(1,t/9);
        if(u<1)ringColor(buffers.getBuffer(WaterRenderTypes.glow()),m,new Vec3(0,.07,0),UP,
                .18+(slam?2.8:1.55)*sqrt(u),.11*(1-u),1,.68f,.22f,(float)(1-u),36);
    }

    private static void shard(VertexConsumer out,Matrix4f m,Vec3 p,double r,double a,float opacity){
        var top=p.add(r*.4,r*1.52,0);
        var bottom=p.add(0,-r,0);
        for(int j=0;j<5;j++){
            Vec3 l=p.add(polar(a+j*PI*.4,r,0)),h=p.add(polar(a+(j+1)*PI*.4,r,0));
            Vec3 lo=l.lerp(top,.19),hi=h.lerp(top,.19);
            quad(out,m,bottom,l,h,bottom,.21f,.12f,.09f,opacity);
            quad(out,m,l,lo,hi,h,1,.63f,.12f,opacity);
            float v=.28f+.12f*(j%3);
            quad(out,m,lo,top,top,hi,v,v*.69f,v*.47f,opacity);
        }
    }
}
