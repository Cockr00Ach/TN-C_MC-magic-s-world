package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.tnc.tnc.client.StoneParts.*;

public final class StoneArt {
    static final int[] holy={0x92a5d5,0xfff7de,0xe4a439,0xffefac},voids={0x110d23,0x34204b,0x8f51d7,0xf1a7ff},
        deep={0x0b1321,0x1b3040,0xc5b49c,0xffc25e},tide={0x065578,0x52e6fa,0xeac074,0xe0ffff},
        fire={0x471229,0xaf2414,0xff8c26,0xfff6bf},storm={0x18173b,0x5038b4,0x7bafff,0xffffff},
        rock={0x493630,0x965335,0xd4a352,0x94ffba},air={0x113d50,0x16999d,0x7eefd0,0xf2ffff};
    static void mesh(PoseStack p,MultiBufferSource b,String model,int[] c,double scale,double age,double alpha){
        if(model.equals(avatar))model=c==fire?"fire2":c==rock?"earth2":c==air?"gale2":c==storm?"storm2":"evil2";
        StoneParts.draw(p,b,model,scale,age,alpha);
    }
    static Vec3 polar(double a,double r,double y){return new Vec3(cos(a)*r,y,sin(a)*r);}
    static void line(PoseStack p,MultiBufferSource b,Vec3 a,Vec3 z,double width,int c,double alpha){
        if(alpha<=0||width<=0)return;
        WaterGeometry.tube(b.getBuffer(WaterRenderTypes.geometry()),p.last().pose(),a,z,width,(c>>16)/255f,((c>>8)&255)/255f,(c&255)/255f,(float)alpha,4);
    }
    static void seal(PoseStack p,MultiBufferSource b,int[] c,double r,double age,double alpha){
        String key=c==rock?"earth":c==voids||c==deep?"dark":c==air?"wind":c==tide?"water":c==storm?"storm":c==holy?"light":"fire";
        AstralSeals.draw(b,p.last().pose(),new Vec3(0,.03,0),new Vec3(0,1,0),r,age,alpha,key);
    }
    static void rift(PoseStack p,MultiBufferSource b,double r,double open,double time){
        for(int i=0;i<44;i++){
            double x=i/22.-1,k=sqrt(max(0,1-x*x)),y=.055*sin(17*x+time*.16)+.02*sin(x*47),h=k*open;
            line(p,b,new Vec3(r*x,r*(y-h),0),new Vec3(r*x,r*(y+h),0),.038*r,0x05020d,.99);
            for(int s:new int[]{1,-1}){
                var a=new Vec3(r*x,r*(y+s*h),0);
                line(p,b,a,a.add(.06*r,.03*r*cos(x*34),0),.033*r,0x8027eb,.6);
                line(p,b,a,a.add(.06*r,.03*r*cos(x*34),0),.011*r,0xffd7ff,1);
            }
        }
    }
    public static void pinions(PoseStack p,MultiBufferSource b,double age,int tier,double opacity){
        String part=tier==1?"single":tier<4?"double":feathers;
        double scale=.042+.008*tier;
        p.pushPose();p.translate(0,-15*scale,0);
        mesh(p,b,part,holy,scale,age,opacity);
        p.popPose();
    }
    public static void wings(PoseStack p,MultiBufferSource b,double age){
        p.pushPose();p.translate(0,-1.5,0);mesh(p,b,feathers,holy,.10,age,1);p.popPose();
    }
    public static void summon(PoseStack p,MultiBufferSource b,boolean dark,int tier,double size,double age,float yaw){
        p.pushPose();p.mulPose(Axis.YP.rotationDegrees(-yaw));
        double s=size/23.;
        if(dark&&tier==5){
            if(age<54){p.pushPose();p.translate(0,size*.6,size*.4);rift(p,b,size*.95,.55*min(1,age/12)*min(1,(54-age)/12),age);p.popPose();}
            s*=min(1,age/30);
            mesh(p,b,horror,deep,s,age,1);p.translate(0,s*21,s*7);mesh(p,b,maw,deep,s,age,1);
        }else{
            if(dark&&tier==1){mesh(p,b,claw,voids,s*.94,age,1);}
            else mesh(p,b,dark?avatar:seraph,dark?voids:holy,s,age,1);
            if(dark&&tier>=3)for(int i=-1;i<=1;i+=2){
                p.pushPose();p.translate(i*s*10,7*s,-3*s);mesh(p,b,tier==4?maw:claw,deep,s*.5,age,.94);p.popPose();
            }
            p.translate(0,s*22,0);seal(p,b,dark?voids:holy,s*(tier+3),age,.8);
            if(tier>=4){p.mulPose(Axis.XP.rotationDegrees(90));seal(p,b,dark?voids:holy,s*10,age,.64);}
        }
        p.popPose();
    }

    public static void dusk(PoseStack p,MultiBufferSource b,int tier,double scale,double age,float yaw,double strike){
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(-yaw));
        if(tier==5){
            double arrive=LithicMesh.ease(age/66);
            if(age<104){
                p.pushPose();p.translate(0,49, -17);
                p.mulPose(Axis.ZP.rotationDegrees(76));
                rift(p,b,78,LithicMesh.ease(age/19)*(1-LithicMesh.ease((age-68)/36)),age);
                p.popPose();
            }
            // The previous 51.12-unit figure used 9/23 scale. Keep the hurtbox independent.
            p.translate(0,14*arrive,0);
            StoneParts.draw(p,b,"nightmare5",scale*3.04*arrive,age*.85,min(1,age/21),strike);
        }else{
            double s=scale*switch(tier){case 1->.122;case 2->.099;case 3->.09;default->.116;};
            StoneParts.draw(p,b,"nightmare"+tier,s,age,1,strike);
        }
        p.popPose();
    }
}
