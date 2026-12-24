package com.tnc.tnc.titles;

import com.tnc.tnc.boss.fire.VolcanicTortoiseEntity;
import com.tnc.tnc.bronze.BronzeDaggerEntity;
import com.tnc.tnc.magic.*;
import com.tnc.tnc.network.MagicStoneNetwork;
import com.tnc.tnc.warrior.WarriorComboService;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.titles.Titles.*;
import static com.tnc.tnc.titles.Title.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class TitleCombat {
    static boolean boss(Entity e){
        return e instanceof VolcanicTortoiseEntity || e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
            || e instanceof net.minecraft.world.entity.boss.wither.WitherBoss || e!=null&&e.getType().is(WarriorComboService.BOSSES);
    }
    private static boolean spell(DamageSource s){
        var id=s.typeHolder().unwrapKey().map(k->k.location().toString()).orElse("");
        return s.is(DamageTypes.MAGIC)||s.is(DamageTypes.INDIRECT_MAGIC)||id.startsWith("spell_power:")
            ||s.is(DamageTypes.ON_FIRE)&&s.getEntity() instanceof ServerPlayer||id.startsWith("spell_engine:")||id.contains("magic")||id.contains("spell")
            ||s.getDirectEntity()!=null&&s.getDirectEntity().getClass().getName().contains(".magic.");
    }
    public static int cost(LivingEntity p,int base){
        return p instanceof ServerPlayer sp&&has(sp,MASTERY)&&base>0?Math.max(1,Math.round(base*.9f)):base;
    }
    // Some spells apply their first impact just before their release event.
    public static void cast(ServerPlayer p,int before,int after,int max){
        var n=data(p);
        n.putLong("cast",now(p)+1);
        if(n.getLong("impact")==now(p)+1)credit(p);
        if(max<=0)return;
        if(before<max*.2&&n.getLong("survive")<=0)n.putLong("survive",now(p)+200);
        if(has(p,TIDE)&&before>=max*.2&&after<max*.2&&ready(p,"tide_cd",900)){
            var stone=MagicStone.getOrNull(p);
            if(stone!=null){
                stone.addMana(Math.round(max*.1f));
                n.putInt("regen",Math.round(max*.1f));n.putLong("regen_end",now(p)+100);
            }
        }
    }
    private static void credit(ServerPlayer p){
        var n=data(p);
        if(n.getLong("cast")>0&&n.getLong("cast")!=n.getLong("credited")&&now(p)+1-n.getLong("cast")<=160){
            n.putLong("credited",n.getLong("cast"));add(p,MASTERY);
        }
    }
    public static void impact(ServerPlayer p){
        data(p).putLong("impact",now(p)+1);
        credit(p);
    }
    public static void tick(ServerPlayer p){
        var n=data(p);long now=now(p);
        if(n.getLong("survive")>0&&now>=n.getLong("survive")){
            if(p.isAlive()&&n.getLong("credited")>=n.getLong("survive")-199)add(p,TIDE);
            n.remove("survive");
        }
        if(n.getInt("regen")>0){
            int left=(int)(n.getLong("regen_end")-now);
            if(!has(p,TIDE)||left<0)n.remove("regen");
            else if(left%20==0&&left<100){
                var stone=MagicStone.getOrNull(p);
                int amount=(int)Math.ceil(n.getInt("regen")/(left/20D+1));
                if(stone!=null){stone.addMana(amount);MagicStoneNetwork.syncTo(p);}
                n.putInt("regen",n.getInt("regen")-amount);
            }
        }
        if(has(p,STEALTH)){
            var effect=p.getEffect(TNEffects.CONCEALMENT.get());
            if(effect!=null&&effect.getDuration()==100)hint(p,"隐匿将在 5 秒后结束");
        }
    }
    static void hint(ServerPlayer p,String s){p.displayClientMessage(Component.literal("§e"+s),true);}
    @SubscribeEvent public static void hidden(LivingEvent.LivingVisibilityEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&p.isCrouching()&&has(p,STEALTH))e.modifyVisibility(.8);
    }
    @SubscribeEvent public static void effect(MobEffectEvent.Added e){
        var m=e.getEffectInstance();
        if(e.getEffectSource() instanceof ServerPlayer caster)impact(caster);
        if(e.getEntity() instanceof ServerPlayer p&&m.getEffect()==TNEffects.CONCEALMENT.get()){
            impact(p);
            if(has(p,STEALTH)&&m.getDuration()>=1199&&m.getDuration()<=1200)data(p).putBoolean("extend",true);
        }
    }
    public static int concealDuration(LivingEntity e){
        return e instanceof ServerPlayer p&&has(p,STEALTH)?1560:1200;
    }
    public static boolean extend(LivingEntity e){
        if(!(e instanceof ServerPlayer p)||!data(p).getBoolean("extend"))return false;
        data(p).remove("extend");return has(p,STEALTH);
    }
    private static float aid(ServerPlayer p,LivingEntity target){
        if(has(p,MASTERY))return 1.15f;
        if(has(p,RESCUE)&&target!=p&&target.getHealth()<target.getMaxHealth()*.25f)return 1.30f;
        return 1;
    }
    public static void healSpell(ServerPlayer p,LivingEntity ally,float amount){
        float before=ally.getHealth(),max=ally.getMaxHealth();
        if(before>=max||!ally.isAlive())return;
        ally.heal(amount*aid(p,ally));
        if(ally.getHealth()<=before)return;
        impact(p);
        if(p==ally||!p.isAlliedTo(ally))return;
        var n=ally.getPersistentData();
        if(before<max*.25f){
            n.putString("tnc.medic",p.getStringUUID());n.putLong("tnc.aidUntil",now(p)+200);
        }
        if(before<max*.5f&&ally.getHealth()>=max*.5f&&n.getLong("tnc.aidUntil")>=now(p)
                &&p.getStringUUID().equals(n.getString("tnc.medic"))){
            n.remove("tnc.medic");add(p,RESCUE);
        }
    }
    public static void shield(ServerPlayer p,LivingEntity ally,int level){
        impact(p);
        float mult=aid(p,ally);
        if(mult>1&&ally.getEffect(MobEffects.ABSORPTION)!=null
                &&ally.getEffect(MobEffects.ABSORPTION).getAmplifier()==level)
            ally.setAbsorptionAmount(Math.min((level+1)*4*mult,ally.getAbsorptionAmount()*mult));
    }
    @SubscribeEvent public static void block(ShieldBlockEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&e.getBlockedDamage()>0){
            var n=data(p);n.putLong("guard",now(p)+60);
            if(boss(e.getDamageSource().getEntity()))n.putLong("bossGuard",now(p)+60);
        }
    }
    @SubscribeEvent public static void knock(LivingKnockBackEvent e){
        if(e.getEntity() instanceof ServerPlayer p&&has(p,BLOCK)&&data(p).getLong("guard")>now(p))
            e.setStrength(e.getStrength()*.5f);
    }
    @SubscribeEvent public static void arrowMiss(ProjectileImpactEvent e){
        if(e.getProjectile() instanceof AbstractArrow a&&a.getOwner() instanceof ServerPlayer p
                &&!(e.getRayTraceResult() instanceof EntityHitResult)){data(p).remove("streak");progress(p,ARCHER,0);}
    }
    @SubscribeEvent public static void spawns(MobSpawnEvent.FinalizeSpawn e){
        if(e.getSpawnType()==MobSpawnType.NATURAL&&e.getEntity() instanceof AbstractSkeleton)
            e.getEntity().getPersistentData().putBoolean("tnc.natural",true);
    }
    @SubscribeEvent public static void protect(LivingAttackEvent e){
        if(e.getEntity() instanceof ServerPlayer p && data(p).getLong("safe")>now(p)
                &&!e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))e.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void hurt(LivingHurtEvent e){
        var target=e.getEntity();var s=e.getSource();float hit=e.getAmount();
        if(hit<=0||target.level().isClientSide())return;
        if(target instanceof ServerPlayer p){
            combat(p);
            Title a=active(p);
            if(a==BRAVE&&boss(s.getEntity()))hit*=p.getHealth()<p.getMaxHealth()*.3f?.75f:.85f;
            if(a==FALL&&s.is(DamageTypes.FALL))hit*=p.getRandom().nextFloat()<.15f?0:.6f;
            if(a==BONES&&s.getDirectEntity() instanceof AbstractArrow)hit*=.85f;
            if(a==THUNDER&&s.is(DamageTypes.LIGHTNING_BOLT))hit*=.5f;
            if(a==SNOW&&s.is(DamageTypes.FREEZE))hit*=.7f;
        }
        if(s.getEntity() instanceof ServerPlayer p&&target!=p){
            combat(p);
            var a=active(p);var n=data(p);
            if(spell(s)){
                impact(p);
                if(a==MASTERY)hit*=1.15f;
                if(a==CROWN)hit*=1.1f;
            }else if(s.getDirectEntity()==p||s.getDirectEntity() instanceof AbstractArrow||s.getDirectEntity() instanceof BronzeDaggerEntity){
                if(a==ARMS){
                    hit*=1.2f;
                    // One roll per attack tick, folded into the same hit to avoid recursive procs.
                    if(ready(p,"chase",1)&&p.getRandom().nextFloat()<.15f)hit*=1.5f;
                }
                if(a==BONES&&target instanceof AbstractSkeleton)hit*=1.25f;
                if(a==THROW&&s.getDirectEntity() instanceof BronzeDaggerEntity){
                    hit*=1.25f;target.addEffect(new MobEffectInstance(MobEffects.GLOWING,120,0,false,false));
                }
                if(s.getDirectEntity() instanceof AbstractArrow arrow){
                    if(a==RIDER)hit*=p.isPassenger()?1.25f:1.15f;
                    if(a==ARCHER&&arrow.isCritArrow()&&p.distanceToSqr(target)>=400)hit*=1.25f;
                }
                if(s.getDirectEntity()==p){
                    if(a==BLOCK&&n.getLong("guard")>now(p)){hit*=1.25f;n.remove("guard");}
                    if(n.getLong("bossGuard")>now(p)&&boss(target)){n.remove("bossGuard");add(p,BLOCK);}
                }
            }
        }
        e.setAmount(hit);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void damage(LivingDamageEvent e){
        if(e.getAmount()<=0)return;
        var target=e.getEntity();var s=e.getSource();
        if(target instanceof ServerPlayer v&&e.getAmount()>=v.getHealth()){
            if(v.getHealth()>=v.getMaxHealth()&&boss(s.getEntity()))data(v).putLong("bossDeath",now(v)+1);
            if(has(v,LAST)&&!s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)&&ready(v,"last_cd",12000)){
                e.setAmount(Math.max(0,v.getHealth()-1));data(v).putLong("safe",now(v)+100);
                if(v.getHealth()<1)v.setHealth(1);
                hint(v,"赖着不死  ·  5 秒无敌");return;
            }
        }
        if(!(s.getEntity() instanceof ServerPlayer p)||target==p)return;
        if(s.getDirectEntity() instanceof AbstractArrow&&target instanceof Enemy){
            if(p.distanceToSqr(target)>=400){
                var n=data(p);int streak=n.getInt("streak")+1;n.putInt("streak",streak);
                if(streak==1)n.remove("archers");
                var set=n.getCompound("archers");
                if(set.size()<3)set.putBoolean(target.getStringUUID(),true);
                n.put("archers",set);
                progress(p,ARCHER,set.size()>=3?streak:Math.min(7,streak));
            }else{data(p).remove("streak");progress(p,ARCHER,0);}
        }
        if(boss(target)&&(spell(s)||s.getDirectEntity()==p||s.getDirectEntity() instanceof AbstractArrow
                ||s.getDirectEntity() instanceof BronzeDaggerEntity)){
            float base=e.getAmount()/(has(p,CROWN)?1.1f:1);
            record(p,Math.min(target.getHealth(),base),p.getMainHandItem().getHoverName().getString());
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void death(LivingDeathEvent e){
        var target=e.getEntity();
        if(target instanceof ServerPlayer v){
            data(v).remove("survive");data(v).remove("trek");data(v).remove("sailor");data(v).remove("cave");
            if(e.getSource().is(DamageTypes.FALL))add(v,FALL);
            if(data(v).getLong("bossDeath")==now(v)+1)add(v,BRAVE);
        }
        if(e.getSource().getEntity() instanceof ServerPlayer p&&target instanceof Enemy){
            if(target instanceof AbstractSkeleton&&target.getPersistentData().getBoolean("tnc.natural"))add(p,BONES);
            if(p.getHealth()>0&&p.getHealth()<=1&&data(p).getLong("safe")<=now(p))add(p,LAST);
        }
    }
    public static void finish(ServerPlayer p){
        add(p,COMBO);if(has(p,COMBO))data(p).putLong("opener",now(p)+120);
    }
    public static void opener(ServerPlayer p){
        var n=data(p);
        if(has(p,COMBO)&&n.getLong("opener")>now(p)&&ready(p,"combo_cd",160)){
            n.remove("opener");p.heal(p.getMaxHealth()*.05f);
        }
    }
    public static void thrown(ServerPlayer p,LivingEntity target,double range){
        if(range>=12&&target instanceof Enemy)unique(p,THROW,target.getStringUUID());
    }

    public static void quake(VolcanicTortoiseEntity boss,net.minecraft.server.level.ServerLevel l,
            net.minecraft.world.phys.Vec3 center,float yaw,int tick){
        int warning=VolcanicTortoiseEntity.QUAKE_HIT_TICK;
        int end=warning+VolcanicTortoiseEntity.QUAKE_RING_TICKS;
        if(tick>warning&&tick!=end)return;
        for(var p:l.players()){
            if(p.isSpectator()||p.distanceToSqr(center)>32*32)continue;
            var n=data(p);String id=boss.getStringUUID();
            double x=p.getX()-center.x,z=p.getZ()-center.z;
            boolean inside=com.tnc.tnc.boss.fire.TortoiseQuake.contains(x,z,yaw,.3);
            if(tick<warning&&inside&&Math.abs(p.getY()-center.y)<4){
                if(!id.equals(n.getString("turtle"))){
                    n.putString("turtle",id);n.remove("quakeFailed");progress(p,QUAKE,0);
                }
                n.putInt("wave",boss.quakeWaveStart());
                if(has(p,QUAKE)){
                    n.putLong("escape",now(p)+5);
                    double angle=Math.atan2(-x,z)-Math.toRadians(yaw);
                    double side=Math.toRadians(yaw)+Math.copySign(Math.PI/2,Math.sin(angle));
                    double dir=net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(side)-p.getYRot());
                    hint(p,"地震  "+(Math.abs(dir)<45?"↑":Math.abs(dir)>135?"↓":dir>0?"→":"←")+"  向侧方撤离");
                }
            }
            if(tick==end&&n.getInt("wave")==boss.quakeWaveStart()&&id.equals(n.getString("turtle"))
                &&!inside&&!n.getBoolean("quakeFailed"))add(p,QUAKE);
        }
    }
    public static void quakeHit(VolcanicTortoiseEntity boss,LivingEntity v){
        if(v instanceof ServerPlayer p){
            data(p).putString("turtle",boss.getStringUUID());data(p).putBoolean("quakeFailed",true);
            progress(p,QUAKE,0);
        }
    }
}
