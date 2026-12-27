package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.WarriorWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Small view-space adaptation of the same attack timeline; never rotates the camera. */
public final class WarriorFirstPersonPose {
    private WarriorFirstPersonPose() {}
    public static void apply(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack pose){
        WarriorBladeJoint.apply(entity,stack,context,left,pose);
        if(!context.firstPerson() || entity!=Minecraft.getInstance().player
                || left!=(entity.getMainArm()==HumanoidArm.LEFT)&&!com.tnc.tnc.bronze.BronzeTwinWeapon.active(entity))return;
        float knee=WarriorPose.kneeWeight(Minecraft.getInstance().player);
        if(knee>0){
            pose.translate(0,-.14*knee,.035*knee);
            pose.mulPose(Axis.ZP.rotationDegrees((left?-1:1)*13*knee));
        }
        var family=WarriorWeapons.family(stack);
        var transition=WarriorViewTransition.hand(left);
        if(family==null){transition.clear();return;}
        boolean bow = family==com.tnc.tnc.warrior.WarriorWeaponFamily.BOW;
        var active=WarriorAnimationClient.active(entity.getId());
        boolean guardOrBreak=active!=null && (active.slot()==1 || active.slot()==2);
        boolean explicitBow=bow && active!=null && (guardOrBreak || com.tnc.tnc.warrior.WarriorActionCue.of(active.slot())!=null);
        boolean drawing=bow && entity.isUsingItem() && entity.getUsedItemHand()==net.minecraft.world.InteractionHand.MAIN_HAND
                && entity.getUseItem().getItem()==stack.getItem();
        drawing |= bow && WarriorBowView.chargedDraw(active);
        if(drawing && !explicitBow){
            transition.clear();
            WarriorBowView.draw(entity,stack,context,left,pose);
            WarriorBowView.remember(entity,stack,left,pose);
            return;
        }
        float pending=bow?WarriorBowView.pendingDraw(entity,stack,left,active):0;
        if(pending>0) {
            transition.clear();
            WarriorBowView.keepDraw(entity,stack,context,left,pose,pending);
            return;
        }
        if(active==null || bow && !drawing && active.animation()==com.tnc.tnc.warrior.WarriorAnimation.BOW_CHARGE){
            transition.clear();WarriorCarryView.apply(entity,stack,context,left,family,1,pose);return;
        }
        var clip=WarriorMartialClips.clip(active,stack);
        boolean cameraTrack=clip!=null && clip.moves("viewStrength");
        if(!cameraTrack)transition.clear();
        boolean authored=cameraTrack || clip!=null && clip.moves("viewAngles");
        boolean sword=family==com.tnc.tnc.warrior.WarriorWeaponFamily.LONGSWORD
                || family==com.tnc.tnc.warrior.WarriorWeaponFamily.GREATSWORD;
        if((sword && authored || cameraTrack) && (!entity.isUsingItem() || guardOrBreak || explicitBow))
            WarriorSwordView.removeVanillaSwing(stack,left,pose);
        WarriorCarryView.apply(entity,stack,context,left,family,1-active.weight(Minecraft.getInstance().getFrameTime()),pose);
        if(active.slot()>=3 && active.slot()<=6){
            var foot=com.tnc.tnc.warrior.WarriorFootwork.of(
                    com.tnc.tnc.warrior.WarriorWeaponRanks.branch(stack),active.slot());
            if(foot!=null){
                float phase=active.progress(Minecraft.getInstance().getFrameTime());
                float sweep=(float)Math.sin(Math.toRadians(foot.rotation(phase)))*(left?-1:1);
                float pulse=(float)Math.sin(Math.PI*Math.min(1,phase*1.55f));
                pose.translate(.13*sweep,foot.airborne()?.10*pulse:0,foot.turn==0?-.18*pulse:0);
                pose.mulPose(Axis.ZP.rotationDegrees(22*sweep));
                if(foot.airborne())pose.mulPose(Axis.XP.rotationDegrees(-18*pulse));
            }
        }
        float charge=WarriorChargeVisual.scale(entity.getId(),Minecraft.getInstance().getFrameTime());
        if(charge>0 && !authored){
            float t=active.progress(Minecraft.getInstance().getFrameTime());
            var key=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
            var profile=com.tnc.tnc.warrior.WeaponChargeRules.profile(key==null?"":key.getPath(),family);
            boolean sweep=profile.arc()>=180;
            float strike=active.hold()?0:(float)Math.sin(Math.PI*Math.min(1,t*1.7f));
            float hand=left?-1:1;
            pose.translate(-.10*hand,.20-strike*.48,-.28);
            pose.mulPose(Axis.XP.rotationDegrees((sweep?-22:-68)+strike*(sweep?22:125)));
            pose.mulPose(Axis.YP.rotationDegrees((sweep?(-48+110*strike):0)*hand));
            pose.mulPose(Axis.ZP.rotationDegrees((sweep?-28+65*strike:8)*hand));
            return;
        }
        if(active.hold() && !authored)return;
        float partial=Minecraft.getInstance().getFrameTime();
        float t=active.progress(partial),weight=active.weight(partial);
        if(cameraTrack) {
            var blade=WarriorSwordView.blade(entity,stack,context,left);
            var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
            if(blade!=null && id!=null) {
                if(bow && WarriorBowView.loose(entity,stack,left,active,blade,partial,pose)){
                    transition.clear();return;
                }
                var grip=new org.joml.Vector3f();
                var rotation=new org.joml.Quaternionf();
                transition.sample(entity,id,family,left,active,clip,blade,partial,grip,rotation);
                pose.translate(grip.x,grip.y,grip.z);
                pose.mulPose(rotation);
                var pivot=blade.grip();
                pose.translate(-pivot.x,-pivot.y,-pivot.z);
                return;
            }
            transition.clear();
        }
        float raw=t;
        t=WarriorHeavyMotion.progress(active.animation(),family,active.hold(),t);
        boolean heavy=WarriorHeavyMotion.applies(active.animation(),family,active.hold());
        if(heavy){
            float load=WarriorHeavyMotion.brace(raw)*weight;
            pose.translate(0,-load*.55,-Math.max(0,load)*.30);
        }
        if(bow && !authored)return;
        if(clip!=null && (cameraTrack || WarriorMartialViewMotion.supports(clip.name()))) {
            var blade=authored && !cameraTrack?WarriorSwordView.blade(entity,stack,context,left):null;
            var pivot=blade==null?new org.joml.Vector3f():blade.grip();
            var hilt=new org.joml.Vector3f();
            var rotation=new org.joml.Quaternionf();
            var frame=WarriorMartialViewMotion.sample(clip,t,left);
            if(sword && blade!=null)frame=WarriorSwordView.stroke(active.animation(),stack,t,left,blade,frame);
            float degrees=net.minecraft.util.Mth.DEG_TO_RAD*weight;
            rotation.rotationXYZ(frame.pitch()*degrees,frame.yaw()*degrees,frame.roll()*degrees);
            hilt.set(pivot);
            if(!sword)hilt.rotate(rotation);
            hilt.add((float)frame.x()*weight,(float)frame.y()*weight,(float)frame.z()*weight);
            var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
            if(id!=null)WarriorHandoff.view(entity,left,id,active,hilt,rotation);
            pose.translate(hilt.x,hilt.y,hilt.z);
            pose.mulPose(rotation);
            pose.translate(-pivot.x,-pivot.y,-pivot.z);
            return;
        }
        float x,y,z;
        if(clip!=null){
            var angles=clip.rotation("armRight",t*clip.lengthSeconds());
            x=angles[0];y=angles[1];z=angles[2];
        }else{
            var angles=family==com.tnc.tnc.warrior.WarriorWeaponFamily.HAMMER
                    ?WarriorHammerGrowth.fallbackPose(active.animation(),t,false)
                    :WarriorPoseMath.of(active.animation(),t,false);
            x=(float)Math.toDegrees(angles.rightArmX());
            y=(float)Math.toDegrees(angles.rightArmY());
            z=(float)Math.toDegrees(angles.rightArmZ());
        }
        float sign=left?-1:1;
        // Bounded angles keep long weapons in view, even for whole-body spinning finishers.
        pose.mulPose(Axis.XP.rotationDegrees(compress(x,heavy?56:42)*weight));
        pose.mulPose(Axis.YP.rotationDegrees(compress(y,35)*weight*sign));
        pose.mulPose(Axis.ZP.rotationDegrees(compress(z,heavy?65:55)*weight*sign));
    }
    static float compress(float degrees,float limit){
        return (float)(limit*Math.tanh(degrees/100.0));
    }

}
