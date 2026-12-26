package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.boss.fire.FlameTitanEntity;
import com.tnc.tnc.boss.fire.FlameTitanFireballEntity;
import com.tnc.tnc.boss.fire.FlameTitanRegistration;
import com.tnc.tnc.boss.fire.client.FireballCoreMesh;
import com.tnc.tnc.magic.fire.TitanTiming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import static com.tnc.tnc.boss.fire.FlameTitanMotion.*;
import static java.lang.Math.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class FlameTitanRenderer extends EntityRenderer<FlameTitanEntity> {
    private static final Vec3 UP=new Vec3(0,1,0);
    public FlameTitanRenderer(EntityRendererProvider.Context ctx){super(ctx);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(FlameTitanRegistration.TYPE,FlameTitanRenderer::new);
        e.registerEntityRenderer(FlameTitanRegistration.BALL,Sun::new);
    }
    @Override public ResourceLocation getTextureLocation(FlameTitanEntity e){return TextureAtlas.LOCATION_BLOCKS;}
    @Override public boolean shouldRender(FlameTitanEntity e,Frustum f,double x,double y,double z){
        double pad=e.action()==VENTS||e.action()==SLAM?75:22;
        return e.distanceToSqr(x,y,z)<192*192 && f.isVisible(e.getBoundingBox().inflate(pad,18,pad));
    }
    @Override public void render(FlameTitanEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buf,int light){
        double t=e.actionTick()+partial,clock=e.tickCount+partial;
        if(e.isDeadOrDying()){
            if(e.deathTime<14)CinderTitan.render(pose,buf,-e.facing(),TitanTiming.GIANT_END+e.deathTime+partial);
            return;
        }
        CinderTitan.render(pose,buf,-e.facing(),e.action(),t,clock);
        if(e.action()==THROW && t<RELEASE) {
            Vec3 at=world(Vec3.ZERO,e.facing(),orb(t));
            pose.pushPose();
            pose.translate(at.x,at.y,at.z);
            sun(pose,buf,clock,(float)smooth(t,1,24));
            pose.popPose();
        }
        if(e.action()==SLAM) {
            var out=buf.getBuffer(WaterRenderTypes.glow());
            var m=pose.last().pose();
            if(t<IMPACT) {
                ring(out,m,new Vec3(0,.1,0),16-11*smooth(t,0,IMPACT),.22,.62);
            } else {
                double r=radius(t);
                double strength=1-smooth(t,73,7);
                ring(out,m,new Vec3(0,.12,0),r,1.7,.73*strength);
                ring(out,m,new Vec3(0,.15,0),r+.84,.17,.98*strength);
                for(int i=0;i<80;i++){
                    double a=i*PI/40;
                    Vec3 p=new Vec3(cos(a)*r,.04,sin(a)*r);
                    Vec3 q=new Vec3(cos(a+PI/40)*r,.04,sin(a+PI/40)*r);
                    WaterGeometry.quad(out,m,p,q,q.add(0,.68+.3*sin(i*8+t),0),p.add(0,.66+.3*cos(i*4+t),0),
                            1,.21f,.015f,(float)(.67*strength));
                }
            }
        }
        if(e.action()==GRAB&&t<=CATCH) {
            Vec3 at=e.palmPoint(CATCH).subtract(e.position()).multiply(1,0,1).add(0,.1,0);
            ring(buf.getBuffer(WaterRenderTypes.glow()),pose.last().pose(),at,13,.28,.55);
        }
        if(e.action()==VENTS) {
            var out=buf.getBuffer(WaterRenderTypes.glow());
            for(int i=0;i<3;i++){
                if(e.vent(i).equals(BlockPos.ZERO))continue;
                Vec3 at=Vec3.atBottomCenterOf(e.vent(i)).subtract(e.position()).add(0,.09,0);
                fissure(out,pose.last().pose(),at,t-1-i*SPACING);
            }
        }
    }
    private static void ring(VertexConsumer out,Matrix4f m,Vec3 at,double r,double width,double opacity){
        WaterGeometry.ringColor(out,m,at,UP,r,width,1,.27f,.035f,(float)opacity,80);
    }
    private static void fissure(VertexConsumer out,Matrix4f m,Vec3 at,double t) {
        if(t<0 || t>=WARNING+16)return;
        double fade=1-smooth(t,WARNING+4,12);
        ring(out,m,at,VENT_RADIUS,.17,.92*fade);
        if(t<WARNING)ring(out,m,at,VENT_RADIUS*(1-t/WARNING),.12,.62);
        double height=13*smooth(t,WARNING-2,3)*fade;
        for(int j=0;j<9;j++){
            Vec3 p=at;
            double a=j*PI*2/9;
            for(int i=1;i<=4;i++){
                double bend=a+.17*sin(j*31+i*47),r=i*.8;
                Vec3 q=at.add(r*cos(bend),0,r*sin(bend));
                WaterGeometry.tube(out,m,p,q,.045+.075*i/4,1,.34f,.025f,(float)(.85*fade),3);
                p=q;
            }
            if(height>.01){
                Vec3 b=at.add(1.85*cos(a),0,1.85*sin(a));
                Vec3 tip=at.add(cos(a+t*.29),height*(.83+.15*sin(j*6+t)),sin(a+t*.29));
                WaterGeometry.tube(out,m,b,tip,.72,1,.19f,.02f,(float)(.37*fade),5);
            }
        }
        if(height>.01)WaterGeometry.tube(out,m,at,at.add(0,height,0),1.06,1,.68f,.22f,(float)(.82*fade),8);
    }
    private static void sun(PoseStack pose,MultiBufferSource buf,double t,float size) {
        if(size<=.01f)return;
        pose.pushPose();
        pose.scale(size,size,size);
        pose.mulPose(Axis.YP.rotation((float)t*.13f));
        FireballCoreMesh.render(pose,buf,3.4F);
        var out=buf.getBuffer(WaterRenderTypes.glow());
        var m=pose.last().pose();
        for(int i=0;i<3;i++){
            Vec3 axis=new Vec3(cos(i*2.1),.46,sin(i*2.1)).normalize();
            WaterGeometry.ringColor(out,m,Vec3.ZERO,axis,1.58+.11*sin(i+t*.4),.24,1,.33f,.045f,.84f,28);
        }
        pose.popPose();
    }
    private static final class Sun extends EntityRenderer<FlameTitanFireballEntity> {
        Sun(EntityRendererProvider.Context ctx){super(ctx);}
        @Override public ResourceLocation getTextureLocation(FlameTitanFireballEntity e){return TextureAtlas.LOCATION_BLOCKS;}
        @Override public void render(FlameTitanFireballEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource buf,int light) {
            sun(pose,buf,e.tickCount+partial,1);
            Vec3 v=e.getDeltaMovement();
            if(v.lengthSqr()<.001)return;
            var out=buf.getBuffer(WaterRenderTypes.glow());
            WaterGeometry.tube(out,pose.last().pose(),Vec3.ZERO,v.scale(-3),.64,1,.21f,.015f,.44f,7);
            WaterGeometry.tube(out,pose.last().pose(),Vec3.ZERO,v.scale(-5),.22,1,.53f,.04f,.73f,5);
        }
    }
    @Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
    public static final class Impact {
        private static final java.util.Set<FlameTitanEntity> tracked=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        @SubscribeEvent public static void join(net.minecraftforge.event.entity.EntityJoinLevelEvent e){
            if(e.getLevel().isClientSide() && e.getEntity() instanceof FlameTitanEntity boss)tracked.add(boss);
        }
        @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles e){
            var mc=Minecraft.getInstance();
            if(mc.level==null||mc.isPaused()||tracked.isEmpty())return;
            tracked.removeIf(b->b.level()!=mc.level||b.isRemoved());
            for(var boss:tracked) {
                double t=boss.actionTick()+e.getPartialTick(),d=boss.position().distanceTo(e.getCamera().getPosition());
                double a=boss.action()==RISE?TitanTiming.shake(t,d):
                        boss.action()==SLAM&&t>=IMPACT?1.4*(1-smooth(t,IMPACT,9))*max(0,1-d/65):0;
                if(a<=0)continue;
                e.setPitch(e.getPitch()+(float)(a*sin(1.67*t)));
                e.setRoll(e.getRoll()+(float)(a*.45*cos(1.34*t)));
            }
        }
    }
}
