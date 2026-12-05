package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorAnimation;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import java.lang.ref.WeakReference;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Crossfade two running hand clips in camera space, including the heavy-weapon lean. */
final class WarriorViewTransition {
    private static final WarriorViewTransition LEFT=new WarriorViewTransition(), RIGHT=new WarriorViewTransition();
    static WarriorViewTransition hand(boolean left) { return left?LEFT:RIGHT; }

    private record Playing(WarriorAnimationClient.Active action, WarriorComboAnimations.Clip clip, boolean chained) {
        void sample(WarriorWeaponFamily family, boolean left, boolean partner, int entityId, WarriorSwordView.Blade blade, float partial,
                    Vector3f grip, Quaternionf rotation) {
            float raw=action.progress(partial), weight=action.weight(partial);
            boolean eventClock=clip.moves("viewEventClock");
            float phase=eventClock?raw:WarriorHeavyMotion.progress(action.animation(),family,action.hold(),raw);
            boolean giant=clip.moves("viewGiantGrip") && WarriorHammerGrowthRenderer.giantHand(entityId);
            float seconds=phase*clip.lengthSeconds();
            float scale=eventClock?WarriorChargeVisual.scale(entityId,partial):0;
            if(clip.moves("viewGrowth") && (!clip.moves("viewGiantGrip") || giant))
                scale=clip.rotation("viewGrowth",seconds)[0];
            float reach=1+.65f*(WarriorHammerGrowthRenderer.handScale(Math.max(1,scale))-1);
            WarriorSwordView.applyTrack(clip,seconds,left,partner,giant,blade,reach,weight,chained && raw<.5f,grip,rotation);
            if(!eventClock && WarriorHeavyMotion.applies(action.animation(),family,action.hold())) {
                float load=WarriorHeavyMotion.brace(raw)*weight;
                grip.add(0,-load*.55f,-Math.max(0,load)*.30f);
            }
        }
        boolean matches(WarriorAnimationClient.Active other) {
            return action.startTick()==other.startTick() && action.animation()==other.animation()
                    && action.hold()==other.hold() && action.slot()==other.slot();
        }
    }

    private WeakReference<LivingEntity> owner=new WeakReference<>(null);
    private ResourceLocation weapon;
    private Playing current, outgoing;
    private double lastTime, start, duration;
    private final Vector3f actualGrip=new Vector3f(), baseGrip=new Vector3f(), correction=new Vector3f();
    private final Quaternionf actualTurn=new Quaternionf(), baseTurn=new Quaternionf(), turnCorrection=new Quaternionf();
    private final Quaternionf difference=new Quaternionf(), lastDifference=new Quaternionf();
    private boolean initialDifference;

    void clear() { current=null; outgoing=null; }

    void sample(LivingEntity entity, ResourceLocation item, WarriorWeaponFamily family, boolean left,
                WarriorAnimationClient.Active action, WarriorComboAnimations.Clip clip,
                WarriorSwordView.Blade blade, float partial, Vector3f grip, Quaternionf rotation) {
        double now=WarriorAnimationClient.clock()+partial;
        if(owner.get()!=entity || !item.equals(weapon) || now<lastTime || now-lastTime>2) {
            clear();
            if(owner.get()!=entity) owner=new WeakReference<>(entity);
            weapon=item;
        }
        if(current==null || !current.matches(action) || current.clip()!=clip) {
            outgoing=now-action.startTick()<3?current:null;
            current=new Playing(action,clip,outgoing!=null);
            if(outgoing!=null) {
                // If interrupted during another crossfade, retain its visible offset.
                correction.set(actualGrip).sub(baseGrip);
                turnCorrection.set(baseTurn).conjugate().premul(actualTurn);
                start=now;
                duration=clip.moves("viewImmediate")?.9:action.animation()==WarriorAnimation.SLASH_HORIZONTAL
                        ? Mth.clamp(2.5-(now-action.startTick()),.4,2.2) : action.slot()<0?3:3.5;
                initialDifference=true;
            }
        }
        lastTime=now;
        boolean partner=left!=(entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT);
        current.sample(family,left,partner,entity.getId(),blade,partial,grip,rotation);
        baseGrip.set(grip);
        baseTurn.set(rotation);
        if(outgoing!=null && now-start<duration) {
            outgoing.sample(family,left,partner,entity.getId(),blade,partial,actualGrip,actualTurn);
            actualGrip.add(correction);
            actualTurn.premul(turnCorrection);
            float u=(float)(.5-.5*Math.cos(Math.PI*(now-start)/duration));
            actualGrip.lerp(grip,u,grip);
            mixTurn(actualTurn,rotation,u);
        } else outgoing=null;
        actualGrip.set(grip);
        actualTurn.set(rotation);
    }

    private void mixTurn(Quaternionf from, Quaternionf to, float u) {
        // Two live strokes can pass 180 degrees apart during their overlap.
        // Keep the same arc as the preceding frame instead of reversing the wrist.
        difference.set(from).conjugate().mul(to).normalize();
        if(initialDifference?difference.w<0:lastDifference.dot(difference)<0)
            difference.set(-difference.x,-difference.y,-difference.z,-difference.w);
        float sine=(float)Math.sqrt(difference.x*difference.x+difference.y*difference.y+difference.z*difference.z);
        if(sine<1e-6f) {
            to.set(from);
            if(difference.w<0 && !initialDifference) {
                float prev=(float)Math.sqrt(lastDifference.x*lastDifference.x+lastDifference.y*lastDifference.y
                        +lastDifference.z*lastDifference.z);
                if(prev>0)to.rotateAxis(u*2*Mth.PI,lastDifference.x/prev,lastDifference.y/prev,lastDifference.z/prev);
            }
            return;
        }
        initialDifference=false;
        lastDifference.set(difference);
        float angle=2*u*(float)Math.atan2(sine,difference.w);
        to.set(from).rotateAxis(angle,difference.x/sine,difference.y/sine,difference.z/sine);
    }
}
