package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class ElementalAccessoryEvents {
    @SubscribeEvent
    public static void prevent(MobEffectEvent.Applicable event){
        if(!(event.getEntity() instanceof ServerPlayer p))return;
        var effect=event.getEffectInstance().getEffect();
        var id=net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getKey(effect);
        Element school=effect==MobEffects.MOVEMENT_SLOWDOWN?Element.EARTH:
            effect==MobEffects.LEVITATION?Element.WIND:effect==MobEffects.BLINDNESS?Element.LIGHT:
            effect==MobEffects.DARKNESS||effect==MobEffects.WITHER?Element.DARK:
            "tnc:static_charge".equals(String.valueOf(id))?Element.LIGHTNING:"tnc:wetness".equals(String.valueOf(id))?Element.WATER:
            "tnc:burning_body".equals(String.valueOf(id))?Element.FIRE:null;
        if(school!=null&&ElementalAccessoryRules.totals(p,school).immunity())event.setResult(Event.Result.DENY);
    }
    @SubscribeEvent
    public static void burn(LivingAttackEvent event){
        var src=event.getSource();
        if(event.getEntity() instanceof ServerPlayer p && src.is(DamageTypes.ON_FIRE)&&src.getEntity()==null
            && ElementalAccessoryRules.totals(p,Element.FIRE).immunity()){
            p.clearFire(); event.setCanceled(true);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void hurt(LivingHurtEvent event){
        var src=event.getSource();
        var victim=event.getEntity();
        if(!(victim instanceof ServerPlayer)&&!(src.getEntity() instanceof ServerPlayer))return;
        if(src.is(DamageTypeTags.BYPASSES_INVULNERABILITY))return;
        var school=ElementalAccessoryRules.infer(src);
        if(school==null)return;
        event.setAmount(event.getAmount()*factor(src,victim,school));
    }
    // Resolve just the elemental portion for a mixed weapon hit.
    static float factor(net.minecraft.world.damagesource.DamageSource src,
                        net.minecraft.world.entity.LivingEntity victim,Element school){
        var attack=src.getEntity() instanceof ServerPlayer caster&&caster!=victim?ElementalAccessoryRules.totals(caster,school):null;
        int res=victim instanceof ServerPlayer?ElementalAccessoryRules.totals(victim,school).resistance():0;
        var effect=victim.getEffect(MobEffects.DAMAGE_RESISTANCE);
        int vanilla=effect==null||src.is(DamageTypeTags.BYPASSES_RESISTANCE)||src.is(DamageTypeTags.BYPASSES_EFFECTS)?0:20*(1+effect.getAmplifier());
        int spirit = src.getEntity() instanceof ServerPlayer owner && owner != victim
                ? com.tnc.tnc.spirit.Spirits.damageBonus(owner, school) : 0;
        return ElementalAccessoryRules.multiplier(attack==null?0:attack.damage()+spirit,
            attack==null?0:attack.penetration(),res,vanilla);
    }
    @SubscribeEvent
    public static void knockback(LivingKnockBackEvent event){
        if(event.getEntity() instanceof ServerPlayer p)
            event.setStrength(event.getStrength()*(1-ElementalAccessoryRules.totals(p,null).toughness()));
    }
}
