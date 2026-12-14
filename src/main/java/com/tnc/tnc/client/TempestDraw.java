package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.client.lightning.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

final class TempestDraw {
    static TempestMesh surface(PoseStack pose,MultiBufferSource b,int rank,double time,double alpha){
        var out=b.getBuffer(WaterRenderTypes.geometry());
        var m=pose.last().pose();
        return new TempestMesh((v,c,a)->out.vertex(m,(float)v.x,(float)v.y,(float)v.z)
            .color(c>>16,c>>8&255,c&255,(int)(255*max(0,min(1,a)))).endVertex(),rank,time,alpha);
    }
    static void cloud(PoseStack p,MultiBufferSource b,int tier,double t,double a){
        surface(p,b,tier,t,a).cloud();
        if(t%27>7)return;
        var out=b.getBuffer(LightningRenderTypes.BOLT);
        double h=tier==2?13:18.8,angle=floor(t/27)*2.4;
        Vec3 v=TempestMesh.polar(tier==2?11:19,angle,h);
        LightningBoltGeometry.bolt(out,p.last().pose(),0,h,0,v.x,h-1,v.z,31+(long)(t/3),.09f,(float)(a*(1-t%27/7)),LightningTheme.BLUE,3,0,-22,0);
    }
    static void mantle(PoseStack p,MultiBufferSource b,int tier,double t,double a,double run){
        surface(p,b,tier,t,a).mantle(run);
        arcs(b.getBuffer(LightningRenderTypes.BOLT),p.last().pose(),tier,t,a,run);
    }
    static void arcs(VertexConsumer out,org.joml.Matrix4f m,int tier,double t,double a,double run){
        // Follow the folded back rather than cutting a straight chord through the player.
        for(int i=-1;i<=1;i++){
            Vec3 from=null;
            for(int j=0;j<=5;j++){
                double v=j*.2,x=i*(.82-.26*sin(PI*v))+.13*sin(t*.21+j*3+i)+(i==0?.22*(j%2==0?1:-1):0);
                Vec3 to=TempestMesh.cloth(x,v,t,run).add(0,0,-.064);
                if(from!=null)LightningBoltGeometry.bolt(out,m,from.x,from.y,from.z,to.x,to.y,to.z,
                    123+i*77+j*19+(long)(t/4),i==0?.024f:.016f,(float)(a*(.69+.29*cos(t*.43-v*5))),
                    i==0&&tier>=4?LightningTheme.GOLD:LightningTheme.BLUE,j==3||j==2?2:0,0,1,-4);
                from=to;
            }
        }
    }
}
