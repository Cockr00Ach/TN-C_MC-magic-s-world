package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.ElementalIntent.*;
import com.tnc.tnc.magic.free.ElementalNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/** World-space geometry. Beam endpoints and hit positions originate on the server. */
final class LightDarkSpellArt {
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final String element;
    private final double time;
    private final Ability ability;
    private LightDarkSpellArt(PoseStack pose, MultiBufferSource buffers, Ability ability, double time) {
        this.pose=pose;
        this.buffers=buffers;
        this.ability=ability;
        this.time=time;
        element=ability.element()==Element.LIGHT?"light":"dark";
    }
    private double motion(double clock){return SpellMotion.sample(element,ability.name(),clock);}
    private void mesh(String id,double x,double y,double z,double size,double yaw,double tilt){
        pose.pushPose();
        pose.translate(x,y,z);
        pose.mulPose(Axis.YP.rotationDegrees((float)yaw));
        pose.mulPose(Axis.XP.rotationDegrees((float)tilt));
        pose.scale((float)size,(float)size,(float)size);
        ElementalMeshes.draw(pose,buffers,element+"/"+id,1,time);
        pose.popPose();
    }
    private void radial(String id,int count,double radius,double y,double size,double phase,double tilt){
        for(int n=0;n<count;n++){
            double angle=phase+360.0*n/count;
            double rad=Math.toRadians(angle);
            mesh(id,Math.sin(rad)*radius,y,Math.cos(rad)*radius,size,angle,tilt);
        }
    }
    static boolean draw(PoseStack pose,MultiBufferSource buffers,ElementalNetwork.Visual p,Intent intent,
                        double age,double now,double since){
        Ability a=intent.ability();
        if(a.element()!=Element.LIGHT && a.element()!=Element.DARK)return false;
        int phase=p.phase();
        var art=new LightDarkSpellArt(pose,buffers,a,now);
        double q=Math.min(1,age/Math.max(1,p.duration()));
        if(phase==ElementalNetwork.FORM){
            var world=Minecraft.getInstance().level;
            var target=world==null||p.target()<0?null:world.getEntity(p.target());
            double half=target==null?.9:target.getBbHeight()*.5;
            double width=target==null?.4:Math.max(.25,target.getBbWidth()*.53);
            pose.pushPose();
            if(target!=null){
                pose.mulPose(Axis.YP.rotationDegrees(-target.getYRot()));
            }else{
                var dir=p.velocity().normalize();
                pose.mulPose(Axis.YP.rotation((float)Math.atan2(dir.x,dir.z)));
                if(a.target==Target.PROJECTILE||a.target==Target.CHANNEL)
                    pose.mulPose(Axis.XP.rotation((float)-Math.asin(Math.max(-1,Math.min(1,dir.y)))));
            }
            art.formation(q,half,width,intent.scale());
            pose.popPose();
            return true;
        }
        if(phase==ElementalNetwork.IMPACT){
            double t=Math.min(1,since/12);
            switch(a){
                case LIGHT_BALL -> art.radial("heal-petal",6,.32*t,0,.34*(1-t),0,art.motion(t));
                case DARK_BALL -> art.mesh("shadow-orb",0,0,0,art.motion(t),since*13,0);
                case LIGHT_BLADE,DARK_BLADE -> art.mesh(a==Ability.LIGHT_BLADE?"radiant-blade":"shadow-blade",0,0,0,.8*(1-t),since*8,25);
                default -> {return false;}
            }
            return true;
        }
        if(phase==ElementalNetwork.ARC && a==Ability.SACRIFICE){
            Vec3 point=p.velocity().scale(art.motion(Math.min(1,since/10)));
            double flight=Math.min(1,since/10);
            double wing=Math.sin(Math.PI*flight);
            art.mesh("soul-fragment",point.x,point.y+.3*wing,point.z,1.25,now*5,0);
            Vec3 trail=p.velocity().scale(Math.max(0,art.motion(Math.max(0,flight-.22))));
            ElementalVisuals.line(pose,trail,point,.075,.72f,.22f,.88f,.84);
            art.mesh("soul-fragment",trail.x,trail.y,trail.z,.65,now*3,30);
            return true;
        }
        if(phase!=ElementalNetwork.ACTIVE && phase!=ElementalNetwork.STATUS)return false;
        var level=Minecraft.getInstance().level;
        var target=level==null||p.target()<0?null:level.getEntity(p.target());
        double half=target==null?.9:target.getBbHeight()*.5;
        double width=target==null?.55:Math.max(.22,target.getBbWidth()*.55);
        double yaw=target==null?Math.toDegrees(Math.atan2(p.velocity().x,p.velocity().z)):-target.getYRot();
        double pulse=(now%20)/20, scale=intent.scale();
        if(phase==ElementalNetwork.STATUS){
            double remaining=Math.max(0,Math.min(1,(p.duration()-since)/Math.max(1,a.duration)));
            pose.pushPose();
            boolean relative=a!=Ability.GUARD_LINK && a!=Ability.SHADOW_SWAP;
            if(relative)pose.mulPose(Axis.YP.rotationDegrees((float)yaw));
            boolean drawn=art.status(p,half,width,relative?0:yaw,pulse,remaining);
            pose.popPose();
            return drawn;
        }
        switch(a){
            case LIGHT_BALL,LIGHT_BLADE,DARK_BALL,DARK_BLADE -> {
                String id=switch(a){
                    case LIGHT_BALL->"radiant-ball";
                    case LIGHT_BLADE->"radiant-blade";
                    case DARK_BALL->"shadow-orb";
                    default->"shadow-blade";
                };
                pose.pushPose();
                Vec3 direction=p.velocity().normalize();
                if(direction.lengthSqr()>.01)pose.mulPose(new org.joml.Quaternionf().rotationTo(0,0,1,(float)direction.x,(float)direction.y,(float)direction.z));
                boolean blade=a==Ability.LIGHT_BLADE || a==Ability.DARK_BLADE;
                pose.mulPose(Axis.ZP.rotationDegrees((float)(blade?12*Math.sin(age*.13):age*5)));
                art.mesh(id,0,0,0,1.4*scale,0,0);
                if(a==Ability.DARK_BLADE)art.mesh(id,0,.04,-.43,.8*scale,0,-5);
                pose.popPose();
            }
            case LASER -> art.mesh("focus-shutters",0,0,0,.5+art.motion(pulse)*.15,yaw,0);
            case PRISM -> art.mesh("prism",0,0,0,.7,yaw+age*2,0);
            case FOCUS_LIGHT -> art.radial("focus-shutters",3,.2,0,.45,yaw,art.motion(age));
            case PURIFY -> art.radial("heal-petal",5,width,half*(art.motion(q)-.5),.28,yaw+age*7,35);
            case HEAL -> art.radial("heal-petal",5,width*(.4+q),.1,.4,yaw,art.motion(q)*38);
            case HEAL_FIELD -> art.radial("heal-petal",8,3.8*scale,.06,.7,0,art.motion((age%30)/30));
            case REVEAL -> {
                double radius=art.motion((age%20)/20)*scale;
                art.radial("boon-feather",16,radius,.19,.85,0,72);
                for(int n=0;n<32;n++){
                    double a0=n*Math.PI/16, a1=(n+.91)*Math.PI/16;
                    Vec3 start=new Vec3(Math.sin(a0)*radius,.17,Math.cos(a0)*radius);
                    Vec3 end=new Vec3(Math.sin(a1)*radius,.17,Math.cos(a1)*radius);
                    ElementalVisuals.line(pose,start,end,.052,1,.72f,.28f,.84);
                }
            }
            case FLASH -> art.radial("focus-shutters",6,q*.9,0,.8*Math.max(.01,art.motion(age)),age*3,75);
            case EXORCISE -> art.radial("boon-feather",9,art.motion(age)*scale,.4,.55,yaw,65);
            case LIGHT_CURTAIN -> art.mesh("curtain-shards",0,0,0,scale,yaw,0);
            case LIGHT_PATH -> {
                for(int n=0;n<7;n++){
                    double rad=Math.toRadians(yaw), distance=n-3;
                    art.mesh("heal-petal",distance*Math.sin(rad),.05,distance*Math.cos(rad),.38+.2*art.motion((pulse+n/7.)%1),yaw,80);
                }
            }
            case SANCTUARY -> {
                art.radial("sanctuary-foot",8,4.6*scale,0,.85,0,0);
                art.radial("sanctuary-rib",8,4.6*scale,.08,.7+.12*art.motion(pulse),0,-12);
            }
            case DAYLIGHT -> art.mesh("daylight-lantern",0,0,0,.75,now,art.motion(Math.min(1,age/14)));
            case SUMMON_WRAITH,SPIRIT_SWARM -> {
                double sway=a==Ability.SPIRIT_SWARM?art.motion(pulse):Math.sin(now*.18)*4;
                art.mesh(a==Ability.SPIRIT_SWARM?"lesser-wraith":"wraith",0,.09*Math.sin(now*.22+p.id()),0,scale,yaw,sway);
            }
            case COMMAND_SPIRIT -> art.mesh("ritual-stela",0,half+.1,0,.34,yaw,art.motion(q));
            case DEVOUR_CURSE -> art.mesh("erosion-fissures",0,0,0,Math.max(.05,art.motion(q)),yaw,0);
            case SHADOW_HIDE -> art.mesh("shadow-anchor",0,0,0,Math.max(.02,art.motion(q)),yaw,0);
            case SHADOW_SPIKE -> art.mesh("shadow-spike",0,-half,0,Math.max(.02,art.motion(age))*scale,yaw,0);
            case SHADOW_ASSAULT -> art.mesh("shadow-blade",width*(q-.5),0,0,.7*(1-q),yaw,60-120*q);
            case DARK_RITUAL -> {
                art.mesh("ritual-focus",0,0,0,scale,now,0);
                art.radial("ritual-stela",5,4*scale,0,.76+.08*art.motion(pulse),0,0);
            }
            case SACRIFICE,BLOOD_SACRIFICE -> art.radial("soul-fragment",a==Ability.SACRIFICE?3:6,
                    .8*(1-q),q,.45*(1-q),age*6,a==Ability.SACRIFICE?30:-35);
            // These abilities transfer their presentation to a persistent status or an ARC event.
            case SHADOW_BIND, BLIND, WEAKNESS_CURSE, SLOW_CURSE, EROSION, FEAR, MISFORTUNE,
                 HEAL_LOCK,SILENCE,PAIN_LINK,DELAYED_CURSE,ARMOR_EROSION,EXPOSURE,WEARINESS,
                 LIGHT_BOON,LIGHT_SHIELD,GUARD_LINK,SUN_MARK,REFLECT_LIGHT,SHADOW_SWAP,SOUL_DRAIN -> {}
            default -> {return false;}
        }
        return true;
    }
    /** Anticipation is anchored to the confirmed cast placement. Anatomical offsets use entity dimensions. */
    private void formation(double progress,double h,double w,double scale){
        double q=progress*progress*(3-2*progress), swell=.18+.82*q, gap=1-q;
        double turn=80*q, lift=.16*Math.sin(Math.PI*q);
        switch(ability){
            case LIGHT_BALL -> {
                radial("heal-petal",5,.22+.57*gap,0,.34*swell,turn,65*gap);
                mesh("radiant-ball",0,0,0,.6*swell*scale,turn,0);
            }
            case LIGHT_BLADE -> mesh("radiant-blade",-.35*gap,0,0,(.25+.65*q)*scale,-55*gap,18*gap);
            case LASER -> radial("focus-shutters",3,.12+.34*gap,0,.58*swell,turn,55*gap);
            case PRISM -> {
                mesh("prism",0,lift,.25,.77*swell,turn,30*gap);
                radial("boon-feather",3,.62-.24*q,.05,.32*swell,turn+60,55);
            }
            case FOCUS_LIGHT -> {
                for(int n=0;n<3;n++)mesh("focus-shutters",0,0,(n-1)*(.75-.32*q),(.85-.16*n)*swell,25*n,80-65*q);
            }
            case PURIFY -> radial("heal-petal",6,w+.28*gap,-h*.8+1.6*h*q,.5*swell,turn,75-60*q);
            case HEAL -> radial("heal-petal",4,w*(1.6-.55*q),.05*h+lift,.55*swell,-turn,70*gap);
            case HEAL_FIELD -> radial("heal-petal",8,(.7+3*q)*scale,.09,.7*swell,0,70*gap);
            case LIGHT_BOON -> mesh("boon-feather",w+.45*gap,h*(.55+.38*gap),0,.62*swell,0,-60*gap);
            case LIGHT_SHIELD -> radial("shield-leaves",3,w+.48*gap,0,.68*swell,35*gap,30*gap);
            case GUARD_LINK -> {
                mesh("boon-feather",-w-.1,.1,0,.54*swell,-55,30);
                mesh("boon-feather",w+.1,.1,0,.54*swell,55,30);
                ElementalVisuals.line(pose,new Vec3(-w-.1,.1,0),new Vec3(-w-.1+(2*w+.2)*q,.1,0),.038,1,.79f,.4f,.75);
            }
            case REVEAL -> radial("boon-feather",12,(2.6-1.85*q)*scale,.12,.48*swell,0,85-60*q);
            case FLASH -> radial("focus-shutters",4,.14+.6*gap,0,.6*swell,turn,85*gap);
            case SUN_MARK -> mesh("sun-brand",0,h*.55,w+.55*gap,.68*swell,-90*gap,0);
            case EXORCISE -> {
                for(int n=-2;n<=2;n++)mesh("boon-feather",n*.45,.15,Math.abs(n)*.22,.64*swell,18*n,70*gap);
            }
            case LIGHT_CURTAIN -> mesh("curtain-shards",0,.12,0,scale*(.2+.8*q),0,72*gap);
            case LIGHT_PATH -> {
                for(int n=0;n<6;n++){double step=Math.max(0,Math.min(1,6*q-n));
                    if(step>0)mesh("heal-petal",n%2==0?.19:-.19,.07,n*.68-1.7,.55*step,0,80);}
            }
            case SANCTUARY -> {
                radial("sanctuary-foot",6,3.6*scale,.04,.78*swell,0,0);
                radial("sanctuary-rib",6,3.6*scale,.06,.72*swell,0,65*gap);
            }
            case DAYLIGHT -> mesh("daylight-lantern",0,2.4+.58*q,0,.77*swell,-turn,28*gap);
            case REFLECT_LIGHT -> radial("reflection-plates",3,.76-.3*q,1,.62*swell,turn,80*gap);
            case DARK_BALL -> {
                radial("soul-fragment",4,.22+.57*gap,lift,.44*swell,-turn,35);
                mesh("shadow-orb",0,0,0,.62*swell*scale,-turn,0);
            }
            case DARK_BLADE -> {
                mesh("shadow-blade",-.38*gap,.03,0,.76*swell*scale,38*gap,-27);
                mesh("shadow-blade",.32*gap,-.06,-.22,.58*swell*scale,-42*gap,-25);
            }
            case SUMMON_WRAITH -> mesh("wraith",0,lift-.48*gap,0,.82*swell,42*gap,48*gap);
            case SPIRIT_SWARM -> radial("lesser-wraith",3,.45+.67*q,.12+lift,.68*swell,turn,42*gap);
            case COMMAND_SPIRIT -> radial("ritual-stela",3,w+.35,h*(.5+.35*q),.42*swell,turn,-35*q);
            case SHADOW_BIND -> radial("ankle-shadow-hooks",3,w+.56*gap,-h*.88,.78*swell,18*gap,45*gap);
            case BLIND -> mesh("blind-visor",0,h*(.88-.2*q),w*.58+.24*gap,.78*swell,0,-65*gap);
            case WEAKNESS_CURSE -> radial("soul-fragment",2,w+.25,h*(.55-.62*q),.85*swell,90,130+40*q);
            case SLOW_CURSE -> radial("shadow-anchor",2,w+.18,-h*.93,.58*swell,90+40*gap,10);
            case EROSION -> mesh("erosion-fissures",0,-.14*h,w,.68*swell,0,-26*gap);
            case DEVOUR_CURSE -> radial("erosion-fissures",3,w+.42*gap,.13*h,.5+.19*gap,-turn,20);
            case SHADOW_HIDE -> mesh("shadow-anchor",0,.04,.48*gap,.8*swell,0,65*gap);
            case SHADOW_SPIKE -> mesh("shadow-spike",0,-h,w*.3,.16+.45*q,0,70*gap);
            case SHADOW_ASSAULT -> mesh("shadow-blade",w+.4*gap,.05,w*.3,.78*swell,-74+35*q,36);
            case SHADOW_SWAP -> radial("shadow-anchor",2,.42+.33*gap,.08,.73*swell,turn,50*gap);
            case FEAR -> radial("soul-fragment",2,w+.26,h*(.64+.3*q),.78*swell,90,48+45*q);
            case DARK_RITUAL -> {
                radial("ritual-stela",5,2.9*scale,.05,.58*swell,0,55*gap);
                mesh("ritual-focus",0,lift,0,.7*swell,turn,0);
            }
            case SACRIFICE -> radial("soul-fragment",3,.53+.64*gap,.55+.42*q,.72*swell,-turn,55*q);
            case BLOOD_SACRIFICE -> radial("soul-fragment",5,.52+.22*q,.85-.48*q,.45*swell,turn,140+32*q);
            case SOUL_DRAIN -> radial("soul-fragment",3,w+.27*gap,.05,.67*swell,turn,70*gap);
            case MISFORTUNE -> mesh("misfortune",w+.14,h*(.64+.23*gap),0,.65*swell,-turn,28*gap);
            case HEAL_LOCK -> mesh("heal-lock",0,.16*h,w+.22*gap,.69*swell,0,70*gap);
            case SILENCE -> mesh("silence",0,h*.46,w+.45*gap,.57*swell,50*gap,0);
            case PAIN_LINK -> radial("pain-link",2,w+.42*gap,.05,.61*swell,90,45*gap);
            case DELAYED_CURSE -> mesh("delayed-mark",0,.48*h,w+.22,.59*swell,turn,0);
            case ARMOR_EROSION -> mesh("armor-erosion",w*.65,h*(.54-.34*q),w*.55,.63*swell,22,-46*gap);
            case EXPOSURE -> radial("exposure",2,w+.22*gap,.14,.63*swell,50*gap,35*gap);
            case WEARINESS -> radial("weariness",2,w+.13,h*(.15-.82*q),.64*swell,90,65*gap);
            default -> throw new IllegalArgumentException("Unsupported light/dark formation "+ability);
        }
    }

