package com.tnc.tnc.magic.free;

import com.tnc.tnc.magic.TornadoSwirlRules;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.tnc.tnc.magic.free.ElementalIntent.*;

final class WindMagicEngine {
    private static final Set<UUID> AIR_JUMPS=new HashSet<>();
    private static final Map<UUID,ServerPlayer> JUMPERS=new HashMap<>();
    static void refreshGrounded(){JUMPERS.entrySet().removeIf(entry->{var p=entry.getValue();if(EarthMagicEngine.supported(p)||!p.isAlive()||p.hasDisconnected()){AIR_JUMPS.remove(entry.getKey());return true;}return false;});}
    static String requirement(ServerPlayer p,Intent i){if(EarthMagicEngine.supported(p))AIR_JUMPS.remove(p.getUUID());if(i.ability()==Ability.TAKEOFF&&!EarthMagicEngine.supported(p))return "起飞需要脚下有支撑，空中可使用一次跃风。";return i.ability()==Ability.AIR_JUMP&&(EarthMagicEngine.supported(p)||AIR_JUMPS.contains(p.getUUID()))?"跃风需要腾空；每次落地刷新一次。":"";}
    static boolean tick(ElementalEffects.Effect e){
        int age=e.age();double scale=e.intent.scale();
        if(e.owner.onGround())AIR_JUMPS.remove(e.owner.getUUID());
        switch(e.ability()){
            case WIND_BALL,WIND_BLADE-> {return ElementalEffects.projectile(e);}
            case RETURN_WIND->{return returningBlade(e);}
            case TAKEOFF,AIR_JUMP->{if(age==1){if(e.ability()==Ability.AIR_JUMP)AIR_JUMPS.add(e.owner.getUUID());JUMPERS.put(e.owner.getUUID(),e.owner);lift(e.owner,Math.min(1.3,(e.ability()==Ability.TAKEOFF?.95:.65)*Math.sqrt(e.intent.power())));e.owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,e.intent.duration()+40,0,false,true));}return age>10;}
            case WIND_LIFT->{if(age==1&&e.target!=null){lift(e.target,Math.min(1.2,.6*Math.sqrt(e.intent.power())));e.target.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,100,0,false,true));}return age>12;}
            case WIND_STEP->{if(age==1)dashTrail(e,8*(e.intent.has(EMPOWER)?1.3:1)*(e.intent.has(FAST)?1.4:1),e.owner.getLookAngle());return age>10;}
            case GLIDE->{e.at=e.owner.position();var v=e.owner.getDeltaMovement();Vec3 look=e.owner.getLookAngle();e.owner.setDeltaMovement(v.x*.7+look.x*.09*Math.sqrt(e.intent.power()),Math.max(-.1,v.y),v.z*.7+look.z*.09*Math.sqrt(e.intent.power()));e.owner.fallDistance=0;e.owner.hurtMarked=true;}
            case GATHER->{
                if(age%4==0)for(var t:e.enemies(5*scale)){
                    e.push(t,e.at.subtract(t.position()),.16,0);
                    if(age%20==0)e.damage(t);
                }
            }
            case TORNADO->{
                Vec3 stride=horizontalHeading(e).scale(.08);
                Vec3 next=e.at.add(stride);
                if(ElementalTargets.visible(e.owner,e.at.add(0,.6,0),next.add(0,.6,0)))
                    ElementalTargets.groundNear(e.owner,next).ifPresent(point->e.at=point);
                if(age%4==0)for(var target:e.enemies(5*scale)){
                    Vec3 offset=target.position().subtract(e.at);
                    double[] swirl=TornadoSwirlRules.velocity(offset.x/scale,offset.z/scale,offset.y,4.8*scale,3);
                    Vec3 flow=new Vec3(swirl[0],0,swirl[2]);
                    e.push(target,flow,.27*Math.min(1,flow.length()),Math.max(0,swirl[1])*.84);
                    if(age%20==0)e.damage(target);
                }
            }
            case UPDRAFT,LAUNCH->{
                if(age==8)for(var target:e.enemies(3*scale)){
                    boolean up=e.ability()==Ability.UPDRAFT;
                    e.damage(target);
                    e.push(target,target.position().subtract(e.owner.position()),up?.24:1.05,up?1.05:.62);
                    e.impactAt(target.position());
                }
                return age>18;
            }
            case WIND_PRESSURE->{
                Vec3 end=e.at.add(e.velocity);var hit=ElementalTargets.trace(e.owner,e.at,end);
                for(var target:ElementalTargets.segment(e.owner,e.at,hit.getLocation(),2*scale,Set.of())){
                    if(e.hits.add(target.getUUID())){
                        e.damage(target);e.push(target,e.axis,1.2,.3);
                        e.impactAt(target.getBoundingBox().getCenter());
                    }
                }
                e.at=hit.getLocation();
                if(hit.getType()!=HitResult.Type.MISS){e.impactAt(e.at);return true;}
            }
            case TAILWIND->{if(age%10==1)for(var ally:ElementalTargets.friends(e.owner,e.at,6*scale))ElementalStates.mark(e,ally,Ability.TAILWIND,25,e.intent.power());}
            case HEADWIND->{if(age%5==1)for(var t:e.enemies(5*scale)){ElementalStates.mark(e,t,Ability.HEADWIND,20,e.intent.power());e.push(t,horizontalHeading(e).scale(-1),.18,0);}}
            case WIND_WALL->{deflect(e,false);}
            case VACUUM->{for(var t:e.enemies(4*scale)){if(age<30&&age%4==0)e.push(t,e.at.subtract(t.position()),.25,0);if(age==32){e.damage(t);e.push(t,t.position().subtract(e.at),1.1,.65);}}if(age==32)e.show(ElementalNetwork.IMPACT);return age>40;}
            case WIND_CORRIDOR->{
                if(age%(e.intent.has(FAST)?10:20)==1){
                    Vec3 start=e.at.add(0,.8,0);
                    e.velocity=corridorExtent(e);
                    Vec3 end=start.add(e.velocity);
                    boolean struck=false;
                    for(var target:ElementalTargets.segment(e.owner,start,end,1.2*scale,Set.of())){
                        e.damage(target);struck=true;
                    }
                    if(struck)e.arc(start,end);
                }
            }
            case DOWNDRAFT->{if(e.target==null||!ElementalTargets.enemy(e.owner,e.target))return true;if(e.target.onGround()){e.damage(e.target);e.impactAt(e.target.position());return true;}e.target.setDeltaMovement(e.target.getDeltaMovement().add(0,ElementalStates.boss(e.target)?-.1:-.35,0));e.target.hurtMarked=true;}
            case AIR_BURST->{if(age==6){for(var t:e.enemies(4*scale)){e.damage(t);e.push(t,t.position().subtract(e.at),1.3,.5);}e.show(ElementalNetwork.IMPACT);}return age>16;}
            default->throw new IllegalStateException("Unimplemented wind action "+e.ability());
        }return false;
    }
    private static Vec3 horizontalHeading(ElementalEffects.Effect e){
        Vec3 axis=e.axis.multiply(1,0,1);
        if(axis.horizontalDistanceSqr()<1e-6)return Vec3.directionFromRotation(0,e.owner.getYRot());
        return axis.normalize();
    }

    static void lockGroundDirection(ElementalEffects.Effect e,Vec3 castLook){
        Vec3 flat=castLook.multiply(1,0,1);
        e.axis=flat.horizontalDistanceSqr()>1e-6 ? flat.normalize() : Vec3.directionFromRotation(0,e.owner.getYRot());
        e.velocity=e.ability()==Ability.WIND_CORRIDOR ? corridorExtent(e) : e.axis;
    }

    private static Vec3 corridorExtent(ElementalEffects.Effect e){
        Vec3 start=e.at.add(0,.8,0);
        double length=ElementalTargets.trace(e.owner,start,start.add(e.axis.scale(10))).getLocation().distanceTo(start);
        // Keep the blades over the same floor as their visible rails. Stop at a drop or gap.
        for(double d=.5;d<=length;d+=.5){
            var support=ElementalTargets.groundNear(e.owner,e.at.add(e.axis.scale(d)));
            if(support.isEmpty() || Math.abs(support.get().y-e.at.y)>.75)
                return e.axis.scale(Math.max(0,d-.5));
        }
        return e.axis.scale(length);
    }

    private static boolean returningBlade(ElementalEffects.Effect e){
        if(e.age()==25 && !e.secondary)turnBack(e);
        Vec3 hand=e.owner.getEyePosition().add(0,-.25,0);
        if(e.secondary){
            Vec3 remaining=hand.subtract(e.at);
            if(remaining.length()<=.55*e.intent.speed())return true;
            e.axis=remaining.normalize();e.velocity=e.axis.scale(.55*e.intent.speed());
        }
        var hit=ElementalTargets.trace(e.owner,e.at,e.at.add(e.velocity));
        boolean hitLimit=false;
        for(var target:ElementalTargets.segment(e.owner,e.at,hit.getLocation(),.45*e.intent.scale(),Set.of())){
            if(e.hits.add(target.getUUID())){
                e.damage(target);e.push(target,e.velocity,.5,.15);e.impactAt(target.getBoundingBox().getCenter());
                if(e.hits.size()>=5){hitLimit=true;break;}
            }
        }
        e.at=hit.getLocation();
        if(hit.getType()!=HitResult.Type.MISS){
            e.impactAt(e.at);if(e.secondary)return true;
            e.at=e.at.subtract(e.velocity.normalize().scale(.04));turnBack(e);
        }else if(hitLimit){
            if(e.secondary)return true;
            turnBack(e);
        }
        return false;
    }

    private static void turnBack(ElementalEffects.Effect e){
        e.secondary=true;e.hits.clear();
        e.level.playSound(null,e.at.x,e.at.y,e.at.z,SoundEvents.TRIDENT_RETURN,SoundSource.PLAYERS,.45f,1.45f);
    }

    static void releaseSound(ElementalEffects.Effect e){
        var sound=switch(e.ability()){
            case WIND_BLADE,RETURN_WIND,WIND_CORRIDOR->SoundEvents.PLAYER_ATTACK_SWEEP;
            case WIND_WALL,GLIDE,TAKEOFF,WIND_LIFT->SoundEvents.PHANTOM_FLAP;
            case GATHER,VACUUM,TORNADO,UPDRAFT,DOWNDRAFT->SoundEvents.TRIDENT_RIPTIDE_1;
            default->SoundEvents.SNOW_GOLEM_SHOOT;
        };
        float pitch=switch(e.ability()){
            case WIND_WALL,TORNADO,WIND_PRESSURE,DOWNDRAFT->.75f;
            case WIND_STEP,WIND_BLADE,AIR_JUMP->1.45f;
            default->1.05f;
        };
        e.level.playSound(null,e.at.x,e.at.y,e.at.z,sound,SoundSource.PLAYERS,.64f,pitch);
    }

    static void lift(LivingEntity entity,double speed){entity.setDeltaMovement(entity.getDeltaMovement().add(0,speed,0));entity.hurtMarked=true;entity.fallDistance=0;}
    static boolean dashTrail(ElementalEffects.Effect e,double distance,Vec3 direction){
        Vec3 before=e.owner.position();
        if(!dash(e.owner,distance,direction))return false;
        e.arc(before.add(0,.65,0),e.owner.position().add(0,.65,0));
        return true;
    }
    static boolean dash(ServerPlayer p,double distance,Vec3 direction){
        Vec3 origin=p.position(),last=origin,d=direction.normalize();
        for(double step=.25;step<=distance;step+=.25){Vec3 next=origin.add(d.scale(step));if(!ElementalTargets.space(p,next))break;last=next;}
        if(last.distanceToSqr(origin)<.2)return false;p.connection.teleport(last.x,last.y,last.z,p.getYRot(),p.getXRot());p.fallDistance=0;return true;
    }
    static void deflect(ElementalEffects.Effect e,boolean weaken){
        Vec3 normal=horizontalHeading(e);
        double width=4*e.intent.scale()*Math.sqrt(e.intent.power());
        double height=3.5*e.intent.scale()*(weaken?1:Math.min(1,(Math.max(0,e.age())+1)/5.0));
        var bounds=new AABB(e.at.add(-width,-.25,-width),e.at.add(width,height,width)).inflate(4);
        for(var projectile:e.level.getEntitiesOfClass(Projectile.class,bounds)){
            if(!(projectile instanceof AbstractArrow || projectile instanceof ThrowableItemProjectile))continue;
            if(!(projectile.getOwner() instanceof LivingEntity shooter) || !ElementalTargets.enemy(e.owner,shooter)
                    || e.hits.contains(projectile.getUUID()))continue;
            Vec3 here=projectile.position(),velocity=projectile.getDeltaMovement();
            double normalSpeed=velocity.dot(normal);
            if(Math.abs(normalSpeed)<.001)continue;
            Vec3 previous=projectile.tickCount==0?here:new Vec3(projectile.xo,projectile.yo,projectile.zo);
            Vec3 contact=crossing(previous,here,e.at,normal);
            if(contact==null){
                contact=crossing(here,here.add(velocity),e.at,normal);
                if(contact==null || !ElementalTargets.visible(e.owner,here,contact))continue;
            }
            Vec3 offset=contact.subtract(e.at);
            if(offset.horizontalDistanceSqr()>width*width || offset.y<-.25 || offset.y>height)continue;
            e.hits.add(projectile.getUUID());
            if(weaken){
                if(projectile instanceof AbstractArrow arrow)arrow.setBaseDamage(arrow.getBaseDamage()*(e.intent.has(EMPOWER)?.2:.4));
                projectile.setDeltaMovement(velocity.scale(.5));projectile.hurtMarked=true;
                e.arc(contact,contact.add(velocity.normalize().scale(.9)));
                continue;
            }
            Vec3 reflected=velocity.subtract(normal.scale(2*normalSpeed)).scale(.55).add(0,.32,0);
            projectile.setPos(contact.subtract(normal.scale(Math.copySign(.06,normalSpeed))));
            projectile.setDeltaMovement(reflected);projectile.hurtMarked=true;
            e.arc(contact,contact.add(reflected.normalize().scale(.9)));
            if(e.step==0 || e.age()-e.step>=4){
                e.level.playSound(null,contact.x,contact.y,contact.z,SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.68f,1.36f);
                e.step=e.age();
            }
        }
    }
    private static Vec3 crossing(Vec3 from,Vec3 to,Vec3 origin,Vec3 normal){
        double start=from.subtract(origin).dot(normal),end=to.subtract(origin).dot(normal);
        if(start*end>0 || Math.abs(start-end)<1e-6)return null;
        return from.lerp(to,start/(start-end));
    }
    static void remove(UUID id){AIR_JUMPS.remove(id);JUMPERS.remove(id);}static void clear(){AIR_JUMPS.clear();JUMPERS.clear();}
    private WindMagicEngine(){}
}
