package com.tnc.tnc.warrior.client;

import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Continue from the pose actually drawn when a second input arrives mid-stroke. */
final class WarriorHandoff {
    private static final WeakHashMap<LivingEntity, Channels> PLAYERS = new WeakHashMap<>();
    private static final class Channels {
        final Track body = new Track(18), turn = new Track(1), step = new Track(3);
        final Joint leftBlade = new Joint(), rightBlade = new Joint();
        final Joint leftView = new Joint(), rightView = new Joint();
    }
    private static class Transition {
        WarriorAnimationClient.Active previous;
        double lastTime = Double.NEGATIVE_INFINITY, transitionStart = Double.NEGATIVE_INFINITY;
        boolean advance(WarriorAnimationClient.Active active, double now) {
            boolean changed=previous==null || previous.startTick()!=active.startTick()
                    || previous.animation()!=active.animation() || previous.hold()!=active.hold() || previous.slot()!=active.slot();
            if (changed) {
                transitionStart = now >= lastTime && now-lastTime <= 2 && now-active.startTick() < 3
                        ? now : Double.NEGATIVE_INFINITY;
                previous=active;
            }
            lastTime=now;
            return changed;
        }
        float progress(double now) {
            float u=(float)Math.max(0,Math.min(1,(now-transitionStart)/2.5));
            return u*u*(3-2*u);
        }
    }
    static final class Track extends Transition {
        final float[] last, start;
        Track(int count) { last = new float[count]; start = new float[count]; }
        void sample(WarriorAnimationClient.Active active, double now, float[] target, int anglesFrom, float period) {
            sample(active,now,target,anglesFrom,period,target.length);
        }
        void sample(WarriorAnimationClient.Active active,double now,float[] target,int anglesFrom,float period,int blendCount) {
            if (advance(active,now)) System.arraycopy(last,0,start,0,last.length);
            float u=progress(now);
            for(int i=0;i<target.length;i++) {
                if(u<1 && i<blendCount) {
                    float delta=target[i]-start[i];
                    if(i>=anglesFrom) delta-=period*Math.round(delta/period);
                    target[i]=start[i]+u*delta;
                }
                last[i]=target[i];
            }
        }
    }
    private static final class Joint extends Transition {
        ResourceLocation weapon;
        final Quaternionf lastRotation=new Quaternionf(),startRotation=new Quaternionf();
        final Vector3f lastHilt=new Vector3f(),startHilt=new Vector3f();
        void sample(ResourceLocation item,WarriorAnimationClient.Active active,double now,Vector3f hilt,Quaternionf rotation) {
            if (!item.equals(weapon)) {
                previous=null;
                lastTime=transitionStart=Double.NEGATIVE_INFINITY;
                weapon=item;
            }
            if (advance(active,now)) {
                startRotation.set(lastRotation);
                startHilt.set(lastHilt);
            }
            float u=progress(now);
            if (u<1) {
                startRotation.slerp(rotation,u,rotation);
                startHilt.lerp(hilt,u,hilt);
            }
            lastRotation.set(rotation);
            lastHilt.set(hilt);
        }
    }
    private static Channels channels(LivingEntity player) {
        return PLAYERS.computeIfAbsent(player, unused -> new Channels());
    }
    private static double time() {
        return WarriorAnimationClient.clock()+Minecraft.getInstance().getFrameTime();
    }
    static void blade(Player player,boolean left,ResourceLocation item,WarriorAnimationClient.Active active,Vector3f hilt,Quaternionf rotation) {
        Channels channels=channels(player);
        (left?channels.leftBlade:channels.rightBlade).sample(item,active,time(),hilt,rotation);
    }
    static void step(Player player,WarriorAnimationClient.Active active,float[] offset,float weight) {
        for(int i=0;i<3;i++)offset[i]*=weight;
        channels(player).step.sample(active,time(),offset,3,360);
    }
    static void body(Player player,HumanoidModel<?> model,WarriorAnimationClient.Active active) {
        ModelPart[] parts={model.rightArm,model.leftArm,model.head,model.body,model.rightLeg,model.leftLeg};
        float[] xyz=new float[18];
        int i=0;
        for(var part:parts){xyz[i++]=part.xRot;xyz[i++]=part.yRot;xyz[i++]=part.zRot;}
        // The seat owns body yaw/roll and both legs. Remember the actual seated pose for dismount.
        int blendCount=player.isPassenger()?10:xyz.length;
        channels(player).body.sample(active,time(),xyz,0,(float)(2*Math.PI),blendCount);
        i=0;
        for(var part:parts){part.xRot=xyz[i++];part.yRot=xyz[i++];part.zRot=xyz[i++];}
    }
    static float turn(Player player,float angle) {
        var active=WarriorAnimationClient.active(player.getId());
        if(active==null)return angle;
        float[] out={angle};
        channels(player).turn.sample(active,time(),out,0,360);
        return out[0];
    }
    static void view(LivingEntity player,boolean left,ResourceLocation item,WarriorAnimationClient.Active active,
            Vector3f hilt,Quaternionf rotation) {
        Channels channels=channels(player);
        (left?channels.leftView:channels.rightView).sample(item,active,time(),hilt,rotation);
    }
}
