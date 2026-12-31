package com.tnc.tnc.arcana.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.tnc.tnc.arcana.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import java.io.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class BloomRootView {
    private static final Map<Integer,View> views=new HashMap<>();
    private record View(BloomMortar.Frame state,BloomArc arc,long time,double oldYaw,double oldPitch){
        double yaw(float dt){
            double d=arc.yaw()-oldYaw;
            return oldYaw+Math.atan2(Math.sin(d),Math.cos(d))*Math.min(1,dt/5);
        }
        double pitch(float dt){return oldPitch+(arc.pitch()-oldPitch)*Math.min(1,dt/5);}
    }
    private static final RenderType SKIN=RenderType.entityCutoutNoCull(ResourceLocation.parse("tnc:textures/item/bloom_mortar.png"));
    private static float[][] model;
    private static Object world;
    public static void receive(BloomMortar.Frame s){
        var l=Minecraft.getInstance().level;
        if(l!=world){views.clear();world=l;}
        if(l==null||s.remaining()<=0){views.remove(s.id());return;}
        var a=new BloomArc(s.base(),s.goal(),s.high());View prior=views.get(s.id());
        boolean aim=prior!=null&&s.flight()<0&&!s.goal().equals(prior.arc.target());
        views.put(s.id(),new View(s,a,l.getGameTime(),aim?prior.arc.yaw():a.yaw(),aim?prior.arc.pitch():a.pitch()));
    }
    private static float[][] load(){
        var data=new float[9][];
        try(var in=new DataInputStream(new BufferedInputStream(Minecraft.getInstance().getResourceManager().open(ResourceLocation.parse("tnc:garden/mortar.bin"))))){
            for(int i=0;i<9;i++){
                int n=in.readInt();if(n<32||n>128000||n%32!=0)throw new IOException("Invalid mesh size");
                data[i]=new float[n];
                for(int k=0;k<n;k++)data[i][k]=in.readFloat();
            }
            return data;
        }catch(IOException ex){
            com.mojang.logging.LogUtils.getLogger().error("Garden mortar mesh",ex);return new float[0][];
        }
    }
    private static void part(PoseStack ps,VertexConsumer b,int index){
        float[] f=model[index];var mat=ps.last();
        for(int i=0;i<f.length;i+=8)b.vertex(mat.pose(),f[i],f[i+1],f[i+2]).color(255,255,255,255)
            .uv(f[i+3],f[i+4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(15728880)
            .normal(mat.normal(),f[i+5],f[i+6],f[i+7]).endVertex();
    }
    static void cleanup(){
        var l=Minecraft.getInstance().level;
        if(l!=world){views.clear();world=l;model=null;}
        if(l!=null)views.values().removeIf(v->l.getGameTime()-v.time>25);
    }
    private static void preview(Minecraft mc,RenderLevelStageEvent e){
        var p=mc.player;
        if(p==null||p.isSpectator()||mc.options.hideGui||mc.screen!=null||BloomBreed.kind(p.getMainHandItem())!=41
            ||views.containsKey(p.getId())||BloomTankView.root.isUnbound())return;
        if(!(p.pick(5,e.getPartialTick(),false) instanceof net.minecraft.world.phys.BlockHitResult hit)
            ||hit.getType()!=net.minecraft.world.phys.HitResult.Type.BLOCK||hit.getDirection()!=net.minecraft.core.Direction.UP)return;
        var pos=hit.getBlockPos().above();
        boolean free=mc.level.isEmptyBlock(pos)&&mc.level.isEmptyBlock(pos.above())
            &&mc.level.getBlockState(pos.below()).isFaceSturdy(mc.level,pos.below(),net.minecraft.core.Direction.UP);
        var q=Vec3.atBottomCenterOf(pos).subtract(e.getCamera().getPosition());
        var box=new net.minecraft.world.phys.AABB(q.x-.46,q.y+.015,q.z-.46,q.x+.46,q.y+.075,q.z+.46);
        var buffers=mc.renderBuffers().bufferSource();var lines=RenderType.lines();
        net.minecraft.client.renderer.LevelRenderer.renderLineBox(e.getPoseStack(),buffers.getBuffer(lines),box,
            free?.31f:1,free?.96f:.26f,.38f,.8f);
        buffers.endBatch(lines);
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES)return;
        preview(Minecraft.getInstance(),e);
        if(views.isEmpty())return;
        var mc=Minecraft.getInstance();if(mc.level==null||world!=mc.level)return;
        if(model==null)model=load();
        if(model.length==0)return;
        var buffers=mc.renderBuffers().bufferSource();var b=buffers.getBuffer(SKIN);
        var ps=e.getPoseStack();Vec3 eye=e.getCamera().getPosition();
        for(var v:views.values()){
            var s=v.state;var a=v.arc;var root=s.base().subtract(eye);
            if(root.lengthSqr()>48*48)continue;
            float elapsed=mc.level.getGameTime()-v.time+e.getPartialTick();
            float t=s.flight()<0?-1:s.flight()+elapsed;
            ps.pushPose();ps.translate(root.x,root.y,root.z);
            float grow=Math.min(1,(401-s.remaining()+elapsed)/8f);ps.scale(grow,grow,grow);
            part(ps,b,0);
            ps.translate(0,13.5/16,0);ps.mulPose(Axis.YP.rotation((float)v.yaw(elapsed)));part(ps,b,1);
            ps.mulPose(Axis.XP.rotation((float)v.pitch(elapsed)));
            if(t>=0&&t<6)ps.translate(0,0,.135*Math.sin(t*Math.PI/6));
            part(ps,b,2);
            for(int i=0;i<4;i++){
                float angle=i*(float)Math.PI/2;
                float opening=t>=0&&t<10?(float)Math.sin(Math.PI*t/10)*.52f:.07f*(float)Math.sin((mc.level.getGameTime()%1000+elapsed)*.13+i*.55);
                ps.pushPose();
                ps.translate(Math.cos(angle)*3.8/16,Math.sin(angle)*3.8/16,-9./16);
                ps.mulPose(Axis.ZP.rotation(angle));ps.mulPose(Axis.YP.rotation(-opening));ps.mulPose(Axis.ZP.rotation(-angle));
                part(ps,b,3+i);ps.popPose();
            }
            ps.popPose();
            if(t>=0&&t<a.duration()){
                var q=a.at(t).subtract(eye);var f=a.at(t+.1).subtract(a.at(t-.1));
                ps.pushPose();ps.translate(q.x,q.y,q.z);
                ps.mulPose(Axis.YP.rotation((float)Math.atan2(-f.x,-f.z)));
                ps.mulPose(Axis.XP.rotation((float)Math.atan2(f.y,f.horizontalDistance())));
                ps.mulPose(Axis.ZP.rotation(t*.55f));part(ps,b,s.shots()%3==0?8:7);ps.popPose();
            }
        }
        buffers.endBatch(SKIN);
    }
}
