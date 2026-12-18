package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.bronze.BronzeTwinWeapon;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draw the wearer's actual skin from the edge of the hand view to the displayed grip. */
public final class WarriorGripArms {
    private static boolean rendering;

    static boolean rendering() { return rendering; }

    private WarriorGripArms() {}

    public static void render(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left,
                              PoseStack item, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        if (!context.firstPerson() || !(entity instanceof AbstractClientPlayer player)
                || player != mc.player || player.isInvisible() || player.isSpectator()) return;
        var family = WarriorWeapons.family(stack);
        if (family == null) return;
        boolean twin = BronzeTwinWeapon.isPair(stack) && BronzeTwinWeapon.active(player);
        boolean main = left == (player.getMainArm() == HumanoidArm.LEFT);
        if (!main && !twin) return;
        var active = WarriorAnimationClient.active(player.getId());
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || active == null && !id.getNamespace().equals("tnc")) return;
        var blade = WarriorSwordView.blade(player, stack, context, left);
        if (blade == null) return;
        // The final item matrix includes its hand-specific display, swing blending and growth
        // via the transformed grip below. Keep the skin in view coordinates at player scale.
        var transform = item.last().pose();
        var palm = transform.transformPosition(new Vector3f(blade.grip()));
        if (!palm.isFinite()) return;
        boolean narrow = "slim".equals(player.getModelName());
        var renderer = mc.getEntityRenderDispatcher().getRenderer(player);
        if (!(renderer instanceof PlayerRenderer skinRenderer)) return;
        boolean awaitingLoose=family==WarriorWeaponFamily.BOW && WarriorBowView.pendingDraw(player,stack,left,active)>0;
        boolean bowHands=family==WarriorWeaponFamily.BOW && (awaitingLoose || player.isUsingItem()
                || active!=null && active.slot()==com.tnc.tnc.warrior.WarriorActionCue.BOW_LOOSE.id);
        var shaft=transform.transformDirection(new Vector3f(blade.axis()));
        var face=item.last().normal().transform(new Vector3f(blade.face()));
        boolean meleeGrip=family!=WarriorWeaponFamily.BOW && shaft.isFinite() && face.isFinite()
                && shaft.lengthSquared()>1e-8f && face.lengthSquared()>1e-8f;
        Vector3f support=null;
        if(meleeGrip && blade.secondary()!=null) {
            var along=transform.transformPosition(new Vector3f(blade.secondary())).sub(palm);
            float spacing=along.length();
            if(Float.isFinite(spacing) && spacing>1e-4f) {
                along.div(spacing);
                support=new Vector3f(palm).fma(Math.min(.33f,spacing),along);
                shaft.set(along);
                if(blade.behind())shaft.negate();
            }
        }
        if(meleeGrip) {
            shaft.normalize();
            face.normalize();
            var action=WarriorHandling.get(player);
            float pass=action==null || support==null || !player.getOffhandItem().isEmpty()
                    ?0:action.flower(mc.getFrameTime()).pass();
            if(pass>0){
                var yielding=new Vector3f(palm).lerp(new Vector3f(left?-.23f:.23f,-.39f,-.48f),Math.max(0,pass*2-1));
                support.lerp(palm,Math.min(1,2*pass));
                drawArm(player,skinRenderer,narrow,left,yielding,buffers,light,false);
            }else drawGrip(player,skinRenderer,narrow,left,palm,shaft,face,buffers,light);
        } else drawArm(player,skinRenderer,narrow,left,palm,buffers,light,bowHands);
        if (!main || twin || !player.getOffhandItem().isEmpty()) return;
        var cue=active==null?null:com.tnc.tnc.warrior.WarriorActionCue.of(active.slot());
        boolean lowering=cue==com.tnc.tnc.warrior.WarriorActionCue.GUARD_LOWER;
        boolean guard = active != null && (active.slot()==1 || lowering ||
                cue==com.tnc.tnc.warrior.WarriorActionCue.PARRY_CONTACT ||
                cue==com.tnc.tnc.warrior.WarriorActionCue.GUARD_BROKEN);
        boolean bowBlock = family == WarriorWeaponFamily.BOW && active != null && (guard || active.slot() == 2);
        if (family==WarriorWeaponFamily.BOW && !bowBlock) {
            boolean drawing=WarriorBowView.chargedDraw(active) || player.isUsingItem() && player.getUsedItemHand()==net.minecraft.world.InteractionHand.MAIN_HAND
                    && player.getUseItem().getItem()==stack.getItem() && (active==null||
                    com.tnc.tnc.warrior.WarriorActionCue.of(active.slot())==null);
            var clip=active==null?null:WarriorMartialClips.clip(active,stack);
            boolean loose=clip!=null && clip.moves("viewString");
            if(drawing || loose || awaitingLoose) {
                float pluck=loose?clip.rotation("viewString",active.progress(mc.getFrameTime())*clip.lengthSeconds())[0]:0;
                var string=WarriorBowView.stringGrip(player,stack,context,left,item,drawing,active,pluck);
                if(string!=null && string.isFinite())drawArm(player,skinRenderer,narrow,!left,string,buffers,light,true);
            }
        } else if (bowBlock) {
            shaft.normalize();
            if(shaft.isFinite()) {
                var bowSupport=new Vector3f(palm).fma(.195f,shaft);
                if(lowering)lower(bowSupport,!left,active.progress(mc.getFrameTime()));
                drawArm(player,skinRenderer,narrow,!left,bowSupport,buffers,light,false);
            }
        } else if (support!=null) {
            var handling=WarriorHandling.get(player);
            float release=handling==null?0:handling.release(mc.getFrameTime());
            if(release>0){
                float pass=handling.flower(mc.getFrameTime()).pass();
                support.lerp(new Vector3f(left?.32f:-.32f,-.44f,-.48f),release*Math.max(0,1-2*pass));
                drawArm(player,skinRenderer,narrow,!left,support,buffers,light,false);
                return;
            }
            drawGrip(player,skinRenderer,narrow,!left,support,shaft,face,buffers,light);
        } else if (WarriorMartialClips.twoHanded(stack) || guard && family==WarriorWeaponFamily.LONGSWORD) {
            // Short bindings have room for one fist. Brace the main wrist clear of the guard.
            var wrist=(meleeGrip?elbow(left,palm,shaft):shoulder(left)).sub(palm).normalize();
            var brace = new Vector3f(palm).fma(.19f, wrist).add(left ? .073f : -.073f, -.06f, .01f);
            if(lowering && !WarriorMartialClips.twoHanded(stack))lower(brace,!left,active.progress(mc.getFrameTime()));
            drawArm(player, skinRenderer, narrow, !left, brace, buffers, light,false);
        }
    }

    private static void lower(Vector3f hand,boolean left,float t) {
        float u=t*t*(3-2*t);
        hand.lerp(new Vector3f(left?-.42f:.42f,-.75f,-.16f),u);
    }

    private static Vector3f shoulder(boolean left) {
        return new Vector3f(left ? -.41f : .41f, -.58f, .08f);
    }

    private static Vector3f elbow(boolean left,Vector3f palm,Vector3f shaft) {
        float side=left?-1:1;
        // Project the shaft tangent where it leaves the fist. If the blade passes towards
        // the sleeve, tuck the elbow below it; a descending blade lets the elbow flare out.
        float depth=Math.max(.20f,-palm.z);
        float x=shaft.x+palm.x*shaft.z/depth;
        float y=shaft.y+palm.y*shaft.z/depth;
        float scale=(float)Math.sqrt(x*x+y*y+.09f);
        float outward=Math.max(0,side*x/scale);
        float downward=Math.max(0,-y/scale);
        return new Vector3f(side*(.46f+.19f*downward-.16f*outward),-.45f-.22f*outward,-.32f);
    }

    private static void drawGrip(AbstractClientPlayer player,PlayerRenderer renderer,boolean slimArm,boolean left,
                                 Vector3f palm,Vector3f shaft,Vector3f face,MultiBufferSource buffers,int light) {
        var reach=new Vector3f(palm).sub(elbow(left,palm,shaft));
        float length=reach.length();
        if(length<.02f)return;
        var wrist=new Quaternionf().rotationTo(new Vector3f(0,1,0),reach.div(length));
        var across=wrist.transform(new Vector3f(1,0,0));
        var back=wrist.transform(new Vector3f(0,0,1));
        // Turn the thumb toward the forward end of the binding and the back of the fist
        // with the blade face. The two dot products give a continuous roll through edge-on poses.
        float thumb=(left?1f:-1f)*shaft.dot(back);
        float flat=2f*face.dot(across)*face.dot(back);
        wrist.rotateY(.78f*thumb+.28f*flat);
        var view=new PoseStack();
        view.translate(palm.x,palm.y,palm.z);
        view.mulPose(wrist);
        // Vanilla arms end at local Y=10. Keep one pixel of fingers beyond the hilt,
        // and put the binding on the thumb side of the palm so the guard stays visible.
        float gripY=9f;
        view.scale(.75f,Math.max(.75f,length*16f/(gripY+2f)),.75f);
        float localX=(left?1f:-1f)*((slimArm?.5f:1f)-.38f);
        renderSkin(player,renderer,left,view,localX,gripY,buffers,light);
    }

    private static void drawArm(AbstractClientPlayer player, PlayerRenderer renderer, boolean slimArm, boolean left,
                                Vector3f palm, MultiBufferSource buffers, int light,boolean bowHands) {
        // In a bow sight picture only the forearm enters the bottom edge. Keep the skin end
        // at the actual riser or string and point the other end towards the near elbow.
        var origin=bowHands?new Vector3f(left?-.52f:.52f,-.64f,-.35f):shoulder(left);
        var reach = new Vector3f(palm).sub(origin);
        float distance = reach.length();
        if (distance < .02f) return;
        // Local +Y runs from the shoulder to the skin's hand. Its last two pixels
        // extend past the grip centre so the hilt enters and exits the closed fist.
        var view = new PoseStack();
        view.translate(palm.x, palm.y, palm.z);
        view.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), reach.div(distance)));
        float handWidth = bowHands?.70f:.85f;
        view.scale(handWidth, Math.max(.85f, distance * 1.6f), handWidth);
        float localX = (left ? 1 : -1) * (slimArm ? .5f : 1f);
        renderSkin(player,renderer,left,view,localX,bowHands?9f:8f,buffers,light);
    }

    private static void renderSkin(AbstractClientPlayer player,PlayerRenderer renderer,boolean left,PoseStack view,
                                   float localX,float gripY,MultiBufferSource buffers,int light) {
        var arm = left ? renderer.getModel().leftArm : renderer.getModel().rightArm;
        var socket = arm.getInitialPose();
        view.translate(-(localX+socket.x)/16f,-(gripY+socket.y)/16f,-socket.z/16f);
        // The live player renderer supplies skin, sleeve and appearance-mod layers.
        // In this pass its arm is in local space; the combat pose is already in the grip.
        boolean previous = rendering;
        rendering = true;
        try {
            if (left) renderer.renderLeftHand(view, buffers, light, player);
            else renderer.renderRightHand(view, buffers, light, player);
        } finally {
            rendering = previous;
        }
    }
}
