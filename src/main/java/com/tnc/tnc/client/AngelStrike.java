package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.light.TNFightingAngelEntity;
import com.tnc.tnc.magic.StoneScene;
import com.tnc.tnc.magic.water.WaterSpellRules;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static com.tnc.tnc.client.WaterGeometry.*;
import static java.lang.Math.*;

/** One animated mesh per attack. The launch and strike share the server's original hit tick. */
final class AngelStrike {
    private static final Vec3 UP=new Vec3(0,1,0);
    private static final Vec3 X=new Vec3(1,0,0);
    private static final Vec3 Z=new Vec3(0,0,1);

    static void draw(PoseStack stack, MultiBufferSource buffers, StoneScene fx, Entity entity,
                     Vec3 origin, Vec3 camera, double age, float partial){
        if(camera.distanceToSqr(origin)>64*64)return;
        Matrix4f m=stack.last().pose();
        Vec3 eye=camera.subtract(origin);
        double t=age/fx.duration();
        var out=buffers.getBuffer(WaterRenderTypes.geometry());
        if(fx.key().equals("angel_hit")){
            bloom(out,m,Vec3.ZERO,t,fx.tier()==4?1.25:.95,visibility(eye.length()));
            return;
        }
        if(!(entity instanceof TNFightingAngelEntity angel))return;
        Vec3 hit=fx.point().subtract(origin);
        if(fx.key().equals("angel_cut")){
            float a=visibility(eye.distanceTo(hit));
            cut(out,m,angel,hit,t,a);
            bloom(out,m,hit,t,angel.tier()==5?1.55:.72,a);
            return;
        }
        Entity target=entity.level().getEntity(fx.tier());
        if(target!=null){
            if(!target.isAlive())return;
            hit=target.getPosition(partial).subtract(origin).add(0,target.getBbHeight()*.5,0);
        }
        boolean falling=angel.tier()==4;
        // Each member of the choir occupies its own spoke, even during a shared volley.
        Vec3 start=falling?hit.add(StoneArt.polar(angel.getId()*2.4,1.4,4.4))
                          :new Vec3(0,angel.scale()*1.84,0);
        Vec3 ray=hit.subtract(start);
        double length=ray.length();
        if(length<.25||length>22)return;
        Vec3 dir=ray.scale(1/length);
        float a=visibility(sqrt(WaterSpellRules.segmentDistanceSquared(eye,start,dir,length)));
        if(a<=0)return;
        double charge=min(1,t/.41),travel=pow(max(0,(t-.41)/.59),1.6);
        var basis=rolledBasis(dir,t*.8);
        Vec3 right=basis[0],up=basis[1];
        Vec3 center=start.add(dir.scale(min(.72,length*.2)));
        double radius=(falling?.78:.57)*sin(charge*PI*.5)*(1-.65*travel);
        float light=(float)(a*charge*(1-travel));
        ringColor(out,m,center,dir,radius,.026,1,.67f,.17f,light,28);
        ringColor(out,m,center,dir,radius*.81,.014,1,.96f,.68f,light,24);
        for(int i=0;i<8;i++){
            double angle=i*PI/4;
            Vec3 axis=radial(right,up,angle,1);
            Vec3 side=radial(right,up,angle+PI/2,radius*.075);
            Vec3 p=center.add(axis.scale(radius));
            quad(out,m,p.subtract(side),p.add(axis.scale(radius*(i%2==0?.51:.23))),
                p.add(side),p.subtract(axis.scale(radius*.15)),1,.89f,.48f,light);
        }
        Vec3 tip=center.lerp(hit,.06*charge+.94*travel);
        Vec3 tail=tip.subtract(dir.scale(min(1.42,length*.48)*charge));
        tube(out,m,tail,tip,.043,1,.98f,.84f,a,5);
        // Carved, tapered spearhead with a white ridge, gold quillons and trailing barbs.
        for(int i=0;i<4;i++){
            Vec3 side=radial(right,up,i*PI/2,charge);
            Vec3 edge=tip.subtract(dir.scale(.46)).add(side.scale(.15));
            Vec3 ridge=tip.subtract(dir.scale(.35)).add(side.scale(.052));
            quad(out,m,tip,edge,tail,ridge,1,.67f,.15f,a);
            quad(out,m,tip,ridge,tail,tail,1,1,.92f,a);
            for(int j=0;j<3;j++){
                Vec3 root=tail.add(dir.scale(.32-.13*j));
                Vec3 feather=root.add(side.scale(.31-.056*j)).subtract(dir.scale(.22));
                quad(out,m,root,feather,root.subtract(dir.scale(.18)),root.subtract(dir.scale(.09)),
                    1,.86f,.42f,a*.94f);
            }
        }
        if(travel>0)tube(out,m,center,tip,.029,1,.84f,.51f,a*.61f,4);
    }

