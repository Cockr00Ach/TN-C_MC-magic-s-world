package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import static com.tnc.tnc.magic.free.ElementalIntent.*;

/** Element-specific movement and silhouettes layered over authored meshes. No opaque HUD panels. */
final class ElementalArt {
    static boolean anchors(Ability a){return a.target==Target.FRIEND||a.target==Target.ENEMY||a.target==Target.CHANNEL_ENEMY;}
    static String model(Ability a){return switch(a){
        case WIND_PRESSURE->"wind/pressure-head";case WIND_BALL->"wind/wind-core";case WIND_BLADE->"wind/wind-blade";case RETURN_WIND->"wind/return-arc";
        case ROCK_BALL->"earth/rock-ball";case ROCK_BLADE->"earth/rock-blade";case EARTH_SPIKE->"earth/ground-spike";case FISSURE->"earth/fissure-plate";case FALLING_ROCK->"earth/falling-rock";case ROCK_GRASP->"earth/stone-grasp";
        case THUNDER_BALL->"lightning/electric-core";case THUNDER_BLADE->"lightning/electric-blade";case STORE_CHARGE->"lightning/charge-node";
        case LIGHT_BALL->"light/radiant-ball";case LIGHT_BLADE->"light/radiant-blade";case PRISM->"light/prism";
        case DARK_BALL->"dark/shadow-orb";case DARK_BLADE->"dark/shadow-blade";case SHADOW_SPIKE->"dark/shadow-spike";case SUMMON_WRAITH->"dark/wraith";case SPIRIT_SWARM->"dark/lesser-wraith";case DARK_RITUAL->"dark/ritual-focus";
        case MISFORTUNE->"dark/misfortune";case HEAL_LOCK->"dark/heal-lock";case SILENCE->"dark/silence";case PAIN_LINK->"dark/pain-link";case DELAYED_CURSE->"dark/delayed-mark";case ARMOR_EROSION->"dark/armor-erosion";case EXPOSURE->"dark/exposure";case WEARINESS->"dark/weariness";
        default->null;
    };}
    static void draw(PoseStack pose,MultiBufferSource buffers,ElementalNetwork.Visual p,Intent intent,double age,double now,double since){
        var a=intent.ability();float[] color=color(a.element());double scale=intent.scale();double fade=Math.min(1,Math.max(0,(p.duration()-age)/12.0));
        if((a.element()==Element.WIND && (StoneWindAttackArt.draw(pose,buffers,p,intent,age,now,since)
                || StoneWindMovementArt.draw(pose,buffers,p,intent,age,now,since)))
                || (a.element()==Element.LIGHTNING && (ThunderAttackArt.draw(pose,buffers,p,intent,age,now,since)
                    || ThunderFieldArt.draw(pose,buffers,p,intent,age,now,since)))
                || (a.element()==Element.LIGHT && (LightAssaultArt.draw(pose,buffers,p,intent,age,now,since)
                    || LightSupportArt.draw(pose,buffers,p,intent,age,now,since)))
                || (a.element()==Element.DARK && (DarkCurseArt.draw(pose,buffers,p,intent,age,now,since)
                    || DarkRitesArt.draw(pose,buffers,p,intent,age,now,since)))
                || LightDarkSpellArt.draw(pose,buffers,p,intent,age,now,since)
                || WeatherSpellArt.draw(pose,buffers,p,intent,age,now,since)
                || EarthCastDetails.draw(pose,buffers,p,intent,age,now,since)){
            if(p.phase()==ElementalNetwork.STATUS)statusLabel(pose,buffers,p,a);
            if(p.phase()==ElementalNetwork.ACTIVE)modifiers(pose,intent,scale,now,fade,color);
            return;
        }
        if(p.phase()==ElementalNetwork.ARC){
            if(a==Ability.LIGHT_SHIELD || a==Ability.GUARD_LINK){
                double q=Math.min(1,since/8);
                if(q>=1)return;
                if(a==Ability.LIGHT_SHIELD){
                    Vec3 hit=p.velocity().scale(1-.25*Math.sin(q*Math.PI));
                    pose.pushPose();pose.translate(hit.x,hit.y,hit.z);orient(pose,p.velocity());
                    ring(pose,.08+.38*q,now*.04,1-q,color);pose.popPose();
                }else{
                    Vec3 front=p.velocity().scale(q);
                    arc(pose,Vec3.ZERO,p.velocity(),color,now,false,.22*(1-q));
                    arc(pose,p.velocity().scale(Math.max(0,q-.18)),front,color,now,false,1-q);
                }
                return;
            }
            if(a==Ability.SOUL_DRAIN && p.power()>0){
                Vec3 point=p.velocity().scale(Math.max(0,1-since/9));
                piece(pose,buffers,"dark/soul-fragment",point.x,point.y,point.z,now*.13,.85,now);
            }
            arc(pose,Vec3.ZERO,p.velocity(),color,now,a.element()==Element.LIGHTNING,Math.max(0,1-since/10));return;}
        if(p.phase()==ElementalNetwork.STATUS){status(pose,buffers,p,a,now,color);return;}
        if(p.phase()==ElementalNetwork.IMPACT){
            if(a==Ability.SHATTER_ROCK || a==Ability.FALLING_ROCK){
                double q=Math.min(1,since/15);
                for(int n=0;n<9;n++){
                    double t=n*2.4,r=(1+n%3*.45)*q;
                    rock(pose,buffers,"shatter-chip",Math.cos(t)*r,4*q*(1-q),Math.sin(t)*r,t+q*4,1-q,now);
                }
                return;
            }
            for(int n=0;n<3;n++)horizontal(pose,(.5+since*.2+n*.25)*scale,now,Math.max(0,1-since/16),color);return;}
        if(p.phase()==ElementalNetwork.FORM){double q=Math.min(1,age/Math.max(1,p.duration()));pose.pushPose();
            if(a.target==Target.PROJECTILE||a.target==Target.CHANNEL)orient(pose,p.velocity());else pose.mulPose(Axis.XP.rotationDegrees(-90));
            seal(pose,(.5+q)*scale,now,q,color,intent.has(EMPOWER));pose.popPose();
            if(a.target==Target.PROJECTILE&&model(a)!=null){pose.pushPose();orient(pose,p.velocity());pose.scale((float)scale*1.4f,(float)scale*1.4f,(float)scale*1.4f);ElementalMeshes.draw(pose,buffers,model(a),q,now);pose.popPose();}
            for(int n=0;n<12;n++){double angle=n*2.399+now*.06,r=(1-q)*2+.3;Vec3 to=new Vec3(Math.cos(angle)*r,Math.sin(angle)*r,(n%3-1)*r);line(pose,to,to.scale(.65),.025,color,q);}
            return;
        }
        if(a.target==Target.PROJECTILE){pose.pushPose();orient(pose,p.velocity());pose.scale((float)scale*1.4f,(float)scale*1.4f,(float)scale*1.4f);if(model(a)!=null)ElementalMeshes.draw(pose,buffers,model(a),1,now);
            for(int n=0;n<6;n++){double angle=n*Math.PI/3;line(pose,new Vec3(Math.cos(angle)*.45,Math.sin(angle)*.45,-.25),new Vec3(Math.cos(angle+.3)*.25,Math.sin(angle+.3)*.25,intent.has(FAST)?-6:-2),.025,color,.8);}
            if(intent.has(EMPOWER))for(int n=0;n<8;n++){double angle=n*Math.PI/4+now*.1;line(pose,new Vec3(Math.cos(angle)*.7,Math.sin(angle)*.7,-.3),new Vec3(Math.cos(angle+.8)*.4,Math.sin(angle+.8)*.4,-4),.045,new float[]{1,.8f,.2f},.95);}
            pose.popPose();
        }else switch(a.element()){
            case WIND->wind(pose,buffers,a,intent,age,now,color,fade,p.velocity());
            case EARTH->earth(pose,buffers,a,intent,age,now,color,fade,p.velocity());
            case LIGHTNING->lightning(pose,buffers,a,intent,age,now,color,fade);
            case LIGHT->light(pose,buffers,a,intent,age,now,color,fade,p.velocity());
            case DARK->dark(pose,buffers,a,intent,age,now,color,fade,p.velocity());
            default->{}
        }
        modifiers(pose,intent,scale,now,fade,color);
    }
    private static void modifiers(PoseStack pose, Intent intent, double scale, double now, double fade, float[] color){
        if(intent.has(EMPOWER)){pose.pushPose();pose.mulPose(Axis.XP.rotationDegrees(-90));seal(pose,1.5*scale,now,fade,new float[]{1,.78f,.16f},true);pose.popPose();}
        if(intent.has(DURABLE)){horizontal(pose,1.1*scale,now,fade*.75,color);horizontal(pose,1.35*scale,-now,fade*.65,color);}
        if(intent.has(SHOCK))horizontal(pose,((now*.1)%1)*3.5*scale,now,1-(now*.1)%1,color);
    }
    private static void wind(PoseStack pose,MultiBufferSource b,Ability a,Intent i,double age,double now,float[] c,double alpha,Vec3 heading){double r=i.scale();
        switch(a){
            case TORNADO->{
                piece(pose,b,"wind/tornado-ribbon",0,0,0,Math.toRadians(SpellMotion.sample("wind","TORNADO",(age%36)/36)),r,now);
                for(int n=0;n<4;n++){
                    double q=(age*.025+n*.25)%1, a0=age*.18+n*2;
                    piece(pose,b,"wind/lifted-debris",Math.cos(a0)*q*2,q*3.5,Math.sin(a0)*q*2,a0,1,now);
                }
            }
            case GLIDE->{
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation((float)Math.atan2(heading.x,heading.z)));
                for(int side:new int[]{1,-1}){
                    pose.pushPose();
                    pose.translate(0,1.2,0);
                    pose.scale(side,1,1);
                    pose.mulPose(Axis.ZP.rotationDegrees((float)SpellMotion.sample("wind","GLIDE",(age%38)/38)));
                    ElementalMeshes.draw(pose,b,"wind/glide-wing",1,now);
                    pose.popPose();
                }
                pose.popPose();
            }
            case AIR_BURST->{piece(pose,b,"wind/air-burst-shell",0,0,0,0,r*SpellMotion.sample("wind","AIR_BURST",age),now);}
            case TAKEOFF,AIR_JUMP,WIND_LIFT->{double q=Math.min(1,age/10);horizontal(pose,(.45+q)*r,now,alpha,c);for(int n=0;n<3;n++)helix(pose,r*.6,1.2*(1-q),n*2+age*.22,alpha,c);}
            case UPDRAFT,LAUNCH->{for(int n=0;n<3;n++)helix(pose,r,Math.min(1,age/8)*(a==Ability.UPDRAFT?4:2),age*.2+n*2,alpha,c);}
            case VACUUM->{
                double radius=age<30?4*(1-age/32):Math.min(4,Math.max(.1,(age-32)*.75));
                piece(pose,b,"wind/air-burst-shell",0,.35,0,now*.045,radius*r,now);
            }
            case GATHER->{for(int n=0;n<8;n++){double q=(now*.025+n/8.0)%1,angle=n*Math.PI/4+q*2;Vec3 outer=new Vec3(Math.cos(angle)*5*r*(1-q),.2+q,Math.sin(angle)*5*r*(1-q));line(pose,outer,outer.scale(.75),.04,c,alpha);}horizontal(pose,4*r,now,alpha*.6,c);}
            case WIND_WALL->piece(pose,b,"wind/deflection-curtain",0,0,0,Math.atan2(heading.x,heading.z),r,now);
            case WIND_CORRIDOR,TAILWIND,HEADWIND->{
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation((float)Math.atan2(heading.x,heading.z)));
                boolean corridor=a==Ability.WIND_CORRIDOR;
                for(int n=0;n<12;n++){
                    double lane=((n%4)-1.5)*(corridor?.68:1.7)*r;
                    double z=(age*.20+n*1.73)%10;
                    if(a==Ability.HEADWIND)z=10-z;
                    double tail=a==Ability.HEADWIND?1.5:-1.5;
                    double y=corridor?.4+(n%3)*.36:.12;
                    double along=corridor?z:z-5;
                    line(pose,new Vec3(lane+(corridor?.48:0),y,along),new Vec3(lane,y+.11,along+tail),corridor?.048:.026,c,alpha);
                }
                pose.popPose();
            }
            case DOWNDRAFT->{for(int n=0;n<8;n++){double angle=n*Math.PI/4;line(pose,new Vec3(Math.cos(angle),3,Math.sin(angle)),new Vec3(Math.cos(angle)*.3,-1,Math.sin(angle)*.3),.04,c,alpha);}}
            default->{for(int n=0;n<4;n++)horizontal(pose,(.5+(now*.1+n*.3)%2)*r,now,alpha,c);}
        }
    }
    private static void rock(PoseStack pose,MultiBufferSource buffers,String name,double x,double y,double z,
                             double yaw,double size,double time){
        piece(pose,buffers,"earth/"+name,x,y,z,yaw,size,time);
    }
    static void piece(PoseStack pose,MultiBufferSource buffers,String name,double x,double y,double z,
                              double yaw,double size,double time){
        pose.pushPose();
        pose.translate(x,y,z);
        pose.mulPose(Axis.YP.rotation((float)yaw));
        pose.scale((float)size,(float)size,(float)size);
        ElementalMeshes.draw(pose,buffers,name,1,time);
        pose.popPose();
    }
    private static void earth(PoseStack pose,MultiBufferSource b,Ability a,Intent i,double age,double now,float[] c,double alpha,Vec3 axis){
        double scale=i.scale(), heading=Math.atan2(axis.x,axis.z);
        switch(a){
            case ROCK_RISE->{
                double emerge=Math.min(1,age/4);
                if(age<8)rock(pose,b,"rock-rise-skirt",0,-.1-(1-emerge)*.6,0,0,1,now);
                double flight=Math.min(1,Math.max(0,(age-3)/10));
                if(flight>0 && flight<1)for(int n=0;n<7;n++){
                    double angle=n*2.4, distance=.7+flight*(.7+n%3*.16);
                    String chip=switch(n%3){case 1->"rock-rise-chip-2";case 2->"rock-rise-chip-3";default->"rock-rise-chip";};
                    rock(pose,b,chip,Math.cos(angle)*distance,3.4*flight*(1-flight),Math.sin(angle)*distance,angle+flight*4,.62,now);
                }
            }
            case ROCK_WALL,STONE_ARCH,ROCK_BRIDGE,STONE_STEPS->{ /* World geometry follows the placed blocks. */ }
            case ROCK_CRUSH->{
                double close=Math.min(1,Math.max(0,(age-10)/8)), gap=(2.1-1.55*close*close)*scale;
                rock(pose,b,"crush-jaw",-gap,-.65,0,0,scale,now);
                rock(pose,b,"crush-jaw",gap,-.65,0,Math.PI,scale,now);
            }
            case ROCK_ARRAY,QUAKE,QUICKSAND,EARTH_SENSE->{
                String part=switch(a){case ROCK_ARRAY->"rock-array-pylon";case QUAKE->"quake-ridge";case QUICKSAND->"quicksand-lip";default->"earth-sense-tracer";};
                double radius=switch(a){case QUAKE->Math.min(10,age*.22);case EARTH_SENSE->(age%20)*.6;default->4;};
                for(int n=0;n<10;n++){
                    double angle=n*Math.PI/5, r=radius*scale;
                    double y=a==Ability.QUICKSAND?-.15+.07*Math.sin(age*.15+n):0;
                    rock(pose,b,part,Math.cos(angle)*r,y,Math.sin(angle)*r,-angle,scale,now);
                }
            }
            case GRAVEL_FLOW->{
                pose.pushPose();
                pose.mulPose(Axis.YP.rotation((float)heading));
                for(int n=0;n<12;n++){
                    double travel=(age*.14+n*.76)%8;
                    pose.pushPose();
                    pose.translate(Math.sin(n*2.4)*travel*.45,.14+.08*Math.abs(Math.sin(travel*3)),travel);
                    pose.mulPose(Axis.XP.rotation((float)(travel*2)));
                    rock(pose,b,"gravel-flow-clast",0,0,0,n,.55+n%3*.16,now);
                    pose.popPose();
                }
                pose.popPose();
            }
            case ROCK_GRASP,EARTH_SPIKE,FISSURE,FALLING_ROCK->{
                String part=model(a);
                double y=a==Ability.ROCK_GRASP?-.85:0;
                pose.pushPose();
                pose.translate(0,y,0);
                pose.mulPose(Axis.YP.rotation((float)heading));
                pose.scale((float)scale,(float)scale,(float)scale);
                ElementalMeshes.draw(pose,b,part,Math.min(1,(age+1)/6),now);
                pose.popPose();
            }
            default->{}
        }
    }
    private static void lightning(PoseStack pose,MultiBufferSource b,Ability a,Intent i,double age,double now,float[] c,double alpha){
        if(a==Ability.THUNDER_STORM||a==Ability.NINE_THUNDERS){
            piece(pose,b,"lightning/storm-canopy",0,8,0,now*.008,i.scale(),now);
            return;
        }
        if(a==Ability.ELECTRIC_NET){
            double r=5*i.scale();
            for(int n=0;n<8;n++){
                double angle=n*Math.PI/4;
                Vec3 at=new Vec3(r*Math.sin(angle),.04,r*Math.cos(angle));
                piece(pose,b,"lightning/grid-node",at.x,0,at.z,angle,1,now);
                arc(pose,at,at.scale(-1),c,now+n,true,alpha*.6);
            }
            return;
        }
        if(a==Ability.STORE_CHARGE){for(int n=0;n<3;n++){pose.pushPose();pose.translate(Math.cos(now*.04+n*2.1),1,Math.sin(now*.04+n*2.1));ElementalMeshes.draw(pose,b,"lightning/charge-node",1,now);pose.popPose();}}
        for(int n=0;n<6;n++){double angle=n*Math.PI/3;Vec3 from=new Vec3(Math.cos(angle)*2*i.scale(),.1,Math.sin(angle)*2*i.scale());arc(pose,from,from.scale(.35).add(0,.8,0),c,now+n,true,alpha);}
        horizontal(pose,(a==Ability.ELECTRIC_PULSE?Math.min(10,age*.3):2)*i.scale(),now,alpha,c);
    }
    private static void light(PoseStack pose,MultiBufferSource b,Ability a,Intent i,double age,double now,float[] c,double alpha,Vec3 direction){
        if(a==Ability.FOCUS_LIGHT){
            pose.pushPose();orient(pose,direction);
            pose.mulPose(Axis.ZP.rotationDegrees((float)SpellMotion.sample("light","FOCUS_LIGHT",age)));
            ElementalMeshes.draw(pose,b,"light/focus-shutters",1,now);
            pose.popPose();return;
        }
        if(a==Ability.REVEAL || a==Ability.EXORCISE){
            double rad=SpellMotion.sample("light",a.name(),a==Ability.REVEAL?(age%20)/20:age);
            horizontal(pose,rad*i.scale(),now,alpha,c);return;
        }
        if(a==Ability.PURIFY || a==Ability.HEAL){
            double q=Math.min(1,age/12);
            for(int n=0;n<5;n++){
                double t=n*Math.PI*.4;
                double radius=a==Ability.HEAL?(1-q)*.65+.09:.42+q*.45;
                piece(pose,b,"light/heal-petal",Math.sin(t)*radius,(a==Ability.PURIFY?.8:-.4)+(a==Ability.PURIFY?-1:1)*q,
                    Math.cos(t)*radius,t,.3,now);
            }
            return;
        }
        if(a==Ability.PRISM){pose.pushPose();pose.translate(0,0,1.2);ElementalMeshes.draw(pose,b,"light/prism",1,now);pose.popPose();}
        if(a==Ability.DAYLIGHT){pose.pushPose();pose.scale(.7f,.7f,.7f);ElementalMeshes.draw(pose,b,"light/daylight-lantern",1,now);pose.popPose();}
        if(a==Ability.HEAL_FIELD||a==Ability.SANCTUARY){
            int count=a==Ability.HEAL_FIELD?8:5;
            double r=(a==Ability.SANCTUARY?5:4)*i.scale();
            for(int n=0;n<count;n++){
                double t=n*2*Math.PI/count,x=r*Math.sin(t),z=r*Math.cos(t);
                if(a==Ability.SANCTUARY){
                    piece(pose,b,"light/sanctuary-foot",x,0,z,t,1,now);
                    piece(pose,b,"light/sanctuary-rib",x,0,z,t,1,now);
                }else piece(pose,b,"light/heal-petal",x,.06,z,t,.65+.25*Math.cos((age-1)*Math.PI/15),now);
            }
            return;
        }
        if(a==Ability.LIGHT_CURTAIN){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float)Math.atan2(direction.x,direction.z)));
            for(int n=-1;n<=1;n++)piece(pose,b,"light/curtain-shards",n*2*i.scale(),0,0,0,1.7*i.scale(),now);
            pose.popPose();
        }
        else {pose.pushPose();pose.mulPose(Axis.XP.rotationDegrees(-90));seal(pose,(a==Ability.SANCTUARY||a==Ability.HEAL_FIELD?4:1.2)*i.scale(),now,alpha,c,false);pose.popPose();}
        for(int n=0;n<8;n++){double angle=n*Math.PI/4;Vec3 p=new Vec3(Math.cos(angle),((now*.025+n/8.0)%1)*2,Math.sin(angle));line(pose,p,p.add(0,.25,0),.03,c,alpha*.8);}
    }
    private static void dark(PoseStack pose,MultiBufferSource b,Ability a,Intent i,double age,double now,float[] c,double alpha,Vec3 direction){
        String name=model(a);if(name!=null){pose.pushPose();if(a==Ability.SUMMON_WRAITH||a==Ability.SPIRIT_SWARM){pose.translate(0,Math.sin(now*.07)*.12,0);pose.mulPose(Axis.YP.rotation((float)Math.atan2(direction.x,direction.z)));}
            if(a==Ability.SHADOW_SPIKE){
                pose.translate(0,-.8,0);
                pose.scale(1,(float)SpellMotion.sample("dark","SHADOW_SPIKE",age),1);
            }pose.scale((float)i.scale(),(float)i.scale(),(float)i.scale());ElementalMeshes.draw(pose,b,name,Math.min(1,age/16),now);pose.popPose();}
        if(a==Ability.DARK_RITUAL){for(int n=0;n<4;n++){double t=n*Math.PI/2;piece(pose,b,"dark/ritual-stela",3.6*Math.cos(t),0,3.6*Math.sin(t),-t,1,now);}pose.pushPose();pose.mulPose(Axis.XP.rotationDegrees(-90));seal(pose,4*i.scale(),now,alpha,c,false);pose.popPose();for(int n=0;n<6;n++)helix(pose,3.5,.7,now*.03+n,alpha*.5,c);}
        else if(name==null){horizontal(pose,1.3*i.scale(),now,alpha,c);for(int n=0;n<5;n++)helix(pose,.6,1.5,now*.04+n,alpha*.7,c);}
    }
    private static void status(PoseStack pose,MultiBufferSource b,ElementalNetwork.Visual p,Ability a,double now,float[] color){
        if(a==Ability.THUNDER_RETURN || a==Ability.SHADOW_SWAP){
            piece(pose,b,a==Ability.THUNDER_RETURN?"lightning/return-anchor":"dark/shadow-anchor",0,.02,0,0,1,now);
        }
        String attachment=switch(a){
            case LIGHT_SHIELD->"light/shield-leaves";case SUN_MARK->"light/sun-brand";case LIGHT_BOON->"light/boon-feather";
            case REFLECT_LIGHT->"light/reflection-plates";case CONDUCTIVE->"lightning/conductive-fork";case THUNDER_ARMOR->"lightning/armor-electrode";
            case SHADOW_BIND->"dark/ankle-shadow-hooks";case EROSION->"dark/erosion-fissures";case BLIND->"dark/blind-visor";
            default->null;
        };
        var world=Minecraft.getInstance().level;
        var carrier=world==null?null:world.getEntity(p.target());
        if(attachment!=null && carrier!=null){
            double y=switch(a){case SHADOW_BIND->-.43;case BLIND->.34;default->.08;};
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-carrier.getYRot()));
            double depth=(a==Ability.LIGHT_SHIELD || a==Ability.SHADOW_BIND)?0:carrier.getBbWidth()*.49;
            piece(pose,b,attachment,0,y*carrier.getBbHeight(),depth,0,Math.min(2,carrier.getBbWidth()/.6),now);
            pose.popPose();
        }
        if(a==Ability.ROOTED || a==Ability.STONE_ARMOR){
            var level=Minecraft.getInstance().level;
            var target=level==null?null:level.getEntity(p.target());
            double halfHeight=target==null?.9:target.getBbHeight()*.5;
            for(int n=0;n<4;n++){
                double angle=n*Math.PI/2+(target==null?0:-Math.toRadians(target.getYRot()));
                double radius=target==null?.4:target.getBbWidth()*.58;
                boolean armor=a==Ability.STONE_ARMOR;
                rock(pose,b,armor?"stone-armor-plate":"rooted-keel",Math.sin(angle)*radius,
                    armor?.12:-halfHeight,Math.cos(angle)*radius,angle,armor?.6:.7,now);
            }
        }
        String name=model(a);
        if(carrier!=null && name!=null && a.element()==Element.DARK){
            double y=switch(a){
                case SILENCE->.3;case WEARINESS->-.31;case MISFORTUNE,ARMOR_EROSION->.19;default->.05;
            };
            pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(-carrier.getYRot()));
            piece(pose,b,name,a==Ability.MISFORTUNE?carrier.getBbWidth()*.48:0,y*carrier.getBbHeight(),
                    carrier.getBbWidth()*.54,0,.4*Math.min(2,carrier.getBbWidth()/.6),now);
            pose.popPose();
        }
        pose.pushPose();pose.translate(0,1.1,0);pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        if(attachment==null && name==null)seal(pose,.3,now,.8,color,false);
        pose.popPose();
        statusLabel(pose,b,p,a);
    }
    private static void statusLabel(PoseStack pose,MultiBufferSource b,ElementalNetwork.Visual p,Ability a){
        pose.pushPose();pose.translate(0,1.1,0);pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        var mc=Minecraft.getInstance();String owner=mc.level==null?"":mc.level.players().stream().filter(x->x.getUUID().equals(p.owner())).map(x->x.getName().getString()).findFirst().orElse("");
        if(a.element()==Element.DARK && owner.isEmpty()){
            var info=mc.getConnection()==null?null:mc.getConnection().getPlayerInfo(p.owner());
            owner=info==null?p.owner().toString().substring(0,8):info.getProfile().getName();
        }
        long remaining=a.element()==Element.DARK && mc.level!=null
                ?p.started()+p.duration()-mc.level.getGameTime():p.duration();
        String text=a.label+" "+Math.max(0,(remaining+19)/20)+"s"+(owner.isEmpty()?"":" · "+owner);
        int curse= a.element()==Element.DARK ? DarkCurseArt.index(a) : -1;
        int row=curse<0?0:ElementalVisuals.curseRow(p.id());
        pose.translate(0,.42+.135*row,0);pose.scale(-.012f,-.012f,.012f);mc.font.drawInBatch(text,-mc.font.width(text)/2f,0,0xFFE6DBFF,false,pose.last().pose(),b,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0,15728880);pose.popPose();
    }
    static float[] color(Element e){return switch(e){case WATER->new float[]{.27f,.84f,1};case WIND->new float[]{.55f,.95f,.87f};case EARTH->new float[]{.91f,.64f,.28f};case LIGHTNING->new float[]{.72f,.58f,1};case LIGHT->new float[]{1,.92f,.62f};case DARK->new float[]{.65f,.3f,.94f};default->new float[]{1,.4f,.1f};};}
    private static void seal(PoseStack pose,double radius,double now,double alpha,float[] c,boolean gold){ring(pose,radius,now*.02,alpha,c);ring(pose,radius*.8,-now*.02,alpha*.65,c);for(int n=0;n<8;n++){double a=n*Math.PI/4+now*.02;line(pose,new Vec3(Math.cos(a)*radius,Math.sin(a)*radius,0),new Vec3(Math.cos(a+.3)*radius*.6,Math.sin(a+.3)*radius*.6,0),.022,c,alpha);}if(gold)ring(pose,radius*1.18,-now*.02,alpha,new float[]{1,.8f,.2f});}
    private static void helix(PoseStack pose,double radius,double height,double angle,double alpha,float[] c){for(int n=0;n<32;n++){double q=n/32.0,q2=(n+1)/32.0,a=angle+q*Math.PI*4,a2=angle+q2*Math.PI*4;line(pose,new Vec3(Math.cos(a)*radius*(.3+q*.7),q*height,Math.sin(a)*radius*(.3+q*.7)),new Vec3(Math.cos(a2)*radius*(.3+q2*.7),q2*height,Math.sin(a2)*radius*(.3+q2*.7)),.035,c,alpha);}}
    static void arc(PoseStack pose,Vec3 from,Vec3 to,float[] color,double now,boolean jagged,double alpha){Vec3 d=to.subtract(from);Vec3 reference=Math.abs(d.y)>.95*d.length()?new Vec3(1,0,0):new Vec3(0,1,0);Vec3 side=d.cross(reference).normalize();Vec3 prior=from;for(int n=1;n<=12;n++){double q=n/12.0,offset=jagged&&n<12?Math.sin(n*13.7+Math.floor(now/3)*1.8)*.35:0;Vec3 next=from.add(d.scale(q)).add(side.scale(offset));line(pose,prior,next,jagged?.045:.075,color,alpha);line(pose,prior,next,.018,new float[]{1,1,1},alpha*.9);prior=next;}}
    static void horizontal(PoseStack pose,double radius,double now,double alpha,float[] c){pose.pushPose();pose.mulPose(Axis.XP.rotationDegrees(-90));ring(pose,radius,now*.025,alpha,c);pose.popPose();}
    private static void ring(PoseStack pose,double r,double angle,double alpha,float[] c){for(int n=0;n<48;n++){double a=n*Math.PI/24+angle,b=(n+1)*Math.PI/24+angle;line(pose,new Vec3(Math.cos(a)*r,Math.sin(a)*r,0),new Vec3(Math.cos(b)*r,Math.sin(b)*r,0),.025,c,alpha);}}
    static void line(PoseStack pose,Vec3 a,Vec3 b,double w,float[] c,double alpha){ElementalVisuals.line(pose,a,b,w,c[0],c[1],c[2],alpha);}
    static void orient(PoseStack pose,Vec3 d){if(d.lengthSqr()>.001)pose.mulPose(new Quaternionf().rotationTo(0,0,1,(float)d.normalize().x,(float)d.normalize().y,(float)d.normalize().z));}
    private ElementalArt(){}
}
