package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;

/** Local joint pivots and authored key poses from the three lightning assemblies. */
final class ThunderAssembly {
    private static final float[] LANCE_T={0f,5f,11f,15f,18f,20f,23f,28f};
    private static final float[][] LANCE_A={{0f,0f,0f,0f,0f,0f,0f,0f},{0f,-3f,-11f,-12f,-1f,0f,-3f,0f},{0f,2f,8f,11f,1f,0f,2f,0f}};
    static void lance(PoseStack pose,MultiBufferSource buffers,double tick,double now){
        pose.pushPose();
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_lance_spine",1,now);
        pose.popPose();
        pose.pushPose();
        pose.translate(-0.125,0,-0.62);
        pose.mulPose(Axis.YP.rotationDegrees(sample(LANCE_T,LANCE_A[1],tick)));
        pose.translate(0.125,0,0.62);
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_lance_left",1,now);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.125,0,-0.62);
        pose.mulPose(Axis.YP.rotationDegrees(sample(LANCE_T,LANCE_A[2],tick)));
        pose.translate(-0.125,0,0.62);
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_lance_right",1,now);
        pose.popPose();
    }
    private static final float[] ARMOR_T={0f,6f,11f,15f,18f,23f,29f,32f};
    private static final float[][] ARMOR_A={{0f,0f,0f,0f,0f,0f,0f,0f},{0f,7f,15f,18f,15f,6f,0f,0f},{0f,2f,8f,24f,29f,18f,2f,0f}};
    static void armor(PoseStack pose,MultiBufferSource buffers,double tick,double now){
        pose.pushPose();
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_armor_crown",1,now);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.037,0.005,0);
        pose.mulPose(Axis.ZP.rotationDegrees(sample(ARMOR_T,ARMOR_A[1],tick)));
        pose.translate(-0.037,-0.005,0);
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_armor_lamella",1,now);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.061,-0.089,0);
        pose.mulPose(Axis.ZP.rotationDegrees(sample(ARMOR_T,ARMOR_A[2],tick)));
        pose.translate(-0.061,0.089,0);
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_armor_vane",1,now);
        pose.popPose();
    }
    private static final float[] NET_T={0f,5f,10f,13f,16f,19f,21f,24f,32f};
    private static final float[][] NET_A={{0f,0f,0f,0f,0f,0f,0f,0f,0f},{12f,-9f,-33f,-39f,-39f,2f,9f,13f,12f},{12f,-3f,-29f,-39f,-39f,-14f,4f,12f,12f},{12f,5f,-16f,-33f,-39f,-30f,-8f,11f,12f},{12f,11f,-5f,-25f,-39f,-38f,-21f,8f,12f}};
    static void net(PoseStack pose,MultiBufferSource buffers,double tick,double now){
        pose.pushPose();
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_net_foot",1,now);
        pose.popPose();
        pose.pushPose();
        pose.translate(0,0.145,0.205);
        pose.mulPose(Axis.XP.rotationDegrees(sample(NET_T,NET_A[1],tick)));
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_net_contact",1,now);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(90f));
        pose.translate(0,0.145,0.205);
        pose.mulPose(Axis.XP.rotationDegrees(sample(NET_T,NET_A[2],tick)));
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_net_contact",1,now);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180f));
        pose.translate(0,0.145,0.205);
        pose.mulPose(Axis.XP.rotationDegrees(sample(NET_T,NET_A[3],tick)));
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_net_contact",1,now);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(270f));
        pose.translate(0,0.145,0.205);
        pose.mulPose(Axis.XP.rotationDegrees(sample(NET_T,NET_A[4],tick)));
        ElementalMeshes.draw(pose,buffers,"lightning/reforge_net_contact",1,now);
        pose.popPose();
    }

    private static float sample(float[] ticks,float[] degrees,double tick){
        for(int i=1;i<ticks.length;i++)if(tick<=ticks[i]){
            double t=Math.max(0,(tick-ticks[i-1])/(ticks[i]-ticks[i-1]));
            return (float)(degrees[i-1]+t*(degrees[i]-degrees[i-1]));
        }
        return degrees[degrees.length-1];
    }
    private ThunderAssembly(){}
}