    private static float visibility(double distance){
        return (float)max(0,min(1,(distance-.5)/1.6));
    }

    private static void cut(VertexConsumer out,Matrix4f m,TNFightingAngelEntity angel,Vec3 at,double t,float a){
        int tier=angel.tier();
        Vec3 dir=at.multiply(1,0,1).normalize();
        if(dir.lengthSqr()<.01)dir=Z;
        Vec3 side=dir.cross(UP);
        if(tier==2){
            // Guard impact: a shield-shaped advancing disc rather than a sword arc.
            Vec3 center=at.add(dir.scale(.75*t));
            ringColor(out,m,center,dir,.45+.86*t,.07,1,.72f,.25f,a*(float)(1-t),24);
            ringColor(out,m,center,dir,.39+.72*t,.027,1,.94f,.67f,a*(float)(1-t),24);
            return;
        }
        double radius=tier==5?2.9:1.18;
        for(int k=0;k<(tier==5?2:1);k++){
            double phase=(t-.14*k)/.86;
            if(phase<=0||phase>=1)continue;
            Vec3 across=side.scale(k==0?.84:-.84).add(0,.54,0);
            double start=max(0,(phase-.38)/.62),stop=min(1,.32+phase*1.8);
            Vec3 old=null,oldInner=null;
            for(int i=0;i<=24;i++){
                double u=i/24.,angle=(start+(stop-start)*u-.5)*2.58;
                Vec3 axis=radial(dir,across,angle,1);
                Vec3 edge=at.subtract(dir.scale(radius*.83)).add(axis.scale(radius));
                Vec3 inner=edge.subtract(axis.scale(radius*.19*sin(PI*u)));
                if(i>0){
                    float strength=(float)(a*(1-phase*phase));
                    vertex(out,m,old,1,.72f,.21f,strength);
                    vertex(out,m,edge,1,.8f,.34f,strength);
                    vertex(out,m,inner,1,.51f,.13f,0);
                    vertex(out,m,oldInner,1,.51f,.13f,0);
                    quad(out,m,old,edge,edge.lerp(inner,.18),old.lerp(oldInner,.18),1,1,.87f,strength);
                }
                old=edge;oldInner=inner;
            }
        }
    }

    private static void bloom(VertexConsumer out,Matrix4f m,Vec3 p,double t,double scale,float alpha){
        float fade=(float)(alpha*(1-t*t));
        double r=scale*(.26+.7*(1-pow(1-t,3)));
        ringColor(out,m,p,UP,r,.042,1,.8f,.32f,fade,24);
        for(int i=0;i<8;i++){
            double angle=i*PI/4;
            Vec3 axis=radial(X,Z,angle,1);
            Vec3 mid=p.add(axis.scale(r*.69)).add(0,r*(i%2==0?.52:.17),0);
            Vec3 side=radial(X,Z,angle+PI/2,.084*scale*(1-t));
            Vec3 tip=p.add(axis.scale(r)).add(0,r*(i%2==0?1:.4),0);
            quad(out,m,p.lerp(mid,t),mid.add(side),tip,mid.subtract(side),1,.94f,.66f,fade);
        }
    }
}
