package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.WarriorActionCue;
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

    private record DrawAnchors(float lineY, float restingNock, float[] nocks, float[] tips) {
        float nock(int age) { return nocks[pullStage(age)]; }
        float tip(int age) { return tips[pullStage(age)]; }
    }

    private static final DrawAnchors STANDARD = new DrawAnchors(7.916665f, 11.17f,
            new float[]{12f, 13.5f, 14.66667f}, new float[]{-1.16667f, .33333f, 1.5f});
    private static final DrawAnchors HORN = new DrawAnchors(7.916665f, 9.45f,
            new float[]{10.5f, 12.16667f, 13.5f}, new float[]{-2.66667f, -1f, .5f});
    // Centres of the string and the arrow tip in the four exported solar OBJ states.
    private static final DrawAnchors SOLAR = new DrawAnchors(8f, 11.9585f,
            new float[]{14.06974f, 16.74398f, 18.99597f}, new float[]{-.45687f, 2.21737f, 4.46936f});

    private static int pullStage(int age) { return age >= 18 ? 2 : age >= 13 ? 1 : 0; }

    private static DrawAnchors anchors(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals("tnc")) return null;
        return switch (id.getPath()) {
            case "bow", "moon_bow", "storm_bow", "ember_bow" -> STANDARD;
            case "laminated_horn_bow" -> HORN;
            case "mythic_solar_bow" -> SOLAR;
            default -> null;
        };
    }

    /** Camera-relative aim for the authored 3-D bows, with arrows along local -X. */
    static boolean chargedDraw(WarriorAnimationClient.Active active){
        return active!=null && active.hold() && active.animation()==com.tnc.tnc.warrior.WarriorAnimation.BOW_CHARGE;
    }

    private static int drawAge(LivingEntity entity){
        var active=WarriorAnimationClient.active(entity.getId());
        return chargedDraw(active)?(int)Math.min(100,Math.max(0,WarriorAnimationClient.clock()-active.startTick()))
                :entity.getTicksUsingItem();
    }

    static void draw(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack pose) {
        var geometry = anchors(stack);
        if (geometry == null) return;
        int age=drawAge(entity);
        float time=age+Minecraft.getInstance().getFrameTime();
        float u=Mth.clamp(time/18f,0,1);
        float pull=u*u*(3-2*u);
        float side=left?-1:1;
        float tip = geometry.tip(age);
        var display=modelDisplay(entity,stack,context,left);

        // The nock lies on the near, lower side of the sightline, clear of the optical axis.
        var back=new Vector3f(side*Mth.lerp(pull,.76f,.70f),Mth.lerp(pull,-.60f,-.52f),Mth.lerp(pull,.47f,.58f)).normalize();
        var up=new Vector3f(side*Mth.lerp(pull,.24f,.13f),1,0);
        up.fma(-up.dot(back),back).normalize();
        var normal=new Vector3f(back).cross(up);
        var sight=new org.joml.Matrix3f().setColumn(0,back).setColumn(1,up).setColumn(2,normal);
        var desired=new Matrix4f().translation(side*.21f*(1-pull),-.20f*(1-pull),-1.52f-.055f*pull)
                .rotate(new Quaternionf().setFromNormalized(sight)).scale(.96f)
                .translate(-(tip-8)/16f,-(geometry.lineY()-8)/16f,0)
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
        if(entity.getUseItem().getItem()!=stack.getItem() && !chargedDraw(WarriorAnimationClient.active(entity.getId())))return;
        var context=left?ItemDisplayContext.FIRST_PERSON_LEFT_HAND:ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
        drawn.set(pose.last().pose()).mul(modelDisplay(entity,stack,context,left));
        shooter=entity.getUUID();
        drawnItem=stack;
        drawnLeft=left;
        lastDrawAge=drawAge(entity);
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

    static Vector3f stringGrip(LivingEntity entity,ItemStack stack,ItemDisplayContext context,boolean left,PoseStack item,
                               boolean drawing,WarriorAnimationClient.Active action,float pluck) {
        var geometry = anchors(stack);
        if (geometry == null) return null;
        float nock = geometry.restingNock();
        float pending=pendingDraw(entity,stack,left,action);
        if(drawing)nock=geometry.nock(drawAge(entity));
        else if(pending>0)nock=Mth.lerp(pending,nock,geometry.nock(lastDrawAge));
        else if(action!=null && action.slot()==WarriorActionCue.BOW_LOOSE.id && entity.getUUID().equals(shooter)
                && left==drawnLeft && stack.getItem()==drawnItem.getItem() && Math.abs(action.startTick()-lastDraw)<=3) {
            float t=action.progress(Minecraft.getInstance().getFrameTime());
            nock=Mth.lerp(Math.min(1,t/.55f),geometry.nock(lastDrawAge),nock);
        }
        var display=modelDisplay(entity,stack,context,left);
        var hand=display.transformPosition(new Vector3f((nock-8)/16f,(geometry.lineY()-8)/16f,0));
        item.last().pose().transformPosition(hand).add((left?1:-1)*.045f*pluck,.025f*pluck,.115f*pluck);
        if(pending>0 && pending<1)hand.lerp(new Vector3f(left?.52f:-.52f,-.80f,-.22f),1-pending);
        return hand;
    }
}
