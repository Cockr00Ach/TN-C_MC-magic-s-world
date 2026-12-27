package com.tnc.tnc.magic.water;

import com.tnc.tnc.magic.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class Wetness {
    static int bonus(int mana){return Math.min(20,Math.max(0,mana)/100);}
    static float outgoing(float amount,int bonus){return amount*((90-Math.min(20,Math.max(0,bonus)))/100f);}
    static void stamp(Entity spell,LivingEntity caster){ElementPassives.stamp(spell,caster,Element.WATER);}
    static void inherit(Entity child,Entity parent){if(child!=null)ElementPassives.inherit(child,parent);}

    public static final class Hit extends DamageSource implements com.tnc.tnc.equipment.ElementalAccessoryRules.Source {
        @Override public Element school(){return Element.WATER;}
        private final boolean enabled;
        public Hit(DamageSource src,boolean enabled){
            super(src.typeHolder(),src.getDirectEntity(),src.getEntity());
            this.enabled=enabled;
        }
    }
    static void contact(Entity spell,LivingEntity owner,LivingEntity target){
        if(owner instanceof ServerPlayer p && ElementPassives.stamped(spell))apply(p,target);
    }
    private static void apply(ServerPlayer p,LivingEntity target){
        if(!WaterSpellRules.enemy(p,target))return;
        var stone=MagicStone.getOrNull(p);
        if(stone==null)return;
        int strength=bonus(stone.getMana());
        var effect=TNEffects.WETNESS.get();
        var old=target.getEffect(effect);
        if(old!=null && old.getAmplifier()==strength && old.getDuration()>=120)return;
        target.addEffect(new MobEffectInstance(effect,120,strength,false,true,true));
        if(old==null)p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.FALLING_WATER,
            target.getX(),target.getY(.85),target.getZ(),7,.28,.22,.28,.01);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void onHit(LivingDamageEvent e){
        var src=e.getSource();
        if(e.getAmount()<=0 || !(src.getEntity() instanceof ServerPlayer p))return;
        if(src instanceof Hit h){
            if(h.enabled)apply(p,e.getEntity());
            return;
        }
        Entity spell=src.getDirectEntity();
        if(spell instanceof TNWaterBoltEntity || spell instanceof TNWaterFieldEntity || spell instanceof TNWaterLanceEntity)
            contact(spell,p,e.getEntity());
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void weaken(LivingHurtEvent e){
        if(e.getAmount()<=0 || e.getEntity().level().isClientSide() ||
            !(e.getSource().getEntity() instanceof LivingEntity attacker) || attacker==e.getEntity())return;
        var mark=attacker.getEffect(TNEffects.WETNESS.get());
        if(mark!=null)e.setAmount(outgoing(e.getAmount(),mark.getAmplifier()));
    }
}
