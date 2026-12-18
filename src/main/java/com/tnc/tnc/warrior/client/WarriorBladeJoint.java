package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Carry the displayed hilt in the palm and present the cutting edge to the stroke. */
public final class WarriorBladeJoint {
    private WarriorBladeJoint() {}

    public static void apply(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose) {
        if (context!=ItemDisplayContext.THIRD_PERSON_RIGHT_HAND && context!=ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return;
        if (!(entity instanceof Player player)) return;
        boolean partner=left!=(player.getMainArm()==HumanoidArm.LEFT);
        boolean twin=com.tnc.tnc.bronze.BronzeTwinWeapon.active(player)
                && com.tnc.tnc.bronze.BronzeTwinWeapon.isPair(stack);
        if (partner && !twin) return;
        var active=WarriorAnimationClient.active(player.getId());
        var carry=WarriorPose.carryClip(player);
        var clip=active==null?carry:WarriorMartialClips.clip(active,stack);
        if (clip==null || !clip.moves("bladeAim") || !clip.moves("bladeNormal")) return;
        boolean bow=com.tnc.tnc.warrior.WarriorWeapons.family(stack)==com.tnc.tnc.warrior.WarriorWeaponFamily.BOW;
        if(bow && active==null)return;
        if (bow && active.slot()!=1 && active.slot()!=2 && player.isUsingItem() && player.getUseItem().getItem()==stack.getItem()) return;
        var mc=Minecraft.getInstance();
        float partial=mc.getFrameTime(), weight=active==null?1:active.weight(partial);
        float t=active==null?clip.lengthSeconds():active.poseProgress(player,
                active.progress(partial))*clip.lengthSeconds();
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id==null) return;
        BakedModel model=mc.getItemRenderer().getModel(stack,player.level(),player,player.getId()+context.ordinal());
        var parsed=WarriorModelBlade.find(id);
        if (twin) parsed=java.util.Optional.of(bronzeHalberd(partner));
        Vec3 grip=parsed.isPresent()?parsed.get().grip():fallbackGrip(id);
        Vec3 tip=parsed.isPresent()?parsed.get().tip():WarriorModelBlade.fromBaked(id,model,grip).tip();
        // For the bow block and shove, guide the line between the two nocks.
        // The riser's offset from the string must not tilt that line.
        if (bow) tip=grip.add(0,1,0);
        var display=new PoseStack();
        model.getTransforms().getTransform(context).apply(left,display);
        var matrix=display.last().pose();
        var anchor=matrix.transformPosition(new Vector3f((float)grip.x-.5f,(float)grip.y-.5f,(float)grip.z-.5f));
        Vec3 d=tip.subtract(grip);
        var original=matrix.transformDirection(d.toVector3f());
        if (original.lengthSquared()<1e-8f) return;
        original.normalize();
        boolean alongZ=Math.abs(d.z)>Math.max(Math.abs(d.x),Math.abs(d.y));
        var face=display.last().normal().transform(alongZ?new Vector3f(0,1,0):new Vector3f(0,0,1));
        if (partner) face.negate();
        face.fma(-face.dot(original),original);
        if (face.lengthSquared()<1e-8f) return;
        face.normalize();
        var turn=orientation(clip,t,left,original,face);
        boolean fromCarry=active!=null && !bow && carry!=null && carry.moves("bladeAim");
        var base=fromCarry?orientation(carry,carry.lengthSeconds(),left,original,face):new Quaternionf();
        var blended=base.slerp(turn,weight);
        // Vanilla ItemInHandLayer has already applied Rx(-90) Ry(180) and its
        // handed socket. This point is the inside of the 9-pixel palm lever.
        var hilt=new Vector3f(anchor).lerp(new Vector3f((left?1f:-1f)/16f,-2f/16f,1f/16f),fromCarry?1:weight);
        if(active!=null)WarriorHandoff.blade(player,left,id,active,hilt,blended);
        pose.translate(hilt.x,hilt.y,hilt.z);
        if(active==null){
            var state=WarriorHandling.get(player);
            if(state!=null){
                float spin=state.spin(partial);
                float bank=state.flower(partial).bank();
                if(bank!=0)pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((left?-1:1)*bank));
                if(spin%360!=0)pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((left?-1:1)*spin));
            }
        }
        pose.mulPose(blended);
        pose.translate(-anchor.x,-anchor.y,-anchor.z);
    }

    private static Quaternionf orientation(WarriorComboAnimations.Clip clip,float t,boolean left,
                                           Vector3f original,Vector3f face) {
        var desired=read(clip,"bladeAim",t,left);
        var normal=read(clip,"bladeNormal",t,left);
        // A cut-plane normal is the cross product of the edge and the stroke.
        // A reflection reverses that cross product's orientation as well.
        if (left) normal.negate();
        if (desired.lengthSquared()<1e-8f) return new Quaternionf();
        desired.normalize();
        normal.fma(-normal.dot(desired),desired);
        if (normal.lengthSquared()<1e-8f) return new Quaternionf();
        normal.normalize();
        var swing=new Quaternionf().rotationTo(original,desired);
        face=new Vector3f(face).rotate(swing);
        float twist=(float)Math.atan2(desired.dot(new Vector3f(face).cross(normal)),face.dot(normal));
        return new Quaternionf().rotationAxis(twist,desired).mul(swing);
    }

    private static Vector3f read(WarriorComboAnimations.Clip clip,String bone,float seconds,boolean left) {
        float[] v=clip.rotation(bone,seconds);
        return new Vector3f(left?-v[0]:v[0],v[1],v[2]);
    }

    // The paired weapon uses a custom block-entity item renderer with no
    // baked quads. Coordinates come from the twin meshes' wooden cores and tips.
    static WarriorModelBlade.Blade bronzeHalberd(boolean partner) {
        Vec3 grip=new Vec3(8,7.90,8).scale(1/16.0);
        // The partner's mesh renderer turns its blade through 180 degrees about Y.
        Vec3 tip=(partner?new Vec3(9.882,30.644,8):new Vec3(8,31.324,8)).scale(1/16.0);
        return new WarriorModelBlade.Blade(grip,tip);
    }

    static Vec3 fallbackGrip(ResourceLocation id) {
        if(id.getNamespace().equals("tnc")) {
            // Centres of the authored leather binding or cast grip core.
            switch(id.getPath()) {
                case "greatsword": return new Vec3(5.25,6.375,8).scale(1/16.0);
                case "bronze_dao","bronze_greatsword": return new Vec3(8,-3.4,8).scale(1/16.0);
                case "bronze_dagger": return new Vec3(8,-.6,8).scale(1/16.0);
                case "bronze_spear": return new Vec3(8,-3.66,8).scale(1/16.0);
                case "hammer": return new Vec3(5.74,5.76,8).scale(1/16.0);
            }
        }
        return WarriorModelGrip.find(id).orElse(new Vec3(3/16.0,3/16.0,.5));
    }
}
