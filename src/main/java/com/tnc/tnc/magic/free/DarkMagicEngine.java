package com.tnc.tnc.magic.free;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.tnc.tnc.magic.free.ElementalIntent.*;

final class DarkMagicEngine {
    static List<ElementalEffects.Effect> spirits(ServerPlayer owner){
        return ElementalEffects.ACTIVE.stream().filter(e -> e.owner==owner && e.secondary
                && e.age()<e.duration && (e.ability()==Ability.SUMMON_WRAITH || e.ability()==Ability.SPIRIT_SWARM)).toList();
    }
    static String requirement(ServerPlayer owner,Intent intent,LivingEntity target){
        return switch(intent.ability()){
            case SUMMON_WRAITH,SPIRIT_SWARM -> spirits(owner).size()+(intent.ability()==Ability.SPIRIT_SWARM?3:1)>6
                    ?"最多同时维持六只恶灵，可先献祭已有恶灵。":"";
            case COMMAND_SPIRIT,SACRIFICE -> spirits(owner).isEmpty()?"你没有可指挥或献祭的恶灵。":"";
            case BLOOD_SACRIFICE -> owner.getHealth()<=6?"血祭需要生命高于三颗心。":"";
            case DEVOUR_CURSE -> ElementalStates.get(owner,target,Ability.EROSION)==null?"目标没有属于你的侵蚀层数。":"";
            case SHADOW_SWAP -> LightningMagicEngine.returnRequirement(owner,Ability.SHADOW_SWAP);
            default -> "";
        };
    }

    static void releaseSound(ElementalEffects.Effect e){
        var sound=switch(e.ability()){
            case SUMMON_WRAITH,SPIRIT_SWARM,DARK_RITUAL -> SoundEvents.SCULK_CATALYST_BLOOM;
            case SHADOW_HIDE,SHADOW_ASSAULT,SHADOW_SWAP -> SoundEvents.ENDERMAN_TELEPORT;
            case DARK_BLADE,SHADOW_SPIKE -> SoundEvents.TRIDENT_THROW;
            case COMMAND_SPIRIT,SACRIFICE,BLOOD_SACRIFICE,SOUL_DRAIN -> SoundEvents.SOUL_ESCAPE;
            case DELAYED_CURSE,DEVOUR_CURSE,FEAR -> SoundEvents.WARDEN_TENDRIL_CLICKS;
            default -> SoundEvents.SCULK_CLICKING;
        };
        e.level.playSound(null,e.at.x,e.at.y,e.at.z,sound,SoundSource.PLAYERS,.54f,.62f+(e.ability().ordinal()%5)*.065f);
    }

