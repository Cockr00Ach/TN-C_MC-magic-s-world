package com.tnc.tnc.magic.free;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import static com.tnc.tnc.magic.free.ElementalIntent.*;

final class LightMagicEngine {
    static String requirement(ServerPlayer p,Intent i,LivingEntity t){if(i.ability()==Ability.REFLECT_LIGHT && ElementalStates.get(p,p,Ability.REFLECT_LIGHT)!=null)return "当前的反照仍在蓄光。";return i.ability()==Ability.GUARD_LINK&&t==p?"守护链接需要准星指向一位友方。":"";}
    static boolean tick(ElementalEffects.Effect e){int age=e.age();double scale=e.intent.scale();
        switch(e.ability()){
            case LIGHT_BALL,LIGHT_BLADE->{return ElementalEffects.projectile(e);}
            case LASER,PRISM->beam(e);
            case FOCUS_LIGHT->{if(age==3){Vec3 from=e.owner.getEyePosition(),to=ElementalTargets.trace(e.owner,from,from.add(e.owner.getLookAngle().scale(30))).getLocation();e.arc(from,to);for(var t:ElementalTargets.segment(e.owner,from,to,.35*scale,Set.of()).stream().limit(5).toList()){e.damage(t);e.impactAt(t.getBoundingBox().getCenter());}}return age>12;}
            case PURIFY->{if(age==1&&e.target!=null && ElementalStates.cleanseCount(e.target,e.intent.has(EMPOWER)?4:1)>0)e.impactAt(e.target.getBoundingBox().getCenter());return age>12;}
            case HEAL->{if(age==1&&e.target!=null)heal(e,e.target);return age>12;}
            case LIGHT_BOON,LIGHT_SHIELD->{if(age==1&&e.target!=null)ElementalStates.mark(e,e.target,e.ability(),e.duration,e.ability()==Ability.LIGHT_SHIELD?e.intent.damage():e.intent.power());return age>12;}
            case GUARD_LINK->{if(age==1&&e.target!=null){ElementalStates.unlink(e.owner);var a=ElementalStates.mark(e,e.owner,Ability.GUARD_LINK,e.duration,e.intent.damage());var b=ElementalStates.mark(e,e.target,Ability.GUARD_LINK,e.duration,e.intent.damage());if(a!=null&&b!=null){a.linked=e.target.getUUID();b.linked=e.owner.getUUID();a.show(ElementalNetwork.STATUS);}else ElementalStates.unlink(e.owner);}return age>12;}
            case HEAL_FIELD->{if(age%30==1)for(var t:ElementalTargets.friends(e.owner,e.at,4*scale))heal(e,t);}
            case REVEAL,DAYLIGHT->{if(e.ability()==Ability.DAYLIGHT){e.at=e.owner.position().add(0,3,0);if(age%10==1)TemporaryRock.illuminate(e.owner,net.minecraft.core.BlockPos.containing(e.at));}if(age%20==1)for(var t:e.enemies(12*scale)){if(e.ability()==Ability.REVEAL && !t.hasEffect(MobEffects.GLOWING))e.impactAt(t.getEyePosition());t.addEffect(new MobEffectInstance(MobEffects.GLOWING,40,0,false,false));ElementalStates.reveal(t);}}
            case FLASH->{if(age==6)for(var t:e.enemies(4*scale)){e.impactAt(t.getBoundingBox().getCenter());ElementalStates.mark(e,t,Ability.BLIND,40,1);e.damage(t);}return age>16;}
            case SUN_MARK->{if(age==1&&e.target!=null)ElementalStates.mark(e,e.target,Ability.SUN_MARK,e.duration,e.intent.damage());return age>12;}
            case EXORCISE->{if(age==5)for(var t:e.enemies(5*scale)){e.impactAt(t.getBoundingBox().getCenter());e.damage(t,e.intent.damage()*(t.getMobType()==MobType.UNDEAD||t.getType().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","spirits")))?2.5f:1));e.push(t,t.position().subtract(e.owner.position()),.7,.15);}return age>16;}
            case LIGHT_CURTAIN->WindMagicEngine.deflect(e,true);
            case LIGHT_PATH->{for(var t:ElementalTargets.friends(e.owner,e.at,5*scale))if(onPath(e,t) && e.hits.add(t.getUUID())){e.impactAt(t.position());ElementalStates.mark(e,t,Ability.LIGHT_PATH,60,1);ElementalStates.mark(e,t,Ability.LIGHT_SHIELD,60,e.intent.damage());}}
            case SANCTUARY->{if(age%20==1)for(var t:ElementalTargets.friends(e.owner,e.at,5*scale)){if(ElementalStates.cleanseCount(t,2)>0)e.impactAt(t.getBoundingBox().getCenter());t.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,25,0,false,true));}}
            case REFLECT_LIGHT->{var stored=ElementalStates.get(e.owner,e.owner,Ability.REFLECT_LIGHT);if(age==1){ElementalStates.mark(e,e.owner,Ability.REFLECT_LIGHT,e.duration+5,0);}if(age>=e.duration-5&&stored!=null){if(stored.value<=0){ElementalStates.consume(e.owner,e.owner,Ability.REFLECT_LIGHT);return true;}Vec3 from=e.owner.getEyePosition(),to=ElementalTargets.trace(e.owner,from,from.add(e.owner.getLookAngle().scale(24))).getLocation();e.arc(from,to);for(var t:ElementalTargets.segment(e.owner,from,to,.5,Set.of()))e.damage(t,(float)stored.value);ElementalStates.consume(e.owner,e.owner,Ability.REFLECT_LIGHT);return true;}}
            default->throw new IllegalStateException("Unimplemented light action "+e.ability());
        }return false;
    }
    static void releaseSound(ElementalEffects.Effect e){
        var sound=switch(e.ability()){
            case LASER,PRISM,FOCUS_LIGHT -> net.minecraft.sounds.SoundEvents.BEACON_POWER_SELECT;
            case LIGHT_SHIELD,GUARD_LINK,LIGHT_CURTAIN,REFLECT_LIGHT -> net.minecraft.sounds.SoundEvents.AMETHYST_CLUSTER_HIT;
            case EXORCISE,REVEAL,SANCTUARY,DAYLIGHT -> net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE;
            case LIGHT_BLADE -> net.minecraft.sounds.SoundEvents.TRIDENT_THROW;
            default -> net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME;
        };
        e.level.playSound(null,e.at.x,e.at.y,e.at.z,sound,net.minecraft.sounds.SoundSource.PLAYERS,.52f,
                e.ability()==Ability.SANCTUARY?.85f:1.2f);
    }
    private static void beam(ElementalEffects.Effect e){
        Vec3 end=ElementalTargets.trace(e.owner,e.at,e.at.add(e.axis.scale(24))).getLocation();
        if(e.age()%3==1)e.arc(e.at,end);
        if(e.age()%(e.intent.has(FAST)?10:20)!=1)return;
        var direct=ElementalTargets.segment(e.owner,e.at,end,.3*e.intent.scale(),Set.of()).stream().limit(3).toList();
        for(var target:direct){
            e.damage(target);e.impactAt(target.getBoundingBox().getCenter());
            if(e.intent.has(SHOCK))e.push(target,e.axis,.5,.25);
        }
        if(e.ability()!=Ability.PRISM || direct.isEmpty())return;
        Vec3 lens=direct.get(0).getBoundingBox().getCenter();
        for(var target:ElementalTargets.area(e.owner,lens,7).stream().filter(t->!direct.contains(t)).limit(2).toList()){
            Vec3 hit=target.getBoundingBox().getCenter();
            e.arc(lens,hit,255);e.damage(target,e.intent.damage()*.45f);e.impactAt(hit);
            if(e.intent.has(SHOCK))e.push(target,hit.subtract(lens),.35,.2);
        }
    }
    private static void heal(ElementalEffects.Effect e,LivingEntity ally){
        float before=ally.getHealth();
        com.tnc.tnc.titles.TitleCombat.healSpell(e.owner,ally,e.intent.damage());
        if(ally.getHealth()>before)e.impactAt(ally.getBoundingBox().getCenter());
    }
    private static boolean onPath(ElementalEffects.Effect e,LivingEntity ally){
        Vec3 offset=ally.position().subtract(e.at);
        double distance=offset.dot(e.axis);
        return Math.abs(distance)<=4*e.intent.scale() && Math.abs(offset.y)<1.5
                && offset.subtract(e.axis.scale(distance)).horizontalDistance()<=1.25*e.intent.scale();
    }
    private LightMagicEngine(){}
}
