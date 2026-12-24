package com.tnc.tnc.world.ink.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.world.ink.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.world.ink.client.InkCraneRitualVisuals.*;
import static com.tnc.tnc.world.ink.InkScrollRules.ease;

/** A small FIFO of immutable samples, not one particle entity per brush hair. */
final class InkTraces {
    private record Trace(Vec3 point,float heading,int phase,long born,int seed){}
    private static final Deque<Trace> traces=new ArrayDeque<>();
    private static final Map<LivingEntity,Long> written=new WeakHashMap<>();
    private static java.lang.ref.WeakReference<Object> scene=new java.lang.ref.WeakReference<>(null);
    static int budget(int n){
        var status=Minecraft.getInstance().options.particles().get();
        return status==ParticleStatus.MINIMAL?n/4:status==ParticleStatus.DECREASED?n*2/3:n;
    }
    static void sample(LivingEntity mob,int phase,int move,Vec3 point){
        if(!mob.level().dimension().equals(InkRealmTravel.INK_REALM)||InkShaderPass.shadow())return;
        if(scene.get()!=mob.level()){scene=new java.lang.ref.WeakReference<>(mob.level());traces.clear();written.clear();}
        if(move==0&&!mob.swinging)return;
        long now=mob.level().getGameTime();
        if(now-written.getOrDefault(mob,-200L)<(phase==3?9:12))return;
        written.put(mob,now);
        if(traces.size()>=24)traces.removeFirst();
        traces.addLast(new Trace(point,mob.getYRot(),phase,now,(int)(now/9)));
    }
    static void draw(PoseStack pose,MultiBufferSource buffers,Vec3 camera,double time,double floor){
        if(scene.get()!=Minecraft.getInstance().level)return;
        while(!traces.isEmpty()&&time-traces.peekFirst().born>104)traces.removeFirst();
        for(var trace:traces){
            double t=time-trace.born,d=trace.point.distanceToSqr(camera);
            if(t<0||d>170*170)continue;
            float fade=ease(t/6)*ease((104-t)/52);
            pose.pushPose();pose.translate(trace.point.x,floor,trace.point.z);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-trace.heading));
            int hairs=d>85*85?3:budget(14);
            if(trace.phase==3){
                InkWashVisuals.wash(pose,buffers,t,fade*.64F,2+8*ease(t/45));
                var out=buffers.getBuffer(InkPaintingRenderTypes.DRY);
                for(int j=0;j<hairs;j++){
                    double a=trace.seed+j*2.4+t*.012,r=3+j*.38;
                    Vec3 q=new Vec3(r*Math.cos(a),.02,r*Math.sin(a));
                    stroke(out,pose.last(),q,q.add(-q.z*.63,0,q.x*.63),.36,.04F,.48F*fade);
                }
            }else{
                var out=buffers.getBuffer(InkPaintingRenderTypes.DRY);
                for(int j=0;j<hairs;j++){
                    if(trace.phase==1){
                        double a=(j*.19-1.2)*(trace.seed%2==0?1:-1),r=7+(j%5)*.47;
                        Vec3 q=new Vec3(r*Math.sin(a),0,r*Math.cos(a));
                        stroke(out,pose.last(),q,q.add(4*Math.cos(a),0,-4*Math.sin(a)),.16+j%3*.13,
                                j%4==0?.96F:.07F,fade*.68F);
                    }else{
                        double x=(j%3-1)*1.36+(j/3)*.084;
                        stroke(out,pose.last(),new Vec3(x-2,0,-2+j%2),new Vec3(x+2,0,9-j%4),
                                j<3?.49:.092,j%5==4?.92F:.01F,fade*.82F);
                    }
                }
            }
            if(t<30){
                for(int j=0;j<hairs;j++){
                    double a=j*2.4+trace.seed,r=1+t*(trace.phase==2?.33:.2);
                    Vec3 v=new Vec3(r*Math.cos(a),.5+Math.sin(t*Math.PI/30)*(2+j%6),r*Math.sin(a));
                    InkWashVisuals.fleck(pose,buffers,v,trace.phase==1?.56:.31,j,t,trace.phase==1&&j%2==0?.96F:.02F,fade*ease((30-t)/10));
                }
            }
            pose.popPose();
        }
    }
}