    static boolean tick(ElementalEffects.Effect e){
        int age=e.age();
        switch(e.ability()){
            case DARK_BALL,DARK_BLADE -> {return ElementalEffects.projectile(e);}
            case SUMMON_WRAITH,SPIRIT_SWARM -> {
                if(e.secondary)return spirit(e);
                if(age==1)summon(e);
                return age>=1;
            }
            case COMMAND_SPIRIT -> {
                if(age==1 && LightningMagicEngine.valid(e)){
                    for(var spirit:spirits(e.owner)){
                        spirit.target=e.target;
                        spirit.strikeTick=0;
                        e.arc(spirit.at,e.target.getBoundingBox().getCenter());
                    }
                }
                return age>4;
            }
            case SHADOW_BIND,BLIND,WEAKNESS_CURSE,SLOW_CURSE,EROSION,FEAR,MISFORTUNE,HEAL_LOCK,SILENCE,DELAYED_CURSE,ARMOR_EROSION,EXPOSURE,WEARINESS -> {
                if(age==1 && LightningMagicEngine.valid(e)){
                    double value=switch(e.ability()){
                        case EROSION,MISFORTUNE,DELAYED_CURSE -> e.intent.damage();
                        default -> e.intent.power();
                    };
                    var mark=ElementalStates.mark(e,e.target,e.ability(),e.duration,value);
                    if(mark!=null && e.ability()==Ability.EROSION && ritualPower(e.owner,e.target.position())>0){
                        mark.stacks=Math.min(3,mark.stacks+1);
                        mark.show(ElementalNetwork.STATUS);
                    }
                }
                return age>6;
            }
            case PAIN_LINK -> {
                if(age==1 && LightningMagicEngine.valid(e)){
                    var main=ElementalStates.mark(e,e.target,e.ability(),e.duration,1);
                    Vec3 center=e.target.getBoundingBox().getCenter();
                    if(main!=null)for(var target:ElementalTargets.area(e.owner,center,7).stream().filter(t->t!=e.target).limit(2).toList()){
                        var linked=ElementalStates.mark(e,target,e.ability(),e.duration,1);
                        if(linked==null)continue;
                        linked.linked=e.target.getUUID();
                        linked.show(ElementalNetwork.STATUS);
                        e.arc(center,target.getBoundingBox().getCenter());
                    }
                }
                return age>12;
            }
            case DEVOUR_CURSE -> {
                if(age==1 && LightningMagicEngine.valid(e)){
                    var mark=ElementalStates.get(e.owner,e.target,Ability.EROSION);
                    if(mark!=null){
                        int stacks=mark.stacks;
                        ElementalStates.consume(e.owner,e.target,Ability.EROSION);
                        if(e.hit(e.target,e.intent.damage()*stacks))e.impactAt(e.target.getBoundingBox().getCenter());
                    }
                }
                return age>16;
            }
            case SHADOW_HIDE -> {
                if(age==1){
                    ElementalStates.mark(e,e.owner,e.ability(),e.duration,e.intent.power());
                    WindMagicEngine.dashTrail(e,5,new Vec3(e.axis.x,0,e.axis.z));
                }
                return age>10;
            }
            case SHADOW_SPIKE -> {
                if(age==18 && LightningMagicEngine.valid(e) && e.hit(e.target,e.intent.damage())){
                    e.impactAt(e.target.getBoundingBox().getCenter());
                    e.push(e.target,e.axis,.2,.5);
                }
                return age>26;
            }
            case SHADOW_ASSAULT -> {
                if(age==1 && LightningMagicEngine.valid(e)){
                    Vec3 approach=e.target.position().subtract(e.owner.position());
                    WindMagicEngine.dashTrail(e,Math.min(10,Math.max(0,approach.length()-1.6)),approach);
                    if(e.owner.distanceToSqr(e.target)<9 && e.owner.hasLineOfSight(e.target) && e.hit(e.target,e.intent.damage()))
                        e.impactAt(e.target.getBoundingBox().getCenter());
                }
                return age>12;
            }
            case SHADOW_SWAP -> {
                if(age==1)LightningMagicEngine.returnPoint(e,e.ability());
                return age>8;
            }
            case DARK_RITUAL -> {
                if(age%20==1)for(var spirit:spirits(e.owner)){
                    if(!insideRitual(e,spirit.at))continue;
                    int extended=Math.min(spirit.intent.duration()+100,spirit.duration+10);
                    if(extended>spirit.duration){spirit.duration=extended;e.arc(e.at,spirit.at);}
                }
            }
            case SACRIFICE -> {
                if(age==1)spirits(e.owner).stream().min(Comparator.comparingDouble(s->s.at.distanceToSqr(e.owner.position()))).ifPresent(victim->{
                    e.arc(victim.at,e.owner.getBoundingBox().getCenter());
                    victim.duration=0;
                    victim.show(ElementalNetwork.END);
                    ElementalStates.consume(e.owner,e.owner,Ability.BLOOD_SACRIFICE);
                    ElementalStates.mark(e,e.owner,e.ability(),e.duration,1.65*e.intent.power());
                });
                return age>10;
            }
            case BLOOD_SACRIFICE -> {
                if(age==1 && e.owner.getHealth()>6){
                    e.owner.setHealth(e.owner.getHealth()-4);
                    ElementalStates.consume(e.owner,e.owner,Ability.SACRIFICE);
                    ElementalStates.mark(e,e.owner,e.ability(),e.duration,1.5*e.intent.power());
                    e.impactAt(e.owner.getBoundingBox().getCenter());
                }
                return age>10;
            }
            case SOUL_DRAIN -> {
                if(!LightningMagicEngine.valid(e))return true;
                e.at=e.owner.getEyePosition();
                Vec3 target=e.target.getBoundingBox().getCenter();
                if(age%(e.intent.has(FAST)?10:20)==1){
                    float before=e.target.getHealth(),ownerHealth=e.owner.getHealth();
                    e.hit(e.target,e.intent.damage());
                    float stolen=Math.min(2,Math.max(0,before-e.target.getHealth())*.3f);
                    if(stolen>0)e.owner.heal(stolen);
                    e.arc(e.at,target,e.owner.getHealth()>ownerHealth?1:0);
                }else if(age%3==1)e.arc(e.at,target,0);
            }
            default -> throw new IllegalStateException("Unimplemented dark action "+e.ability());
        }
        return false;
    }

