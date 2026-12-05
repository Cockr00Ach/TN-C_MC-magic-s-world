package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.WarriorAnimation;
import com.tnc.tnc.warrior.WarriorGripGeometry;
import com.tnc.tnc.warrior.WarriorWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/** Grows the actual item mount; the following trail/ornament draws inherit the same matrix. */
public final class WarriorHammerGrowthRenderer {
    private WarriorHammerGrowthRenderer() {}
    static float handScale(float scale) {
        if(scale<=1.6f)return scale;
        float excess=scale-1.6f;
        return 1.6f+.50f*excess/(.50f+excess);
    }
    static boolean giantHand(int entityId) { return WarriorExecutionVisual.giant(entityId); }
    static boolean active(AbstractClientPlayer player){
        var a=WarriorAnimationClient.active(player.getId());
        return a!=null && WarriorHeavyGrowth.applies(a.animation(),WarriorWeapons.family(player.getMainHandItem()),a.hold());
    }
    public static void apply(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack pose){
        if(!(entity instanceof AbstractClientPlayer player) || left!=(player.getMainArm()==HumanoidArm.LEFT) && !com.tnc.tnc.bronze.BronzeTwinWeapon.active(player)
                || !(context.firstPerson() || context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    || context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND))return;
        var a=WarriorAnimationClient.active(player.getId());
        var mc=Minecraft.getInstance();
        var family=WarriorWeapons.family(stack);
        float charged=WarriorChargeVisual.scale(player.getId(),mc.getFrameTime());
        boolean polearm=a!=null&&a.animation()==com.tnc.tnc.warrior.WarriorAnimation.ULTIMATE&&!com.tnc.tnc.warrior.WarriorPolearmUltimates.kind(stack).isEmpty();
        if(charged<=0 && !WarriorHeavyGrowth.usesEntityGrowth(family)&&!polearm)return;
        int points=player==mc.player?TemperingClient.points():WarriorPhantomScales.points(player.getUUID());
        float peak=WarriorHeavyGrowth.peak(points);
        float scale;
        if(charged>0)scale=charged;
        else
        if(a!=null && (a.hold() || a.progress(mc.getFrameTime())<1)){
            float t=WarriorHeavyMotion.progress(a.animation(),family,a.hold(),a.progress(mc.getFrameTime()));
            scale=WarriorHeavyGrowth.scale(a.animation(),family,a.hold(),t,peak);
        }else{
            // Vanilla attacks can start before the server animation arrives, including swings in air.
            float swing=player.getAttackAnim(mc.getFrameTime());
            scale=WarriorHeavyGrowth.scale(com.tnc.tnc.warrior.WarriorAnimation.SLASH_HORIZONTAL,family,false,swing,peak);
        }
        if(polearm){float age=a.progress(mc.getFrameTime())*96;String type=com.tnc.tnc.warrior.WarriorPolearmUltimates.kind(stack);if(type.equals("halberd"))scale=1+9*Math.max(0,Math.min(1,(age-24)/20))*(1-Math.max(0,Math.min(1,(age-88)/8)));else if(type.equals("scythe"))scale=WarriorExecutionVisual.giant(player.getId())?1+9*Math.max(0,Math.min(1,(age-48)/20)):1;}
        if(scale<=1.00001f)return;
        var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(key==null)return;
        var authoredGrip=WarriorModelGrip.find(key);
        Vec3 grip=authoredGrip.orElse(new Vec3(3/16.0,3/16.0,.5));
        if(context.firstPerson() && a!=null && key.getNamespace().equals("tnc")
                && (charged>0 || a.animation()==WarriorAnimation.ULTIMATE)) {
            boolean pair=com.tnc.tnc.bronze.BronzeTwinWeapon.isPair(stack)&&com.tnc.tnc.bronze.BronzeTwinWeapon.active(player);
            grip=pair?WarriorBladeJoint.bronzeHalberd(left!=(player.getMainArm()==HumanoidArm.LEFT)).grip()
                    :authoredGrip.orElseGet(()->WarriorBladeJoint.fallbackGrip(key));
            // The hand camera cannot follow the world model's eight- or twentyfold growth.
            // Show the charge building at its real binding, then ease toward a visible size.
            scale=handScale(scale);
        }
        if(context.firstPerson() && charged<=0 && a!=null && !a.hold()
                && a.progress(mc.getFrameTime())<1 && key.getNamespace().equals("tnc")
                && (key.getPath().equals("greatsword") || key.getPath().equals("bronze_greatsword"))) {
            var stroke=a.animation();
            if(stroke==WarriorAnimation.SLASH_LEFT || stroke==WarriorAnimation.SLASH_RIGHT || stroke==WarriorAnimation.GS_WALL) {
                // Keep tempering visible at the hand camera's fixed distance.
                // These two legacy meshes carry no grip metadata. Use the
                // same leather binding as their animated wrist socket.
                scale=1+(scale-1)*.125f;
                grip=authoredGrip.orElse((key.getPath().equals("greatsword")
                        ? new Vec3(5.25,6.375,8) : new Vec3(8,-3.4,8)).scale(1/16.0));
            }
        }
        // A basic left-click may begin with a vanilla swing before its packet arrives.
        // Use the skin hand binding as the pivot through both halves of that handoff.
        boolean basicSwing=a==null || !a.hold() && a.animation()==WarriorAnimation.SLASH_HORIZONTAL;
        if(context.firstPerson() && charged<=0 && basicSwing && key.getNamespace().equals("tnc")) {
            grip=authoredGrip.orElseGet(()->WarriorBladeJoint.fallbackGrip(key));
            if(scale>2.5f) {
                float excess=scale-2.5f;
                scale=2.5f+.5f*excess/(.5f+excess);
            }
        }
        if(context.firstPerson() && charged<=0 && a!=null && a.slot()==2 && !a.hold()
                && a.animation()==WarriorAnimation.HM_CUT && a.progress(mc.getFrameTime())<1 && key.getNamespace().equals("tnc")) {
            // The flanges and rear faces of these four hammer heads approach the
            // eye when raised. Ease only their in-hand visual growth above the
            // size that fits; the strike and the world-space tempering stay intact.
            float limit=switch(key.getPath()) {
                case "earthshaker_hammer" -> 2.50f;
                case "ironwood_mallet","ring_flange_hammer","thunder_bronze_hammer" -> 1.80f;
                default -> Float.POSITIVE_INFINITY;
            };
            if(scale>limit) {
                float excess=scale-limit;
                scale=limit+.55f*excess/(.55f+excess);
            }
        }
        var model=mc.getItemRenderer().getModel(stack,player.level(),player,player.getId()+context.ordinal());
        PoseStack displayed=new PoseStack();
        model.getTransforms().getTransform(context).apply(left,displayed);
        if (!context.firstPerson() && charged<=0 && basicSwing && a!=null && key.getNamespace().equals("tnc")
                && (key.getPath().equals("greatsword") || key.getPath().equals("monk_spade"))) {
            // Grow the cutting silhouette about the real binding. Full uniform growth
            // makes these pommels thicker than the player's shoulder-to-palm reach.
            Vec3 binding=authoredGrip.orElseGet(()->WarriorBladeJoint.fallbackGrip(key));
            Vec3 tip=WarriorModelBlade.find(key).orElseGet(()->WarriorModelBlade.fromBaked(key,model,binding)).tip();
            var axis=displayed.last().pose().transformDirection(tip.subtract(binding).toVector3f()).normalize();
            var face=key.getPath().equals("monk_spade")?new org.joml.Vector3f(0,1,0):new org.joml.Vector3f(0,0,1);
            displayed.last().normal().transform(face);
            face.fma(-axis.dot(face),axis).normalize();
            var turn=new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0,0,1),face);
            var pivot=WarriorGripGeometry.anchor(displayed.last().pose(),(float)binding.x,(float)binding.y,(float)binding.z);
            pose.translate(pivot.x,pivot.y,pivot.z);
            pose.mulPose(turn);
            float thickness=1+.35f*(1-(float)Math.exp(-(scale-1)/.35f));
            pose.scale(scale,scale,thickness);
            pose.mulPose(turn.conjugate());
            pose.translate(-pivot.x,-pivot.y,-pivot.z);
            return;
        }
        var anchor=WarriorGripGeometry.anchor(displayed.last().pose(),(float)grip.x,(float)grip.y,(float)grip.z);
        var correction=WarriorGripGeometry.compensation(anchor,scale);
        pose.translate(correction.x(),correction.y(),correction.z());
        pose.scale(scale,scale,scale);
    }
}
