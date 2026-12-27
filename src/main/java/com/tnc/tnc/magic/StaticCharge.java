package com.tnc.tnc.magic;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class StaticCharge {
    private static final ResourceKey<DamageType> LIGHTNING=ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.parse("spell_power:lightning"));
    private static final ResourceKey<DamageType> ECHO=ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.parse("tnc:static_echo"));
    private static final ThreadLocal<Boolean> echoing=ThreadLocal.withInitial(()->false);

    private static final ResourceLocation MARK = ResourceLocation.parse("tnc:static_charge");
    public static net.minecraft.world.effect.MobEffect effect() {
        return net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getValue(MARK);
    }
    public static DamageSource source(LivingEntity caster) {
        var type=caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(LIGHTNING);
        return type.isPresent()?new DamageSource(type.get(),caster,caster):caster.damageSources().indirectMagic(caster,caster);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        var victim=event.getEntity();
        if(!(victim.level() instanceof ServerLevel level) || event.getAmount()<=0)return;
        var src=event.getSource();
        var direct=src.getDirectEntity();
        if(src.is(ECHO) || !(src.is(LIGHTNING) || src.is(DamageTypes.LIGHTNING_BOLT)
            || direct instanceof TNThunderOrbEntity || direct instanceof TNLightningStrikeEntity
            || direct instanceof com.tnc.tnc.magic.thunderseal.ThunderSealEntity))return;
        if(echoing.get())return;
        if(!(src.getEntity() instanceof net.minecraft.server.level.ServerPlayer owner)
            || owner==victim || owner.isAlliedTo(victim) || !ElementPassives.allowed(owner,src,Element.LIGHTNING))return;
        var mark=effect();
        victim.addEffect(new MobEffectInstance(mark,120,0,false,false,true));
        var nearby=level.getEntitiesOfClass(LivingEntity.class,victim.getBoundingBox().inflate(8),
            other->other.isAlive() && other.hasEffect(mark) && ChargeRules.near(other==victim,other.distanceToSqr(victim))
            && owner!=other && !owner.isAlliedTo(other) && TnSpellMechanics.isEnemy(owner,other));
        if(nearby.isEmpty())return;
        var type=level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(ECHO);
        if(type.isEmpty())return;
        var echo=new DamageSource(type.get(),null,owner);
        echoing.set(true);
        try {
            for(var other:nearby) {
                int cooldown=other.invulnerableTime;
                try { other.hurt(echo,ChargeRules.echo(event.getAmount())); }
                finally { other.invulnerableTime=cooldown; }
            }
        } finally { echoing.remove(); }
    }
}
