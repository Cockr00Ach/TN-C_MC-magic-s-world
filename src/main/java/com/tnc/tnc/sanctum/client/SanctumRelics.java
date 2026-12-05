package com.tnc.tnc.sanctum.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Low-poly chipped blades, broken shell plates and a widening black seam use the regular entity material. */
final class SanctumRelics {
    private static final RenderType STONE=RenderType.entityCutoutNoCull(
            ResourceLocation.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png"));
    private static final int LIGHT=LightTexture.pack(15,7);
    private SanctumRelics(){}
    private record Point(float x,float y,float z){}
    private static void triangle(VertexConsumer out,Matrix4f m,Point a,Point b,Point c,int color){
        var ab=new Vector3f(b.x-a.x,b.y-a.y,b.z-a.z);
        var ac=new Vector3f(c.x-a.x,c.y-a.y,c.z-a.z);
        var normal=ab.cross(ac);
        if(normal.lengthSquared()<1e-8)return;
        m.transformDirection(normal).normalize();
        vertex(out,m,a,.16F,.16F,color,normal);vertex(out,m,b,.82F,.22F,color,normal);
        vertex(out,m,c,.61F,.86F,color,normal);vertex(out,m,c,.61F,.86F,color,normal);
    }
    private static void vertex(VertexConsumer out,Matrix4f m,Point p,float u,float v,int c,Vector3f normal){
        out.vertex(m,p.x,p.y,p.z).color(c>>16&255,c>>8&255,c&255,255).uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LIGHT).normal(normal.x,normal.y,normal.z).endVertex();
    }
    private static final float[][] LEFT_FINGERS={{1.1f,-.1f,4.1f, 2.8f,-5.1f,8.65f,1.4f,-4.4f,10.0f},{1.8f,-.1f,4.1f,4.3f,-6.65f,8.75f,3.7f,-6.1f,9.9f},{2.7f,-.1f,4.1f,5.8f,-6.85f,8.9f,5.8f,-6.4f,9.85f}};
    private static final float[][] RIGHT_FINGERS={{-2.2f,-2.3f,.7f,-4.3f,-7.1f,3.0f,-5,-7.3f,5.5f},{-1.3f,-2.1f,.5f,-3,-9.5f,3.9f,-3.6f,-9.1f,5.5f},{-.4f,-2.5f,.9f,-1.2f,-9.7f,3.9f,-2.2f,-9.6f,5.5f}};
    static void embers(MultiBufferSource buffers,Matrix4f m,String bone){
        if(bone.equals("demon_orbits")){
            var out=buffers.getBuffer(SanctumProjectedBlade.EDGE);
            for(int side=-1;side<=1;side+=2){
                var a=new Point(side*1.58F,-.08F,1.54F);var b=new Point(side*3.53F,.45F,1.38F);
                var c=new Point(side*2.5F,.47F,1.65F);var d=new Point(side*2.48F,-.47F,1.7F);
                triangle(out,m,a,b,c,0xf19c43);triangle(out,m,a,d,b,0xc94430);
            }
        }
        boolean left=bone.equals("hand_-1");
        if(!left&&!bone.equals("hand_1"))return;
        var out=buffers.getBuffer(SanctumProjectedBlade.EDGE);
        for(var finger:left?LEFT_FINGERS:RIGHT_FINGERS){
            var a=new Point(finger[0],finger[1],finger[2]);
            var b=new Point(finger[3]-.18F,finger[4],finger[5]);
            var c=new Point(finger[3]+.19F,finger[4]+.05F,finger[5]+.1F);
            var d=new Point(finger[6],finger[7],finger[8]);
            triangle(out,m,a,b,c,0xb56c58);triangle(out,m,b,d,c,0xde9a78);
        }
    }
    static void rupture(MultiBufferSource buffers,Matrix4f base,float split,float gap,SanctumRupture.Lip[] lips){
        var out=buffers.getBuffer(STONE);
        for(int i=0;i<lips.length-1;i++){
            var a=lips[i];
            var b=lips[i+1];
            var backL=lining(a,-1,1,i,gap);
            var backR=lining(a,1,1,i,gap);
            var nextL=lining(b,-1,1,i+1,gap);
            var nextR=lining(b,1,1,i+1,gap);
            quad(out,base,backL,backR,nextR,nextL,i%3==0?0x210910:0x13070C,0x16080F);
            for(int side=-1;side<=1;side+=2){
                var outerA=lining(a,side,0,i,gap);
                var outerB=lining(b,side,0,i+1,gap);
                var foldA=lining(a,side,.31F,i,gap);
                var foldB=lining(b,side,.31F,i+1,gap);
                quad(out,base,outerA,foldA,foldB,outerB,i%3==0?0x992832:0x63202B,
                        i%4==1?0xB04A4B:0x771C2B);
                quad(out,base,foldA,side<0?backL:backR,side<0?nextL:nextR,foldB,0x3B111D,0x571625);
                if(gap>1.1F&&i%3==(side<0?1:2)){
                    float width=.09F+.034F*(i%4);
                    var start=new Point(outerA.x,outerA.y,outerA.z+.03F);
                    var crease=new Point(foldA.x+side*.14F,foldA.y-.50F,foldA.z+.25F);
                    var end=new Point(foldA.x-side*.42F,foldA.y-1.25F-(i%3)*.26F,foldA.z+.36F);
                    triangle(out,base,start,crease,new Point(crease.x+side*width,crease.y,crease.z),0x9E343C);
                    triangle(out,base,crease,end,new Point(crease.x+side*width,crease.y,crease.z),0x5F1321);
                }
            }
        }
        if(split<=0)return;
        for(int i=0;i<14;i++){
            int side=i%2==0?-1:1;float r=.52F+(i%4)*.28F;
            float dx=side*(.75F+(5+i%5)*split);
            float dy=25.1F+(i%7)*1.55F+(2+i%4)*split-7*split*split;
            var piece=new Matrix4f(base).translate(dx,dy,5+(4+i%6)*split)
                    .rotateZ(side*split*(.9F+i*.19F)).rotateY(split*(1+i%4));
            var a=new Point(-r,-r*.65F,0);var b=new Point(r,-r*.3F,0);
            var c=new Point(r*.24F,r*1.5F,0);var d=new Point(r*.08F,0,r*.64F);
            triangle(out,piece,a,b,d,0x4A3132);triangle(out,piece,b,c,d,0xD4C4A9);triangle(out,piece,c,a,d,0xA38B78);
        }
    }

    private static Point lining(SanctumRupture.Lip lip,int side,float depth,int row,float gap){
        float x=side<0?lip.left():lip.right();
        float center=(lip.left()+lip.right())*.5F;
        float face=3.64F-.041F*x*x+.13F*(float)Math.sin(row*1.8F);
        float ripple=(float)Math.sin(row*2.14F)*Math.min(.42F,gap*.21F);
        return new Point(x+(center-x)*depth*(.32F+ripple*.35F),
                lip.y()+ripple*depth*.92F,face+(1.69F-face)*depth);
    }

    private static void quad(VertexConsumer out,Matrix4f base,Point a,Point b,Point c,Point d,int first,int second){
        triangle(out,base,a,b,c,first);
        triangle(out,base,a,c,d,second);
    }

}
