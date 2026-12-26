package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.magic.fire.TNFlameHandEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Five-digit articulated plasma hand, on ordinary entity targets in vanilla and Oculus. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="tnc",value=net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class FireHandRenderer extends EntityRenderer<TNFlameHandEntity> {
    private static final java.util.Set<TNFlameHandEntity> hands=
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void joined(net.minecraftforge.event.entity.EntityJoinLevelEvent event){
        if(event.getLevel().isClientSide()&&event.getEntity() instanceof TNFlameHandEntity hand)hands.add(hand);
    }
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void camera(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles event){
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.level==null||mc.isPaused()||hands.isEmpty())return;
        double peak=0,time=0;
        var it=hands.iterator();
        while(it.hasNext()){
            var hand=it.next();
            if(hand.isRemoved()||hand.level()!=mc.level){it.remove();continue;}
            if(hand.tier()!=5)continue;
            double t=hand.phase()*(com.tnc.tnc.magic.fire.TitanTiming.GIANT_END+14)+event.getPartialTick();
            double strength=com.tnc.tnc.magic.fire.TitanTiming.shake(t,hand.position().distanceTo(event.getCamera().getPosition()));
            if(strength>peak){peak=strength;time=t;}
        }
        if(peak<=0)return;
        event.setPitch(event.getPitch()+(float)(peak*Math.cos(time*1.91)));
        event.setYaw(event.getYaw()+(float)(.51*peak*Math.sin(time*1.57)));
        event.setRoll(event.getRoll()+(float)(.39*peak*Math.cos(time*1.34)));
    }
    private static final ResourceLocation WHITE=ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/ink_crane_primitive.png");
    public FireHandRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;}
    @Override public ResourceLocation getTextureLocation(TNFlameHandEntity entity){return WHITE;}
    @Override public boolean shouldRender(TNFlameHandEntity hand,net.minecraft.client.renderer.culling.Frustum frustum,double x,double y,double z){
        if(hand.tier()<5)return super.shouldRender(hand,frustum,x,y,z);
        return hand.distanceToSqr(x,y,z)<256*256 && frustum.isVisible(hand.getBoundingBox().inflate(125,200,125));
    }
    @Override public void render(TNFlameHandEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        if(entity.tier()==5){
            CinderTitan.render(pose,buffers,entity.getYRot(),entity.phase()*(com.tnc.tnc.magic.fire.TitanTiming.GIANT_END+14)+partial);
            return;
        }
        double age=Mth.clamp(entity.phase()*TNFlameHandEntity.LIFE+partial*(entity.tier()==5&&entity.phase()>=62F/76F?(entity.tickCount<135?.07:.32):1),0,TNFlameHandEntity.LIFE);
        double scale=FireHandPose.scale(entity.tier()),grip=entity.gripHeight(),rise=FireHandPose.emergence(age);
        boolean solid=entity.tier()==5 && age<=68;
        float viewOpacity=entity.tier()==5?1F:FirstPersonSpellView.opacity(entity.visualCaster(),
            entity.getPosition(partial).add(0,grip+rise*scale,0),Math.min(2,scale));
        if(viewOpacity<=.002F)return;
        var quads=FireHandMesh.build(age,entity.heat(),entity.aerial(),entity.tier());
        pose.pushPose();
        try{
            pose.translate(0,grip+rise*scale,0);
            pose.scale((float)scale,(float)scale,(float)scale);
            for(var layer:FireHandMesh.Layer.values()){
                boolean opaque=solid && layer==FireHandMesh.Layer.STRUCTURE;
                VertexConsumer out=buffers.getBuffer(layer==FireHandMesh.Layer.STRUCTURE?
                    (opaque?RenderType.entityCutoutNoCull(WHITE):RenderType.entityTranslucent(WHITE)):RenderType.entityTranslucentEmissive(WHITE));
                for(var quad:quads)if(quad.layer()==layer)draw(out,pose.last(),quad,scale,grip+rise*scale,viewOpacity,opaque);
            }
        }finally{pose.popPose();}
    }
    private static void draw(VertexConsumer out,PoseStack.Pose pose,FireHandMesh.Quad q,double scale,double offset,float viewOpacity,boolean opaque){
        if(opaque && Math.max(Math.max(q.a().y(),q.b().y()),Math.max(q.c().y(),q.d().y()))*scale+offset<=0)return;
        var normal=q.b().sub(q.a()).cross(q.c().sub(q.a())).unit();
        // The non-culling material already draws both sides. Do not double-submit every surface.
        vert(out,pose,q.a(),q.color(),normal,scale,offset,viewOpacity,opaque,.25F,.25F);
        vert(out,pose,q.b(),q.color(),normal,scale,offset,viewOpacity,opaque,.75F,.25F);
        vert(out,pose,q.c(),q.color(),normal,scale,offset,viewOpacity,opaque,.75F,.75F);
        vert(out,pose,q.d(),q.color(),normal,scale,offset,viewOpacity,opaque,.25F,.75F);
    }
    private static void vert(VertexConsumer out,PoseStack.Pose pose,FireHandPose.V p,FireHandMesh.Color color,FireHandPose.V normal,double scale,double offset,float viewOpacity,boolean opaque,float u,float v){
        float ground=(float)FireHandPose.smooth((p.y()*scale+offset+.16)/.65);
        out.vertex(pose.pose(),(float)p.x(),(float)(opaque?Math.max(p.y(),-offset/scale):p.y()),(float)p.z()).color(color.r(),color.g(),color.b(),opaque?1f:color.a()*ground*viewOpacity)
            .uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
            .normal(pose.normal(),(float)normal.x(),(float)normal.y(),(float)normal.z()).endVertex();
    }
}
