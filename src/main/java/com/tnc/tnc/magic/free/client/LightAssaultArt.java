package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.free.ElementalIntent.Ability;
import com.tnc.tnc.magic.free.ElementalIntent.Intent;
import com.tnc.tnc.magic.free.ElementalNetwork.Visual;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.magic.free.ElementalNetwork.*;

final class LightAssaultArt {
    private static final int BRASS=0xb27b38, PEARL=0xfff5cf, BLUE=0x8edbef, ROSE=0xeaa2ac;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final double time;

    private LightAssaultArt(PoseStack pose, MultiBufferSource buffers,double time){
        this.pose=pose;this.buffers=buffers;this.time=time;
    }
    static boolean draw(PoseStack pose,MultiBufferSource b,Visual v,Intent intent,double age,double now,double since){
        Ability a=intent.ability();
        switch(a){
            case LIGHT_BALL,LIGHT_BLADE,LASER,PRISM,FOCUS_LIGHT,FLASH,EXORCISE,SUN_MARK,REVEAL,DAYLIGHT -> {}
            default -> {return false;}
        }
        var art=new LightAssaultArt(pose,b,now);
        pose.pushPose();
        if(v.phase()==ARC){
            double t=Math.max(0,Math.min(1,since/(a==Ability.LASER||a==Ability.PRISM?5.:12.)));
            if(t<1){
                if(a==Ability.SUN_MARK)art.star(.72,1-t,8);
                else art.ray(v.velocity(),intent.scale(),a,v.power()==255,1-t);
            }
        }else if(v.phase()==IMPACT){
            double t=Math.min(1,Math.max(0,since)/12);
            if(t<1) art.impact(a,t,intent.scale());
        }else if(v.phase()==FORM||v.phase()==ACTIVE||v.phase()==STATUS){
            boolean form=v.phase()==FORM;double q=form?Math.min(1,Math.max(.08,age/v.duration())):1;
            float s=(float)(q*intent.scale());pose.scale(s,s,s);
            art.body(a,v,form,age);
        }
        pose.popPose();
        return true;
    }
    private void body(Ability a,Visual v,boolean form,double age){
        switch(a){
            case LIGHT_BALL -> {
                mesh("radiant-ball",0,0,0,time*.06,.85);
                for(int j=0;j<3;j++){pose.pushPose();pose.mulPose(Axis.ZP.rotationDegrees(j*60));pose.mulPose(Axis.XP.rotationDegrees(61));ring(.64,.025,BRASS,1);pose.popPose();}
            }
            case LIGHT_BLADE -> {
                ElementalArt.orient(pose,v.velocity());pose.mulPose(Axis.ZP.rotationDegrees(-27));
                mesh("radiant-blade",0,0,0,0,1.5);
                for(int sign:new int[]{-1,1}){Vec3 edge=new Vec3(sign*1.25,.30,-.68);
                    stroke(Vec3.ZERO,edge,.09,BRASS,.95);stroke(new Vec3(0,.03,.08),edge,.046,PEARL,1);}
            }
            case LASER,PRISM,FOCUS_LIGHT -> {
                ElementalArt.orient(pose,v.velocity());
                if(a==Ability.PRISM){
                    double tick=form?17*age/Math.max(1,v.duration()):22+age;
                    LightAssembly.draw("prism",pose,buffers,tick);
                    LightAssembly.prismPorts(pose,tick);
                }
                else if(a==Ability.FOCUS_LIGHT){
                    double closure=form?Math.min(1,age/Math.max(1,v.duration())):Math.max(0,1-age/8.);
                    for(int j=0;j<4;j++){
                        pose.pushPose();
                        pose.mulPose(Axis.ZP.rotationDegrees(j*90));
                        pose.translate(.18*(1-closure),0,-.06);
                        pose.mulPose(Axis.ZP.rotationDegrees((float)(28*closure)));
                        mesh("focus-iris-leaf",0,0,0,0,1.15);
                        pose.popPose();
                    }
                }else{
                    pose.mulPose(Axis.ZP.rotationDegrees((float)(time*2.2%360)));
                    mesh("focus-shutters",0,0,0,0,.92);
                }
                int rings=a==Ability.FOCUS_LIGHT?3:1;
                for(int i=0;i<rings;i++){pose.translate(0,0,.23);ring(.54-i*.12,.032,BRASS,1);}
            }
            case FLASH -> {
                if(form || age<10){
                    double burst=form?.65:Math.max(0,1-age/10.);
                    billboard();
                    for(int j=0;j<3;j++){
                        pose.pushPose();
                        pose.mulPose(Axis.ZP.rotationDegrees((float)(j*60+age*(form?1.6:4))));
                        double length=burst*(form?.85:2.8);
                        stroke(new Vec3(-length,0,0),new Vec3(length,0,0),.075*burst,BRASS,.86);
                        stroke(new Vec3(-length*.86,0,.022),new Vec3(length*.86,0,.022),.032*burst,PEARL,1);
                        pose.popPose();
                    }
                    ring((form?.42:.62)+.75*(1-burst),.043,ROSE,burst);
                }
            }
            case EXORCISE -> {
                pose.translate(0,form?0:-.55,0);
                double radius=form?.82:Math.min(5,.8+age*.53);
                for(int j=0;j<8;j++){
                    double angle=j*Math.PI/4;
                    pose.pushPose();pose.mulPose(Axis.YP.rotation((float)angle));
                    Vec3 heel=new Vec3(0,0,radius*.89);
                    double h=form?.45:Math.max(.02,1-age/18.)*1.35;
                    stroke(heel,heel.add(-.13,h*.74,.17),.072,BRASS,.93);
                    stroke(heel.add(-.13,h*.74,.17),heel.add(0,h,.28),.055,PEARL,.92);
                    stroke(heel.add(0,0,-.35),heel.add(.24,.04,0),.038,BRASS,.85);
                    pose.popPose();
                }
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                ring(radius,.065,BRASS,.95);ring(radius*.85,.033,PEARL,.86);
            }
            case REVEAL -> {
                pose.translate(0,.16,0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                double stage=(age%20)/20;
                double radius=form?.86:Math.max(.18,12*stage);
                ring(radius,.066,BRASS,.91);ring(radius*.95,.035,PEARL,.91);
                for(int j=0;j<12;j++){
                    double angle=j*Math.PI/6;
                    Vec3 point=new Vec3(Math.cos(angle)*radius,Math.sin(angle)*radius,0);
                    stroke(point.scale(.94),point.add(0,0,.52),.054,PEARL,.81);
                }
            }
            case SUN_MARK -> {
                mesh("sun-brand",0,.52,0,time*.03,.86);
                billboard();star(.44,.8,6);
                if(v.phase()==STATUS){
                    for(int j=0;j<Math.min(3,v.power());j++){
                        double angle=j*Math.PI*2/3+Math.PI/2;
                        Vec3 tip=new Vec3(.55*Math.cos(angle),.55*Math.sin(angle),.06);
                        stroke(tip.scale(.72),tip,.078,BRASS,1);
                    }
                }
            }
            case DAYLIGHT -> {
                mesh("daylight-lantern",0,0,0,time*.033,1.45);
                pose.pushPose();pose.mulPose(Axis.XP.rotationDegrees(-90));ring(.88,.042,BRASS,.9);pose.popPose();
                billboard();star(1.10,.84,8);
            }
            default -> {}
        }
    }
    private void billboard(){
        pose.mulPose(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
    }
    private void impact(Ability a,double t,double scale){
        pose.scale((float)scale,(float)scale,(float)scale);
        if(a==Ability.LIGHT_BLADE){
            pose.mulPose(Axis.ZP.rotationDegrees(-31));
            for(int i=-1;i<=1;i++){
                Vec3 start=new Vec3(-.78+t*.65,.15*i,t*.18);
                stroke(start,start.add(1.5*(1-t),.36,.13),.046*(1-t),i==0?PEARL:BRASS,1-t);
            }
        }else if(a==Ability.EXORCISE){
            for(int j=0;j<6;j++){
                double angle=j*Math.PI/3;
                Vec3 heel=new Vec3(.48*Math.cos(angle),-.73,.48*Math.sin(angle));
                stroke(heel,heel.add(.23*Math.cos(angle),1.5*t,.23*Math.sin(angle)),.06*(1-t),PEARL,1-t);
            }
        }else if(a==Ability.REVEAL){
            billboard();
            pose.translate(0,.31+t*.32,0);
            ring(.40-.20*t,.050,BRASS,1-t);
            stroke(new Vec3(0,-.52,0),new Vec3(0,-.22,0),.039,PEARL,1-t);
        }else{
            billboard();
            star(.21+Math.sin(Math.PI*t)*.76,1-t,a==Ability.FLASH?10:6);
        }
    }
    private void ray(Vec3 delta,double scale,Ability a,boolean branch,double alpha){
        double length=delta.length();if(length<.03)return;
        ElementalArt.orient(pose,delta);
        if(a==Ability.PRISM && !branch){
            // The central positive-Z exit is invariant under the lens' axial rotation.
            double tip=Math.min(.53*scale,length);
            pose.translate(0,0,tip);
            length-=tip;
            if(length<.02)return;
        }
        double r=(a==Ability.FOCUS_LIGHT?.22:branch?.083:.14)*scale;
        // Faceted outer lens with separate colored margins and a straight ivory core.
        if(branch){
            ring(r*3.4,.032,BRASS,alpha);
            stroke(new Vec3(-r*2,0,0),new Vec3(0,r*2,0),.040,BLUE,alpha);
        }
        // Keep colored fringes outside the luminous cylinder. A full depth-writing sleeve
        // covers its own core under Complementary, turning the beam into a flat brown rod.
        var eye=new org.joml.Matrix4f(pose.last().pose()).invert().getTranslation(new org.joml.Vector3f());
        double transverse=Math.hypot(eye.x,eye.y);
        double sx=transverse>.001?-eye.y/transverse:1,sy=transverse>.001?eye.x/transverse:0;
        double core=r*.55;
        fringe(length,sx,sy,-r,-core,branch?0xb98fbb:0xd19b50,.84*alpha);
        fringe(length,sx,sy,core,r,branch?0x639eaf:0x86aab3,.83*alpha);
        tube(length,core,Math.min(1,.15+alpha*.83));
        pose.translate(0,0,length);ring(r*2.1,.025,BRASS,alpha);
        star(r*2.75,alpha,4);
    }
    private static final net.minecraft.client.renderer.RenderType OPTIC=WaterEffectPass.create(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/eclipse/white.png"));
    private static final net.minecraft.client.renderer.RenderType SPECTRUM=net.minecraft.client.renderer.RenderType.entityTranslucent(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/eclipse/white.png"));
    private void fringe(double length,double x,double y,double left,double right,int tint,double alpha){
        VertexConsumer out=buffers.getBuffer(SPECTRUM);
        vertex(out,x*left,y*left,0,tint,alpha);vertex(out,x*right,y*right,0,tint,alpha);
        vertex(out,x*right,y*right,length,tint,alpha);vertex(out,x*left,y*left,length,tint,alpha);
    }
    private void tube(double length,double radius,double alpha){
        VertexConsumer out=buffers.getBuffer(OPTIC);
        for(int face=0;face<12;face++){
            double a=face*Math.PI/6,b=(face+1)*Math.PI/6;
            int color=face%4==0?0xffe1a6:PEARL;
            double x=radius*Math.cos(a),y=radius*Math.sin(a),u=radius*Math.cos(b),v=radius*Math.sin(b);
            vertex(out,x,y,0,color,alpha);vertex(out,u,v,0,color,alpha);
            vertex(out,u,v,length,color,alpha);vertex(out,x,y,length,color,alpha);
        }
    }
    private void vertex(VertexConsumer out,double x,double y,double z,int c,double alpha){
        out.vertex(pose.last().pose(),(float)x,(float)y,(float)z).color(c>>16&255,c>>8&255,c&255,(int)(255*alpha))
                .uv(.5f,.5f).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).normal(pose.last().normal(),0,1,0).endVertex();
    }
    private void star(double radius,double alpha,int points){
        for(int j=0;j<points;j++){
            double a=j*2*Math.PI/points+time*.018;double size=radius*(j%2==0?1:.57);
            Vec3 ray=new Vec3(Math.cos(a)*size,Math.sin(a)*size,.12*size*Math.cos(a*2));
            stroke(ray.scale(.18),ray,.05,BRASS,alpha);stroke(ray.scale(.24),ray,.024,PEARL,alpha);
        }
    }
    private void ring(double radius,double width,int color,double alpha){
        for(int j=0;j<24;j++){
            double a=j*Math.PI/12,b=(j+1)*Math.PI/12;
            stroke(new Vec3(radius*Math.cos(a),radius*Math.sin(a),0),new Vec3(radius*Math.cos(b),radius*Math.sin(b),0),width,color,alpha);
        }
    }
    private void stroke(Vec3 a,Vec3 b,double width,int color,double alpha){
        ElementalVisuals.line(pose,a,b,width,(color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,alpha);
    }
    private void mesh(String key,double x,double y,double z,double yaw,double s){
        ElementalArt.piece(pose,buffers,"light/"+key,x,y,z,yaw,s,time);
    }
}
