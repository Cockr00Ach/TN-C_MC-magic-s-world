package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.WarriorActionCue;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Preserve the camera-relative vanilla draw pose across the server-confirmed loose. */
final class WarriorBowView {
    private WarriorBowView() {}
    private static final Matrix4f drawn=new Matrix4f();
    private static java.util.UUID shooter;
    private static ItemStack drawnItem=ItemStack.EMPTY;
    private static double lastDraw=Double.NEGATIVE_INFINITY;
    private static int lastDrawAge;
    private static boolean drawnLeft;

    /** A camera rig for the five approved 3-D bows. Their arrows point along local -X. */
    static void draw(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack pose) {
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(id==null || !id.getNamespace().equals("tnc"))return;
        boolean horn=id.getPath().equals("laminated_horn_bow");
        if(!horn && !id.getPath().equals("bow") && !id.getPath().equals("moon_bow")
                && !id.getPath().equals("storm_bow") && !id.getPath().equals("ember_bow"))return;
        int age=entity.getTicksUsingItem();
        float time=age+Minecraft.getInstance().getFrameTime();
        float u=Mth.clamp(time/18f,0,1);
        float pull=u*u*(3-2*u);
        float side=left?-1:1;
        // The three pull models move both ends of the shaft. Centre the exposed tip face.
        float tip=age>=18?(horn?.5f:1.5f):age>=13?(horn?-1f:.33333f):(horn?-2.66667f:-1.16667f);
        var display=modelDisplay(entity,stack,context,left);

        // The nock lies on the near, lower side of the sightline, clear of the optical axis.
        var back=new Vector3f(side*Mth.lerp(pull,.76f,.70f),Mth.lerp(pull,-.60f,-.52f),Mth.lerp(pull,.47f,.58f)).normalize();
        var up=new Vector3f(side*Mth.lerp(pull,.24f,.13f),1,0);
        up.fma(-up.dot(back),back).normalize();
        var normal=new Vector3f(back).cross(up);
        var sight=new org.joml.Matrix3f().setColumn(0,back).setColumn(1,up).setColumn(2,normal);
        var desired=new Matrix4f().translation(side*.21f*(1-pull),-.20f*(1-pull),-1.52f-.055f*pull)
                .rotate(new Quaternionf().setFromNormalized(sight)).scale(.96f)
                .translate(-(tip-8)/16f,-(7.916665f-8)/16f,0)
                .mul(new Matrix4f(display).invert());
        // Cancel just the model display transform. The baked renderer applies it again after
        // this hook, so the same matrix places the real model, weapon hand and string hand.
        var actual=pose.last().pose();
        if(time<4) {
            float a=Mth.clamp(time/4,0,1);
            a=a*a*(3-2*a);
            var translation=actual.getTranslation(new Vector3f()).lerp(desired.getTranslation(new Vector3f()),a);
            var rotation=actual.getUnnormalizedRotation(new Quaternionf()).normalize()
                    .slerp(desired.getUnnormalizedRotation(new Quaternionf()).normalize(),a);
            var scale=actual.getScale(new Vector3f()).lerp(desired.getScale(new Vector3f()),a);
            actual.translationRotateScale(translation,rotation,scale);
        } else actual.set(desired);
        pose.last().normal().rotation(actual.getUnnormalizedRotation(new Quaternionf()).normalize());
    }

    private static Matrix4f modelDisplay(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left) {
        var model=Minecraft.getInstance().getItemRenderer().getModel(stack,entity.level(),entity,entity.getId()+context.ordinal());
        var display=new PoseStack();
        model.getTransforms().getTransform(context).apply(left,display);
        return display.last().pose();
    }

    static void remember(LivingEntity entity,ItemStack stack,boolean left,PoseStack pose) {
        if(entity.getUseItem().getItem()!=stack.getItem())return;
        var context=left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        drawn.set(pose.last().pose()).mul(modelDisplay(entity,stack,context,left));
        shooter=entity.getUUID();
        drawnItem=stack;
        drawnLeft=left;
        lastDrawAge=entity.getTicksUsingItem();
        lastDraw=WarriorAnimationClient.clock()+Minecraft.getInstance().getFrameTime();
    }

    static float pendingDraw(LivingEntity entity,ItemStack stack,boolean left,WarriorAnimationClient.Active action) {
        if(entity.isUsingItem() || !entity.getUUID().equals(shooter) || left!=drawnLeft
                || stack.getItem()!=drawnItem.getItem())return 0;
        if(action!=null && action.animation()!=com.tnc.tnc.warrior.WarriorAnimation.BOW_CHARGE)return 0;
        double age=WarriorAnimationClient.clock()+Minecraft.getInstance().getFrameTime()-lastDraw;
        if(age<0 || age>=4)return 0;
        float u=Mth.clamp((float)(age-2)/2,0,1);
        return 1-u*u*(3-2*u);
    }

