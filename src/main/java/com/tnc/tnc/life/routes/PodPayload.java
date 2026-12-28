package com.tnc.tnc.life.routes;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import java.util.Comparator;

enum PodPayload {
    BASIC("",6),PIERCE("piercing_seed",8),SNARE("snaring_seed",8),MIST("mist_seed",10);
    final String id;
    final int cost;
    PodPayload(String id,int cost){this.id=id;this.cost=cost;}
    static PodPayload ammo(ItemStack s){
        for(var a:values())if(a!=BASIC&&s.is(RouteContent.item(a.id)))return a;
        return BASIC;
    }
    static boolean load(ServerPlayer p,RouteNodeEntity pod,InteractionHand hand){
        var held=p.getItemInHand(hand);var stored=pod.inventory.getItem(0);
        if(held.isEmpty()&&p.isShiftKeyDown()){
            var back=pod.inventory.removeItemNoUpdate(0);
            if(!back.isEmpty()&&!p.getInventory().add(back))p.drop(back,false);
            pod.setChanged();return true;
        }
        if(ammo(held)==BASIC)return false;
        if(!stored.isEmpty()&&!ItemStack.isSameItemSameTags(stored,held)){
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("潜行空手取回原来的种弹"),true);return true;
        }
        int qty=Math.min(held.getCount(),32-stored.getCount());
        if(qty>0){
            if(stored.isEmpty())pod.inventory.setItem(0,held.copyWithCount(qty));else stored.grow(qty);
            if(!p.isCreative())held.shrink(qty);
            pod.setChanged();
        }
        p.displayClientMessage(pod.inventory.getItem(0).getHoverName().copy().append(" × "+pod.inventory.getItem(0).getCount()+" / 32"),true);
        return true;
    }
    static boolean clear(ServerLevel l,Vec3 from,Vec3 to,Mob m){
        return l.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,m)).getType()==HitResult.Type.MISS;
    }
    void hit(ServerLevel l,RouteNodeEntity nest,RouteNodeEntity pod,Mob mob,GardenGuard.Flight shot){
        if(mob instanceof SporeCarrier carrier)carrier.bindShot();
        if(this==MIST){
            pod.cloud=shot.end();pod.cloudAt=l.getGameTime();return;
        }
        mob.hurt(l.damageSources().magic(),this==PIERCE?8:this==SNARE?3:6);
        if(this==SNARE&&mob.isAlive()&&mob.getPersistentData().getLong("RootImmune")<=l.getGameTime()){
            int slow=mob.getMaxHealth()>80||!mob.canChangeDimensions()?1:5;
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,40,slow));
            mob.getPersistentData().putLong("RootImmune",l.getGameTime()+120);
        }
        if(this!=PIERCE)return;
        Vec3 origin=shot.end(),axis=origin.subtract(shot.start()).multiply(1,0,1).normalize();
        Vec3 end=origin.add(axis.scale(5));
        var line=new AABB(origin,end).inflate(.35);
        l.getEntitiesOfClass(Mob.class,line,e->e!=mob&&GardenGuard.hostile(l,nest,e)
            &&e.getBoundingBox().inflate(.25).clip(origin,end).isPresent()
            &&clear(l,origin,e.getBoundingBox().getCenter(),e)).stream()
            .min(Comparator.comparingDouble(e->e.distanceToSqr(origin))).ifPresent(e->{
                e.hurt(l.damageSources().magic(),4);
                for(int i=1;i<=8;i++){
                    var v=origin.lerp(e.getBoundingBox().getCenter(),i/8d);
                    l.sendParticles(ParticleTypes.CRIT,v.x,v.y,v.z,1,0,0,0,0);
                }
            });
    }
    static void mist(ServerLevel l,RouteNodeEntity pod){
        if(pod.cloud==null)return;
        long elapsed=l.getGameTime()-pod.cloudAt;
        if(elapsed<0||elapsed>80){pod.cloud=null;return;}
        if(elapsed%5!=0)return;
        var at=pod.cloud;
        l.sendParticles(ParticleTypes.SNEEZE,at.x,at.y,at.z,8,.78,.24,.78,.01);
        if(elapsed%20!=0)return;
        var pos=net.minecraft.core.BlockPos.of(pod.getPersistentData().getLong("GuardBase"));
        if(!l.hasChunkAt(pos)||!(l.getBlockEntity(pos) instanceof RouteNodeEntity nest)||nest.kind()!=RouteKind.NEST
            ||!nest.mayUseOwner(pod.owner)||pos.distSqr(pod.getBlockPos())>144)return;
        for(var e:l.getEntitiesOfClass(Mob.class,new AABB(at,at).inflate(2),m->!m.isInvertedHealAndHarm()&&GardenGuard.hostile(l,nest,m))){
            if(e.getBoundingBox().getCenter().distanceToSqr(at)>4||e.getPersistentData().getLong("NextPodMist")>l.getGameTime()
                ||!clear(l,at,e.getBoundingBox().getCenter(),e))continue;
            e.getPersistentData().putLong("NextPodMist",l.getGameTime()+20);
            e.hurt(l.damageSources().magic(),2);
        }
    }
}
