package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** A shaded spine and a narrow lit edge keep dark strokes visible on both snow and deepslate. */
final class DarkInk {
    static final int IRON=0x30283c, AMETHYST=0x7e558c, SILVER=0xbab1c9, BLOOD=0xa8394d, EMBER=0xf39283;
    private static final RenderType INK=RenderType.entityTranslucent(
        ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/eclipse/white.png"));
    private final PoseStack pose;
    private final MultiBufferSource buffers;

    DarkInk(PoseStack pose, MultiBufferSource buffers){this.pose=pose;this.buffers=buffers;}

    void stroke(Vec3 start, Vec3 end, double width, double tip, int edge, double opacity){
        Vec3 axis=end.subtract(start);
        if(axis.lengthSqr()<1e-7 || width<.001 || opacity<=.01)return;
        axis=axis.normalize();
        Vec3 side=axis.cross(Math.abs(axis.y)<.88?new Vec3(0,1,0):new Vec3(1,0,0)).normalize();
        Vec3 face=axis.cross(side);
        Vec3 a=start.subtract(side.scale(width)),b=end.subtract(side.scale(tip));
        Vec3 c=start.add(side.scale(width)),d=end.add(side.scale(tip));
        Vec3 e=start.add(face.scale(width*.68)),f=end.add(face.scale(tip*.68));
        quad(a,b,f,e,IRON,opacity);
        quad(e,f,d,c,edge,opacity);
        quad(c,d,b,a,AMETHYST,opacity*.85);
    }

    void bow(Vec3 a,Vec3 control,Vec3 b,double width,int edge,double opacity){
        Vec3 prev=a;
        for(int i=1;i<=9;i++){
            double t=i/9.;
            Vec3 next=a.lerp(control,t).lerp(control.lerp(b,t),t);
            stroke(prev,next,width*(1-(i-1)/13.),width*(1-i/13.),edge,opacity);
            prev=next;
        }
    }

    void rim(double radius,double y,double angle,double arc,int segments,double width,int tint,double opacity){
        Vec3 prev=polar(angle,radius,y);
        for(int i=1;i<=segments;i++){
            Vec3 next=polar(angle+arc*i/segments,radius,y);
            stroke(prev,next,width,width,tint,opacity);
            prev=next;
        }
    }

    void shard(Vec3 at,double width,double height,int edge,double opacity){
        Vec3 up=at.add(0,height,0),low=at.add(0,-height*.68,0);
        for(int i=0;i<4;i++){
            Vec3 a=at.add(polar(i*Math.PI/2,width,0)),b=at.add(polar((i+1)*Math.PI/2,width,0));
            quad(up,a,low,b,i%2==0?IRON:edge,opacity);
        }
    }

    void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int tint,double opacity){
        var out=buffers.getBuffer(INK);
        vertex(out,a,tint,opacity);vertex(out,b,tint,opacity);vertex(out,c,tint,opacity);vertex(out,d,tint,opacity);
    }

    private void vertex(VertexConsumer out,Vec3 p,int color,double opacity){
        out.vertex(pose.last().pose(),(float)p.x,(float)p.y,(float)p.z)
            .color(color>>16&255,color>>8&255,color&255,(int)(255*Math.max(0,Math.min(1,opacity))))
            .uv(.5f,.5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
            .normal(pose.last().normal(),0,1,0).endVertex();
    }

    static Vec3 polar(double a,double radius,double y){
        return new Vec3(radius*Math.cos(a),y,radius*Math.sin(a));
    }
}
