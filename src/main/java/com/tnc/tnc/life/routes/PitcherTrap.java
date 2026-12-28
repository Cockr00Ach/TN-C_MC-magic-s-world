package com.tnc.tnc.life.routes;

import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.effect.*;
import net.minecraft.sounds.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import java.util.Set;

@Mod.EventBusSubscriber(modid="tnc")
public final class PitcherTrap {
    private record Capture(Mob prey,RouteNodeEntity pod){}
    private static final ThreadLocal<Capture> CURRENT=new ThreadLocal<>();
    private static final Set<EntityType<?>> SMALL=Set.of(EntityType.ZOMBIE,EntityType.SKELETON,EntityType.HUSK,
        EntityType.STRAY,EntityType.SPIDER,EntityType.CAVE_SPIDER,EntityType.CREEPER);
    @SubscribeEvent public static void born(MobSpawnEvent.FinalizeSpawn e){
        if(e.getSpawnType()==MobSpawnType.NATURAL&&SMALL.contains(e.getEntity().getType()))
            e.getEntity().getPersistentData().putBoolean("TncWildPrey",true);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void drops(LivingDropsEvent e){
        Capture c=CURRENT.get();
        if(c==null||e.getEntity()!=c.prey()||c.pod().isRemoved())return;
        var inv=c.pod().inventory;
        // Let any overflow continue through Forge's normal drop pathway.
        e.getDrops().removeIf(d->{
            ItemStack rest=inv.addItem(d.getItem());
            if(rest.isEmpty())return true;
            d.setItem(rest);return false;
        });
    }
    @SubscribeEvent public static void experience(LivingExperienceDropEvent e){
        var c=CURRENT.get();
        if(c!=null&&c.prey()==e.getEntity())e.setDroppedExperience(0);
    }
    static boolean safe(Mob m){
        return SMALL.contains(m.getType())&&!m.isPersistenceRequired()&&!m.hasCustomName()&&m.getTags().isEmpty()
            &&m.getMaxHealth()<=32&&m.getKillCredit()==null&&!m.getPersistentData().hasUUID("CaptureOwner")
            &&m.getPersistentData().getBoolean("TncWildPrey");
    }
    static void run(ServerLevel l,RouteNodeEntity nest,RouteNodeEntity pod){
        long now=l.getGameTime();var t=pod.getPersistentData();
        if(t.contains("MealEnd")){
            if(t.getLong("MealEnd")>now)return;
            t.remove("MealEnd");
            if(t.getLong("MealNest")==nest.getBlockPos().asLong())nest.receive(3);
            t.remove("MealNest");pod.setChanged();
            l.sendBlockUpdated(pod.getBlockPos(),pod.getBlockState(),pod.getBlockState(),2);
            l.playSound(null,pod.getBlockPos(),SoundEvents.ITEM_PICKUP,SoundSource.BLOCKS,.5f,.65f);
            return;
        }
        if(t.getLong("ReadyAt")>now||nest.mana<3||!pod.inventory.isEmpty()||CURRENT.get()!=null)return;
        var pos=pod.getBlockPos();
        for(var m:l.getEntitiesOfClass(Mob.class,new AABB(pos).inflate(.13,0,.13),e->GardenGuard.hostile(l,nest,e))){
            if(!safe(m)||m.invulnerableTime>0)continue;
            if(m.getHealth()>12){
                if(!nest.spend(3))return;
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20,5));
                t.putLong("ReadyAt",now+60);pod.setChanged();return;
            }
            if(!nest.spend(12))continue;
            CURRENT.set(new Capture(m,pod));
            try{m.hurt(l.damageSources().magic(),40);}finally{CURRENT.remove();}
            if(!m.isDeadOrDying()){nest.receive(12);return;}
            t.putLong("MealEnd",now+160);t.putLong("ReadyAt",now+360);
            t.putLong("MealNest",nest.getBlockPos().asLong());
            pod.setChanged();l.sendBlockUpdated(pos,pod.getBlockState(),pod.getBlockState(),2);
            l.playSound(null,pos,SoundEvents.GENERIC_EAT,SoundSource.BLOCKS,.8f,.6f);return;
        }
    }
    static void open(ServerPlayer p,RouteNodeEntity pod){
        if(pod.getPersistentData().getLong("MealEnd")>p.level().getGameTime()){
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("花萼闭合 · 等待消化或母巢重新连根"),true);return;
        }
        boolean empty=pod.inventory.isEmpty();
        for(int i=0;i<9;i++){
            var s=pod.inventory.getItem(i);
            if(!s.isEmpty()){int count=s.getCount();p.getInventory().add(s);if(s.getCount()<count)RouteProgress.award(p,"workshop/loot");}
        }
        pod.inventory.setChanged();
        p.displayClientMessage(net.minecraft.network.chat.Component.literal(empty?"花萼空置 · "+pod.status:
            pod.inventory.isEmpty()?"已取回战利品":"背包已满，余物仍在花中"),true);
    }
}
