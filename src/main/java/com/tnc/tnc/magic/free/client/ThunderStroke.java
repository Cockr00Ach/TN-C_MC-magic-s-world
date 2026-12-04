package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.client.lightning.LightningBoltGeometry;
import com.tnc.tnc.client.lightning.LightningRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The wind-up keeps its silhouette for several ticks; only its hot filament restrikes. */
final class ThunderStroke {
    private static final float[] INDIGO={.13f,.10f,.38f}, BLUE={.24f,.46f,.98f};
    private static final float[] ICE={.63f,.87f,1f}, WHITE={1f,.99f,.94f};

    static void bolt(PoseStack pose,MultiBufferSource buffers,Vec3 from,Vec3 to,
                     double width,double energy,long seed,double time){
        Vec3 span=to.subtract(from);
        double length=span.length();
        if(length<.025 || energy<.025 || width<=0)return;
        Vec3 axis=span.scale(1/length);
        Vec3 side=axis.cross(Math.abs(axis.y)>.85?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        Vec3 normal=axis.cross(side);
        int steps=Math.max(3,Math.min(17,(int)(length*1.1)+3));
        double[][] path=new double[steps+1][3];
        float[] taper=new float[steps+1];
        double amplitude=Math.min(length*.102,.96);
        long flash=(long)Math.floor(time/4);
        for(int j=0;j<=steps;j++){
            double t=(double)j/steps;
            long key=seed+971L*j;
            double env=Math.sin(Math.PI*t);
            Vec3 at=from.add(span.scale(t)).add(side.scale(env*amplitude*(noise(key)+.24*noise(key+flash*173))))
                    .add(normal.scale(env*amplitude*.72*noise(key+871)));
            path[j]=new double[]{at.x,at.y,at.z};
            taper[j]=(float)(.55+.45*env+.12*noise(key+130));
        }
        Matrix4f matrix=pose.last().pose();
        Vector3f eye=new Matrix4f(matrix).invertAffine().transformPosition(new Vector3f());
        float alpha=(float)Math.min(1,energy);
        draw(buffers,matrix,eye,path,taper,(float)width,alpha);
        if(length<2.0 || width<.075)return;
        int forks=length>7?3:1;
        for(int k=0;k<forks;k++){
            int j=Math.min(steps-1,Math.max(1,(k+1)*steps/(forks+1)));
            Vec3 root=new Vec3(path[j][0],path[j][1],path[j][2]);
            double reach=Math.min(2.3,length*.24);
            Vec3 edge=side.scale((k%2==0?1:-1)*reach).add(normal.scale(reach*.48*noise(seed+7*k)));
            Vec3 elbow=root.add(edge.scale(.62)).add(axis.scale(.20*reach));
            Vec3 tip=root.add(edge).add(axis.scale(.83*reach));
            double[][] branch={{root.x,root.y,root.z},{elbow.x,elbow.y,elbow.z},
                {elbow.x+.23*axis.x*reach,elbow.y+.23*axis.y*reach,elbow.z+.23*axis.z*reach},{tip.x,tip.y,tip.z}};
            draw(buffers,matrix,eye,branch,new float[]{.72f,.57f,.34f,.025f},(float)width*.65f,alpha*.91f);
        }
    }
    private static void draw(MultiBufferSource buffers,Matrix4f matrix,Vector3f eye,double[][] path,float[] taper,float w,float a){
        // The pigmented rim remains visible on clouds; the stone's emissive ribbon carries the white core.
        LightningBoltGeometry.polylineTapered(buffers.getBuffer(LightningRenderTypes.DARK),matrix,path,taper,w*1.75f,a,
                INDIGO,INDIGO,BLUE,eye.x,eye.y,eye.z);
        LightningBoltGeometry.polylineTapered(buffers.getBuffer(LightningRenderTypes.BOLT),matrix,path,taper,w,a,
                WHITE,ICE,BLUE,eye.x,eye.y,eye.z);
    }
    private static double noise(long x){
        x=(x^(x>>>30))*0xbf58476d1ce4e5b9L;
        x=(x^(x>>>27))*0x94d049bb133111ebL;
        return ((x^(x>>>31))>>>11)*0x1.0p-52-1;
    }
    private ThunderStroke(){}
}
