package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.*;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Use the stone spell atlas and a shared release clock. Coordinates are local to the cast or hit. */
final class StoneResonance {
    private static RenderType texture(String name){
        return WaterEffectPass.create(ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/"+name+".png"));
    }
    private static final RenderType SEAL=texture("magic_circle"),SUN=texture("light_circle"),
            VOID=texture("dark_circle"),STORM=texture("thunder_seal_circle");
    private static final float[] AQUA={.27f,.84f,1},WHITE={1,.96f,.83f};
    static Vec3 side(PoseStack pose,Vec3 delta,double width){
        // In local coordinates, the eye lies at inverse(model) * (0,0,0).
        var m=pose.last().pose();
        double x=m.m30(),y=m.m31(),z=m.m32();
        var axis=new Vec3(x*m.m00()+y*m.m01()+z*m.m02(),x*m.m10()+y*m.m11()+z*m.m12(),x*m.m20()+y*m.m21()+z*m.m22());
        Vec3 r=delta.cross(axis).normalize();
        if(r.lengthSqr()<.001)r=delta.cross(Math.abs(delta.y)>.95*delta.length()?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        return r.scale(width);
    }
    static void show(PoseStack pose,MultiBufferSource buffers,ElementalNetwork.Visual v,ElementalIntent.Intent cast,double age){
        boolean hit=v.phase()==ElementalNetwork.IMPACT;
        if(!hit&&v.phase()!=ElementalNetwork.FORM)return;
        var ability=cast.ability();var e=ability.element();
        boolean forward=ability.target==ElementalIntent.Target.PROJECTILE;
        pose.pushPose();
        if(forward&&v.velocity().lengthSqr()>.001)ElementalArt.orient(pose,v.velocity());
        else pose.mulPose(Axis.XP.rotationDegrees(-90));
        if(hit)burst(pose,buffers,e,age,Math.min(2,cast.scale()),cast.has(ElementalIntent.SHOCK));
        else if(v.duration()>0){
            double q=Math.min(1,age/v.duration());
            double radius=(forward?.62:.93)*Math.sqrt(cast.scale());
            seal(pose,buffers,e,q,radius,forward?-.32:.055,cast.chantPower());
        }
        pose.popPose();
    }
    static void seal(PoseStack p,MultiBufferSource b,Element e,double t,double radius,double depth,int power){
        double u=Math.min(1,t*3.4),open=u*u*(3-2*u);
        if(open<.02)return;
        float r=(float)(radius*open*(1-.14*Math.pow(t,6)));
        var c=e==Element.WATER?AQUA:ElementalArt.color(e);
        RenderType type=switch(e){case DARK->VOID;case LIGHT->SUN;case LIGHTNING->STORM;default->SEAL;};
        p.pushPose();p.translate(0,0,depth);
        p.mulPose(Axis.ZP.rotation((float)((e==Element.DARK?-1:1)*(1.8*open+.35*t))));
        var out=b.getBuffer(type);
        for(int i=0;i<4;i++){
            int x=i==0||i==3?0:1,y=i<2?0:1;
            out.vertex(p.last().pose(),(2*x-1)*r,(2*y-1)*r,0).color(c[0],c[1],c[2],(float)(open*(.45+.38*t)))
                    .uv(x,y).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                    .uv2(LightTexture.FULL_BRIGHT).normal(p.last().normal(),0,0,1).endVertex();
        }
        // Stones set into the outer band turn on independent hinges during the last third.
        int pieces=switch(e){case WATER,WIND->3;case EARTH,LIGHT->4;case LIGHTNING->5;default->3;};
        double close=Math.pow(t,4);
        if(open>.12)for(int i=0;i<pieces;i++){
            p.pushPose();
            p.mulPose(Axis.ZP.rotation((float)(i*2*Math.PI/pieces+(e==Element.WIND?2.8*t:-.48*t))));
            p.translate(r*(1.11-.14*close),0,r*(.055+.18*close));
            p.mulPose(Axis.YP.rotation((float)((1-open)*1.48-close*.68)));
            p.mulPose(Axis.XP.rotation((float)(e==Element.EARTH?.28:e==Element.DARK?-.64*t:.4*t)));
            float a=(float)(Math.min(1.36,r)*(.74+.18*close));
            p.scale(a,a,a);
            ElementalMeshes.draw(p,b,e.id()+"/echo-crest",1,t*20);
            p.popPose();
        }
        for(int i=0;i<power;i++){
            double a=i*Math.PI*2/power-t*3;
            Vec3 tip=radial(a,r*1.24,0),root=radial(a,r*.94,0);
            for(int s:new int[]{-1,1}){
                Vec3 corner=radial(a+s*.064,r*1.06,0);
                ElementalArt.line(p,root,corner,.012,WHITE,open);
                ElementalArt.line(p,corner,tip,.018,WHITE,open);
            }
        }
        p.popPose();
    }
    private static Vec3 radial(double a,double r,double z){return new Vec3(Math.cos(a)*r,Math.sin(a)*r,z);}
    static void burst(PoseStack p,MultiBufferSource waterBuffer,Element e,double age,double scale,boolean shock){
        if(age<0||age>=10)return;
        double t=age/10,fade=(1-t)*(1-t),reach=scale*(shock?1.6:1);
        float[] c=e==Element.WATER?AQUA:ElementalArt.color(e);
        int count=switch(e){case WIND->3;case EARTH->6;case LIGHT->8;case LIGHTNING->5;default->9;};
        for(int i=0;i<count;i++){
            double a=2*Math.PI*i/count+.24,r=reach*(.85+.23*Math.sin(i*13));
            Vec3 prior=null;
            for(int k=0;k<=6;k++){
                double q=Math.max(0,1-fade-.055*(6-k)),h=k/6.;
                Vec3 at=switch(e){
                    case WIND->radial(a+q*2.7,r*(.4+q),-.5*q);
                    case FIRE->radial(a+.3*Math.sin(q*5+i),r*q,-r*q*q).add(0,.75*q,0);
                    case EARTH->radial(a,r*q,.85*r*q-1.65*q*q);
                    case WATER->radial(a+.2*q,r*q,.9*Math.sin(q*Math.PI)-.22*q);
                    case LIGHTNING->radial(a+(k%2==0?.12:-.12),r*q*1.4,-.18*Math.sin(k+i));
                    case LIGHT->radial(a,r*q*(i%2==0?1.65:.79),0);
                    case DARK->radial(a-1.8*q,r*(1-q),.42*q);
                    default->radial(a,r*q,0);
                };
                if(prior!=null&&prior.distanceToSqr(at)>.00001){
                    double w=(e==Element.EARTH?.095:.042)*scale*Math.sin(.16+h*2.83);
                    if(e==Element.WATER) WaterCastVisuals.line(p,waterBuffer,prior,at,w,fade*.85,c[0],c[1],c[2]);
                    else ElementalArt.line(p,prior,at,w,c,fade*.85);
                    if(e==Element.LIGHTNING||e==Element.LIGHT)ElementalArt.line(p,prior,at,w*.4,WHITE,fade);
                }
                prior=at;
            }
        }
    }
}