    static void keepDraw(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack pose,float weight) {
        // The use flag can fall one tick before the loose packet. Render the stored camera
        // frame with the currently selected (now relaxed) model's baked display.
        var m=pose.last().pose();
        var hold=new Matrix4f(drawn).mul(new Matrix4f(modelDisplay(entity,stack,context,left)).invert());
        if(weight>=1)m.set(hold);
        else {
            var position=m.getTranslation(new Vector3f()).lerp(hold.getTranslation(new Vector3f()),weight);
            var rotation=m.getUnnormalizedRotation(new Quaternionf()).normalize()
                    .slerp(hold.getUnnormalizedRotation(new Quaternionf()).normalize(),weight);
            var scale=m.getScale(new Vector3f()).lerp(hold.getScale(new Vector3f()),weight);
            m.translationRotateScale(position,rotation,scale);
        }
        pose.last().normal().rotation(m.getUnnormalizedRotation(new Quaternionf()).normalize());
    }

    static boolean loose(LivingEntity entity,ItemStack stack,boolean left,WarriorAnimationClient.Active action,
                         WarriorSwordView.Blade blade,float partial,PoseStack pose) {
        if(action.slot()!=WarriorActionCue.BOW_LOOSE.id || !entity.getUUID().equals(shooter)
                || left!=drawnLeft || drawnItem.getItem()!=stack.getItem()
                || Math.abs(action.startTick()-lastDraw)>3)return false;
        float t=action.progress(partial);
        float settle=Mth.clamp((t-.12f)/.88f,0,1);
        settle=settle*settle*(3-2*settle);
        float kick=(float)Math.sin(Math.PI*Mth.clamp(t/.42f,0,1));
        var pivot=blade.grip();
        // The resting bow and full-pull override have different baked display rotations.
        // Start the recoil in the last displayed model frame, including its grip and limb cant.
        var context=left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        var fromDraw=new Matrix4f(pose.last().pose()).invert().mul(drawn)
                .mul(new Matrix4f(modelDisplay(entity,stack,context,left)).invert());
        var grip=fromDraw.transformPosition(new Vector3f(pivot)).lerp(pivot,settle).add((left?-1:1)*kick*.018f,kick*.014f,kick*.055f);
        var turn=fromDraw.getUnnormalizedRotation(new Quaternionf()).normalize().slerp(new Quaternionf(),settle).rotateX(-.075f*kick);
        var scale=fromDraw.getScale(new Vector3f()).lerp(new Vector3f(1),settle);
        pose.translate(grip.x,grip.y,grip.z);pose.mulPose(turn);pose.scale(scale.x,scale.y,scale.z);
        pose.translate(-pivot.x,-pivot.y,-pivot.z);
        return true;
    }

    private static float nockX(boolean horn,int age) {
        return age>=18?(horn?13.5f:14.66667f):age>=13?(horn?12.16667f:13.5f):(horn?10.5f:12f);
    }

    static Vector3f stringGrip(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack item,
                               boolean drawing,WarriorAnimationClient.Active action,float pluck) {
        var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
        if(key==null || !key.getNamespace().equals("tnc"))return null;
        String id=key.getPath();
        if(!(id.equals("bow") || id.equals("moon_bow") || id.equals("storm_bow") || id.equals("ember_bow")
                || id.equals("laminated_horn_bow")))return null;
        boolean horn=id.equals("laminated_horn_bow");
        float nock=horn?9.45f:11.17f;
        float pending=pendingDraw(entity,stack,left,action);
        if(drawing)nock=nockX(horn,entity.getTicksUsingItem());
        else if(pending>0)nock=Mth.lerp(pending,nock,nockX(horn,lastDrawAge));
        else if(action!=null && action.slot()==WarriorActionCue.BOW_LOOSE.id && entity.getUUID().equals(shooter)
                && left==drawnLeft && stack.getItem()==drawnItem.getItem() && Math.abs(action.startTick()-lastDraw)<=3) {
            float t=action.progress(Minecraft.getInstance().getFrameTime());
            nock=Mth.lerp(Math.min(1,t/.55f),nockX(horn,lastDrawAge),nock);
        }
        var display=modelDisplay(entity,stack,context,left);
        var hand=display.transformPosition(new Vector3f((nock-8)/16f,(7.916665f-8)/16f,0));
        item.last().pose().transformPosition(hand).add((left?1:-1)*.045f*pluck,.025f*pluck,.115f*pluck);
        if(pending>0 && pending<1)hand.lerp(new Vector3f(left?.52f:-.52f,-.80f,-.22f),1-pending);
        return hand;
    }
}
