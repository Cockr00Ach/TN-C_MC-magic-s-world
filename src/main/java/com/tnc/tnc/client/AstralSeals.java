package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tnc.tnc.magic.water.WaterPrisonShape;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class AstralSeals extends RenderType {
    private static final java.util.Map<String,RenderType[]> TYPES=new java.util.HashMap<>();
    private static final double[] RATE={.0045,-.011,.018};
    static RenderType[] layers(String key){
        return TYPES.computeIfAbsent(key,k->new RenderType[]{material(k+0,4096),material(k+1,4096),material(k+2,4096)});
    }
    private AstralSeals(){super("tnc_astral",DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,256,false,true,()->{},()->{});}
    private static RenderType material(String name,int size){
        return create("tnc_astral_"+name,DefaultVertexFormat.POSITION_COLOR_TEX,VertexFormat.Mode.QUADS,size,false,true,
                CompositeState.builder().setShaderState(POSITION_COLOR_TEX_SHADER)
                        .setTextureState(new TextureStateShard(ResourceLocation.fromNamespaceAndPath("tnc","textures/astral/"+name+".png"),true,false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE).setOutputState(MAIN_TARGET).createCompositeState(false));
    }


    static void water(MultiBufferSource b,Matrix4f m,Vec3 at,Vec3 dir,double radius,double t,double alpha,int rank,boolean... detail){
        draw(b,m,at,dir,radius,t,alpha,"water");
    }
    static void draw(MultiBufferSource b,Matrix4f m,Vec3 at,Vec3 dir,double radius,double t,double alpha,String key){
        if(alpha<=.005||radius<.02)return;
        Vec3 n=dir.normalize(),x=com.tnc.tnc.magic.water.WaterSpellRules.right(n),z=x.cross(n).normalize();
        var textures=layers(key);
        for(int i=0;i<3;i++){
            double angle=RATE[i]*t, r=radius*1.077*(i==2?1+.022*Math.sin(t*.09):1);
            Vec3 u=x.scale(Math.cos(angle)*r).add(z.scale(Math.sin(angle)*r));
            Vec3 v=n.cross(u);
            Vec3 p=at.add(n.scale(.012+i*.002));
            int a=(int)(255*Math.min(1,alpha*(i==2?.91+.09*Math.cos(t*.17):1)));
            VertexConsumer out=b.getBuffer(textures[i]);
            corner(out,m,p.subtract(u).subtract(v),0,0,a);
            corner(out,m,p.add(u).subtract(v),1,0,a);
            corner(out,m,p.add(u).add(v),1,1,a);
            corner(out,m,p.subtract(u).add(v),0,1,a);
        }
    }
    static void terrain(MultiBufferSource b,Matrix4f m,double radius,double time,double opacity,WindEarthGeometry.Ground floor){
        var textures=layers("fire");
        int n=24;
        for(int layer=0;layer<3;layer++){
            double k=RATE[layer]*time,scale=radius*1.077,cs=Math.cos(k)*scale,sn=Math.sin(k)*scale;
            var out=b.getBuffer(textures[layer]);
            int alpha=(int)(255*Math.min(1,opacity));
            for(int j=0;j<n;j++)for(int i=0;i<n;i++){
                for(int corner=0;corner<4;corner++){
                    float u=(i+(corner==1||corner==2?1:0))/(float)n,v=(j+(corner>1?1:0))/(float)n;
                    double x=cs*(2*u-1)-sn*(2*v-1),z=-sn*(2*u-1)-cs*(2*v-1);
                    double y=floor.y(x,z)+.16+.016*layer;
                    out.vertex(m,(float)x,(float)y,(float)z).color(255,255,255,alpha).uv(u,v).endVertex();
                }
            }
        }
    }
    private static void corner(VertexConsumer o,Matrix4f m,Vec3 p,float u,float v,int a){
        o.vertex(m,(float)p.x,(float)p.y,(float)p.z).color(255,255,255,a).uv(u,v).endVertex();
    }
}