    private boolean status(ElementalNetwork.Visual p,double h,double w,double yaw,double pulse,double remaining){
        double progress=1-remaining;
        switch(ability){
            case LIGHT_SHIELD -> radial("shield-leaves",3,w,0,.65,yaw,0);
            case GUARD_LINK -> {
                var world=Minecraft.getInstance().level;
                var caster=world==null?null:world.getPlayerByUUID(p.owner());
                var friend=world==null?null:world.getEntity(p.target());
                if(caster!=null&&friend!=null&&caster!=friend){
                    Vec3 d=caster.getBoundingBox().getCenter().subtract(friend.getBoundingBox().getCenter());
                    ElementalVisuals.line(pose,Vec3.ZERO,d,.018,1,.86f,.54f,.55);
                }
            }
            case LIGHT_BOON -> mesh("boon-feather",w,h*.65,0,.5,yaw,motion(progress));
            case SUN_MARK -> mesh("sun-brand",0,h*.65,w,.46,yaw,0);
            case REFLECT_LIGHT -> radial("reflection-plates",3,w,.2,.55,yaw,motion(progress));
            case LIGHT_PATH -> mesh("heal-petal",0,-h+.05,0,.55,yaw,80);
            case SHADOW_BIND -> radial("ankle-shadow-hooks",3,w,-h*.88,.65,yaw,-35*motion(progress));
            case BLIND -> mesh("blind-visor",0,h*.68,0,.72,yaw,12*motion(progress));
            case WEAKNESS_CURSE -> {
                for(int sign:new int[]{-1,1}){
                    Vec3 shoulder=new Vec3(sign*w,h*.53,0);
                    Vec3 weight=shoulder.add(sign*.12,-.46+motion(pulse)*.33,-.08);
                    ElementalVisuals.line(pose,shoulder,weight,.05,.62f,.23f,.74f,.9);
                    mesh("soul-fragment",weight.x,weight.y,weight.z,.83,yaw+sign*9,168);
                }
            }
            case SLOW_CURSE -> mesh("shadow-anchor",0,-h,.2+motion(pulse),.65,yaw,0);
            case EROSION -> mesh("erosion-fissures",0,0,w*.7,(.45+.14*Math.min(3,p.power()))*(.92+.08*motion(pulse)),yaw,0);
            case SHADOW_SWAP -> mesh("shadow-anchor",0,.02,0,.7,0,motion(progress));
            case FEAR -> radial("soul-fragment",2,w*.8,h+.15,.28+.16*motion(pulse),yaw+90,45);
            case MISFORTUNE -> mesh("misfortune",w,h*.9+motion(progress),0,.46,yaw,15);
            case HEAL_LOCK -> mesh("heal-lock",0,.12,w,.5,yaw,motion(progress));
            case SILENCE -> mesh("silence",0,h*.46,w,.47,yaw,0);
            case PAIN_LINK -> mesh("pain-link",w,.1,0,.46,yaw,0);
            case DELAYED_CURSE -> mesh("delayed-mark",0,h*.7,w,.42+.18*motion(progress),yaw,0);
            case ARMOR_EROSION -> mesh("armor-erosion",w,.22+motion(pulse)*.16,0,.52,yaw,15);
            case EXPOSURE -> mesh("exposure",0,0,w,.55,yaw,0);
            case WEARINESS -> radial("weariness",2,w,-h*.7,.45,yaw+90,motion(pulse)*20);
            default -> {return false;}
        }
        return true;
    }
}
