package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.magic.StoneScene;
import com.tnc.tnc.magic.fire.FireGround;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.WeakHashMap;
import static java.lang.Math.*;

final class CinderField {
    private static final WeakHashMap<StoneScene,Vec3[]> FLOORS=new WeakHashMap<>();
    private static Vec3[] sample(StoneScene fx){
        var mc=Minecraft.getInstance();
        int radius=FireGround.radius(fx.tier());
        Vec3[] points=new Vec3[fx.tier()==4?158:100];
        for(int i=0;i<points.length;i++){
            double a=i*2.399963, r=radius*sqrt((double)i/(points.length-1));
            var at=fx.point().add(cos(a)*r,0,sin(a)*r);
            var hit=mc.level.clip(new ClipContext(at.add(0,1.6,0),at.add(0,-1.7,0),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
            if(hit.getType()==HitResult.Type.BLOCK)points[i]=hit.getLocation().subtract(fx.point()).add(0,.024,0);
        }
        return points;
    }
    static void render(PoseStack p,MultiBufferSource b,StoneScene fx,double t,double fade){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        var points=FLOORS.computeIfAbsent(fx,CinderField::sample);
        boolean blue=fx.tier()==4;
        var atlas=mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        var flame=atlas.apply(ResourceLocation.fromNamespaceAndPath("minecraft",blue?"block/soul_fire_0":"block/fire_0"));
        var out=b.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
        double dist=mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(fx.point());
        for(int i=0;i<points.length;i+=dist>3600?3:1){
            Vec3 at=points[i];if(at==null)continue;
            double phase=i*5.12+t*.23, h=(blue?1.25:1)*(.89+.23*sin(phase)+.19*cos(phase*1.8));
            int opacity=(int)(225*fade*max(0,min(1,(t-at.horizontalDistance()*.48)/3)));
            if(opacity==0)continue;
            for(int k=0;k<2;k++){
                double a=i*1.73+k*PI/2;
                Vec3 side=new Vec3(cos(a)*.76,0,sin(a)*.76),top=at.add(.23*sin(phase),h,.13*cos(phase));
                vert(p,out,at.subtract(side),flame.getU0(),flame.getV1(),opacity);
                vert(p,out,at.add(side),flame.getU1(),flame.getV1(),opacity);
                vert(p,out,top.add(side),flame.getU1(),flame.getV0(),opacity);
                vert(p,out,top.subtract(side),flame.getU0(),flame.getV0(),opacity);
            }
        }
    }
    private static void vert(PoseStack p,VertexConsumer o,Vec3 v,float u,float w,int a){
        o.vertex(p.last().pose(),(float)v.x,(float)v.y,(float)v.z).color(255,255,255,a)
            .uv(u,w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
            .normal(p.last().normal(),0,1,0).endVertex();
    }
}
