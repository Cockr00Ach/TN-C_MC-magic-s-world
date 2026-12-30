package com.tnc.tnc.boss.client;

import com.tnc.tnc.boss.YanDarkBossEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** 公孙衍（迷失）的 GeckoLib 模型：只回答"模型/贴图/动画在哪" ✓ */
public class YanDarkGeoModel extends GeoModel<YanDarkBossEntity> {
    private static final class Stride {
        double time, phase, weight, lateral, forward;
        net.minecraft.world.phys.Vec3 last;
    }
    private final java.util.Map<YanDarkBossEntity,Stride> steps=new java.util.WeakHashMap<>();

    @Override
    public void setCustomAnimations(YanDarkBossEntity actor,long id,
            software.bernie.geckolib.core.animation.AnimationState<YanDarkBossEntity> state){
        super.setCustomAnimations(actor,id,state);
        if(actor.isCompanion() && com.tnc.tnc.client.StoryMeditationPose.pose(this,actor,state.getPartialTick()))return;
        if(!actor.level().dimension().equals(com.tnc.tnc.world.yan.YanPrologue.WORLD))return;
        Stride stride=steps.computeIfAbsent(actor,key->new Stride());
        double now=actor.tickCount+state.getPartialTick();
        var here=actor.getPosition(state.getPartialTick());
        double dt=now-stride.time;
        if(stride.last!=null&&dt>0&&dt<6){
            var delta=here.subtract(stride.last);
            double distance=delta.horizontalDistance();
            double blend=1-Math.exp(-dt*.56);
            double moving=Math.min(1,distance/(dt*.035));
            if(distance>dt*.25)moving=0;
            stride.weight+=(moving-stride.weight)*blend;
            if(moving>.01){
                stride.phase+=distance*Math.PI*2/1.08;
                double yaw=Math.toRadians(actor.yBodyRot);
                stride.lateral+=((delta.x*Math.cos(yaw)+delta.z*Math.sin(yaw))/distance-stride.lateral)*blend;
                stride.forward+=((delta.z*Math.cos(yaw)-delta.x*Math.sin(yaw))/distance-stride.forward)*blend;
            }
        }else if(dt<0||dt>=6)stride.weight=0;
        stride.last=here;
        stride.time=now;
        float bob=(float)(.52*stride.weight*Math.pow(Math.sin(stride.phase),2));
        for(String name:new String[]{"head","body","armLeft","armRight"}){
            var bone=getAnimationProcessor().getBone(name);
            if(bone!=null)bone.setPosY(bob);
        }
        for(int sign:new int[]{1,-1}){
            var leg=getAnimationProcessor().getBone(sign==1?"legLeft":"legRight");
            if(leg==null)continue;
            double swing=sign*Math.sin(stride.phase)*stride.weight;
            double lift=Math.max(0,sign*Math.cos(stride.phase))*stride.weight;
            leg.setRotZ((float)(swing*stride.lateral*.235));
            leg.setRotX((float)(-swing*stride.forward*.32+.12*lift));
            leg.setPosY((float)(lift*2.05));
            var cloth=getAnimationProcessor().getBone(sign==1?"trainLeft":"trainRight");
            if(cloth!=null)cloth.setRotZ((float)(.115*stride.weight*sign*Math.sin(stride.phase-.64)));
        }
    }
    @Override
    public ResourceLocation getModelResource(YanDarkBossEntity a) { return a.isCompanion() ? ResourceLocation.fromNamespaceAndPath("tnc","geo/entity/yan.geo.json") : YanDarkBossEntity.modelResource(); }
    @Override
    public ResourceLocation getTextureResource(YanDarkBossEntity a) { return a.isCompanion() ? ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/yan_bedrock.png") : YanDarkBossEntity.textureResource(); }
    @Override
    public ResourceLocation getAnimationResource(YanDarkBossEntity a) { return a.isCompanion() ? ResourceLocation.fromNamespaceAndPath("tnc","animations/entity/yan.animation.json") : a.level().dimension().equals(com.tnc.tnc.world.yan.YanPrologue.WORLD) ? ResourceLocation.fromNamespaceAndPath("tnc","animations/entity/regent.animation.json") : YanDarkBossEntity.animationResource(); }
    @Override
    public boolean crashIfBoneMissing() { return false; }
}
