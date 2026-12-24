package com.tnc.tnc.world.ink.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.world.ink.*;
import java.util.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.world.ink.client.InkCraneRitualVisuals.*;
import static com.tnc.tnc.world.ink.InkDragonCombatRules.BODY_SCALE;

final class InkDragonFilaments {
    final InkDragonSpine spine=new InkDragonSpine();
    private final Deque<Vec3> wake=new ArrayDeque<>();
    private long sampled=-1;
    private static Vec3 vertex(InkDragonRig bones,InkDragonBufferedMesh.Batch batch,int i){
        var v=batch.mesh().xyz();
        var p=new org.joml.Vector3f(v[i*3],v[i*3+1],v[i*3+2]);
        if(batch.skin()!=null)bones.skin(batch.skin()[i]).transformPosition(p);
        return new Vec3(p.x,p.y,p.z);
    }
    static double distance(InkDragonRig bones,Vec3 eye,InkDragonBufferedMesh.Batch mesh){
        double min=Double.MAX_VALUE;
        int stride=Math.max(1,mesh.mesh().vertices()/80);
        for(int i=0;i<mesh.mesh().vertices();i+=stride)min=Math.min(min,eye.distanceToSqr(vertex(bones,mesh,i)));
        return Math.sqrt(min)*BODY_SCALE;
    }
    void render(InkCelestialDragonEntity dragon,InkDragonRig bones,PoseStack pose,MultiBufferSource buffers,
                float age,float yaw,double distance,boolean shaderPack,InkDragonBufferedMesh.Batch trunk,InkDragonMeshData.Group brush){
        var ink=buffers.getBuffer(InkPaintingRenderTypes.INK);
        // Several folds occupy the same longitudinal station. Sample real scale edges
        // instead of guessing a single radius around a horizontal spine.
        int step=Math.max(1,(int)(trunk.mesh().quads()*InkDragonRenderBudget.filamentStep(distance,shaderPack)/118));
        var corners=trunk.mesh().corners();
        for(int j=0;j<trunk.mesh().quads();j+=step){
            double glint=Math.pow(.5+.5*Math.cos(j*.037-age*.102),6);
            if(glint<.12)continue;
            Vec3 p=vertex(bones,trunk,corners[4*j]),q=vertex(bones,trunk,corners[4*j+1]);
            Vec3 across=vertex(bones,trunk,corners[4*j+2]).subtract(p);
            Vec3 off=q.subtract(p).cross(across).normalize().scale(.025);
            Vec3 width=across.normalize().scale(.034+.042*glint);
            p=p.add(off);q=q.add(off);
            quad(ink,pose.last(),p,p.add(width),q.add(width.scale(.32)),q,.97F,(float)(.77*glint));
        }
        if(dragon.inkMove()==4||dragon.inkMove()==5){wake.clear();return;}
        var root=bones.skin(bones.count()-5).transformPosition(brush.x(),brush.y(),brush.z(),new org.joml.Vector3f());
        Vec3 tail=new Vec3(root.x,root.y,root.z);
        float turn=(float)Math.toRadians(90-yaw);
        Vec3 pivot=dragon.position().add(0,(1+Math.sin(age*.025)*.16)*BODY_SCALE,0);
        Vec3 end=tail.yRot(turn).scale(BODY_SCALE).add(pivot);
        long now=dragon.level().getGameTime();
        if(now!=sampled){
            if(now-sampled>8||!wake.isEmpty()&&wake.peekFirst().distanceToSqr(end)>72*72)wake.clear();
            wake.addFirst(end);sampled=now;
            while(wake.size()>InkDragonRenderBudget.wakeLimit(shaderPack))wake.removeLast();
        }
        var out=buffers.getBuffer(InkPaintingRenderTypes.DRY);
        int j=0;Vec3 prev=tail;
        for(Vec3 sample:wake){
            double f=1-j++/(double)InkDragonRenderBudget.wakeLimit(shaderPack);
            Vec3 p=sample.subtract(pivot).scale(1./BODY_SCALE).yRot(-turn).add(0,(1-f)*.75,0);
            stroke(out,pose.last(),prev,p,.66*f,.02F,(float)(f*.43));
            stroke(out,pose.last(),prev,p,.19*f,.005F,(float)(f*.88));
            prev=p;
        }
    }
}