    private static boolean insideRitual(ElementalEffects.Effect field,Vec3 at){
        double radius=6*field.intent.scale();
        return field.ability()==Ability.DARK_RITUAL && field.age()<field.duration && at.distanceToSqr(field.at)<radius*radius
                && ElementalTargets.visible(field.owner,field.at.add(0,.12,0),at);
    }
    private static double ritualPower(ServerPlayer owner,Vec3 at){
        return ElementalEffects.ACTIVE.stream().filter(e->e.owner==owner && insideRitual(e,at)).mapToDouble(e->e.intent.power()).max().orElse(0);
    }
    private static void summon(ElementalEffects.Effect e){
        int count=e.ability()==Ability.SPIRIT_SWARM?3:1;
        int remaining=6-spirits(e.owner).size()-(int)ElementalEffects.QUEUED.stream().filter(s->s.owner==e.owner && s.secondary
                && (s.ability()==Ability.SUMMON_WRAITH || s.ability()==Ability.SPIRIT_SWARM)).count();
        for(int i=0;i<Math.min(count,remaining);i++){
            double angle=i*Math.PI*2/3;
            Vec3 base=e.at.add(0,.32,0);
            Vec3 spread=count==1?base:base.add(Math.cos(angle)*.9,.13*i,Math.sin(angle)*.9);
            Vec3 clear=ElementalTargets.open(e.owner,spread,.18) && ElementalTargets.visible(e.owner,base,spread)?spread:base;
            if(!ElementalTargets.open(e.owner,clear,.18))continue;
            var spirit=new ElementalEffects.Effect(e.owner,e.intent,clear,e.axis,e.target);
            spirit.secondary=true;spirit.boost=e.boost;spirit.nextStrike=5+i*3;
            ElementalEffects.QUEUED.add(spirit);
            spirit.show(ElementalNetwork.ACTIVE);
        }
    }
    private static boolean spirit(ElementalEffects.Effect e){
        if(e.at.distanceToSqr(e.owner.position())>32*32)return true;
        int age=e.age();
        if(e.target!=null && (!ElementalTargets.enemy(e.owner,e.target) || e.owner.distanceToSqr(e.target)>28*28
                || !ElementalTargets.visible(e.owner,e.at,e.target.getBoundingBox().getCenter()))){
            e.target=null;e.strikeTick=0;
        }
        if(e.target==null && (age==1 || (age+e.id)%6==0)){
            e.target=ElementalTargets.area(e.owner,e.at,12).stream().filter(t->t.distanceToSqr(e.owner)<=28*28).findFirst().orElse(null);
        }
        Vec3 idle=e.owner.position().add(Math.cos(age*.045+e.id)*1.7,1.6+.18*Math.sin(age*.09+e.id),Math.sin(age*.045+e.id)*1.7);
        Vec3 goal=e.target==null?idle:e.target.getBoundingBox().getCenter();
        double speed=.20*e.intent.speed();
        if(e.target!=null){
            Vec3 radial=new Vec3(Math.cos(e.id*2.4),0,Math.sin(e.id*2.4));
            if(e.strikeTick==0 && age>=e.nextStrike && goal.distanceToSqr(e.at)<=2.2*2.2){
                e.strikeTick=age+4;e.strikePoint=goal;
                e.arc(e.at,goal,2,(int)(e.id & 0x7fffffff));
            }
            if(e.strikeTick>0){
                goal=e.strikePoint;
                speed=age<e.strikeTick-1?.035:.84;
            }else goal=goal.add(radial.scale(1.24)).add(0,.22,0);
        }
        Vec3 delta=goal.subtract(e.at),before=e.at;
        Vec3 velocity=delta.normalize().scale(Math.min(delta.length(),speed));
        var trace=ElementalTargets.trace(e.owner,before,before.add(velocity));
        e.at=trace.getType()==HitResult.Type.MISS?trace.getLocation():trace.getLocation().subtract(velocity.normalize().scale(Math.min(.05,trace.getLocation().distanceTo(before))));
        e.velocity=e.at.subtract(before);
        if(e.strikeTick>0 && age>=e.strikeTick){
            if(e.target!=null && e.target.getBoundingBox().inflate(.80).contains(e.at)
                    && ElementalTargets.visible(e.owner,e.at,e.target.getBoundingBox().getCenter())){
                double power=ritualPower(e.owner,e.at);
                if(e.hit(e.target,(float)(e.intent.damage()*(1+.25*power)))){
                    e.impactAt(e.target.getBoundingBox().getCenter(),(int)(e.id & 0x7fffffff));
                    if(power>0)ElementalStates.mark(e,e.target,Ability.EROSION,80,1);
                }
            }
            e.strikeTick=0;e.nextStrike=age+(e.intent.has(FAST)?8:16);
        }
        for(var arrow:e.level.getEntitiesOfClass(AbstractArrow.class,new AABB(before,e.at).inflate(2))){
            if(!(arrow.getOwner() instanceof LivingEntity shooter) || !ElementalTargets.enemy(e.owner,shooter)
                    || arrow.getDeltaMovement().lengthSqr()<.001)continue;
            Vec3 tip=arrow.position(),last=new Vec3(arrow.xo,arrow.yo,arrow.zo);
            var contact=new AABB(before,e.at).inflate(.50);
            if(contact.contains(tip) || arrow.tickCount>0 && contact.clip(last,tip).isPresent()){
                arrow.discard();e.impactAt(e.at,(int)(e.id & 0x7fffffff));return true;
            }
        }
        return false;
    }

    private DarkMagicEngine(){}
}
