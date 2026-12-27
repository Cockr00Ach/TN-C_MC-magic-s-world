package com.tnc.tnc.magic.thunderseal.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.client.lightning.*;
import com.tnc.tnc.magic.thunderseal.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Links are only energised once both crystal sockets have landed. */
final class SealLattice {
    private static final double[][] CIRCLE=new double[49][3];
    static void ring(VertexConsumer out,Matrix4f m,double r,double y,int theme,float width,float alpha,double x,double h,double z) {
        for(int i=0;i<CIRCLE.length;i++){
            double angle=i*Math.PI/24;
            CIRCLE[i][0]=r*Math.cos(angle);CIRCLE[i][1]=y;CIRCLE[i][2]=r*Math.sin(angle);
        }
        LightningBoltGeometry.polyline(out,m,CIRCLE,width,alpha,LightningTheme.WHITE,
            LightningTheme.mid(theme),LightningTheme.glow(theme),x,h,z);
    }
    static void draw(ThunderSealEntity seal,VertexConsumer out,Matrix4f m,double age,int theme,
                     float alpha,double x,double h,double z) {
        int t=seal.tier(),n=ThunderSealRules.count(t);
        double r=ThunderSealRules.radius(t),height=ThunderSealRules.height(t);
        double phase=(age-ThunderSealRules.charge(t))/12;
        double wave=phase-Math.floor(phase);
        boolean impact=age>=ThunderSealRules.finish(t);
        boolean close=x*x+h*h+z*z<56*56;
        long seed=seal.getId()*313L+(long)(age/3);
        ring(out,m,r+(impact?2:0),.10,theme,.055f,.86f*alpha,x,h,z);
        if(t>=3)ring(out,m,4,.14,LightningTheme.GOLD,.046f,.85f*alpha,x,h,z);
        if(phase>=0&&!impact&&close)
            ring(out,m,r*(1-wave),.17,theme,.08f,(float)(alpha*(1-wave)),x,h,z);
        Vec3[] sockets=new Vec3[n];
        Vec3 core=new Vec3(0,.24,0);
        for(int i=0;i<n;i++) {
            double since=age-ThunderSealRules.strikeTick(i);
            if(since<0)break;
            Vec3 node=seal.node(i,age);
            Vec3 head=node.add(0,height*.73,0);
            sockets[i]=head;
            LightningBoltGeometry.billboardFlash(out,m,head.x,head.y,head.z,(float)height*.18f,
                theme,.85f*alpha,x,h,z);
            if(t!=5||i>=6) {
                Vec3 start=node.add(0,.18,0);
                LightningBoltGeometry.arc(out,m,start.x,start.y,start.z,core.x,core.y,core.z,
                    seed+31*i,.054f,.77f*alpha,theme,x,h,z);
            }
            for(int j=0;j<i;j++) {
                if(!ThunderSealRules.link(t,i,j))continue;
                Vec3 other=sockets[j];
                boolean cross=t==4&&((i-j)%2==0);
                int color=cross||t==5&&i>=6&&j<6?LightningTheme.GOLD:theme;
                float strength=alpha*(float)Math.min(1,since/3);
                LightningBoltGeometry.arc(out,m,head.x,head.y,head.z,other.x,other.y,other.z,
                    seed+19*i+j,cross?.055f:.086f,strength,color,x,h,z);
                if(!close)continue;
                if(!cross) {
                    double low=height*.51;
                    LightningBoltGeometry.arc(out,m,head.x,head.y-low,head.z,other.x,other.y-low,other.z,
                        seed+113*i+j,.044f,strength*.67f,theme,x,h,z);
                }
                double u=(wave+i*.119+j*.37)%1;
                Vec3 spark=head.lerp(other,u);
                LightningBoltGeometry.billboardFlash(out,m,spark.x,spark.y,spark.z,.39f,color,strength,x,h,z);
            }
        }
    }
}
