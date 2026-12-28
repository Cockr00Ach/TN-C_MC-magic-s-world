package com.tnc.tnc.life.routes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import com.tnc.tnc.home.HousingService;

/** Short range, owner-bound guardians. No forced chunks and no item or energy capability on pods. */
final class GardenGuard {
    record Flight(Vec3 start,Vec3 end,UUID target,long tick){}
    static boolean domain(ServerLevel l,BlockPos a,BlockPos b,UUID id){
        if(!l.hasChunkAt(b)||!RouteAccess.allowed(l,b,id))return false;
        var plot=HousingService.ownedAt(l,a);var dest=HousingService.ownedAt(l,b);
        return plot==null?dest==null:dest!=null&&plot.id().equals(dest.id());
    }
    static boolean hostile(ServerLevel l,RouteNodeEntity nest,LivingEntity e){
        if(!(e instanceof Mob m)||!(m instanceof Enemy)||!m.isAlive()||m.isInvulnerable()||m.isNoAi()
                ||m instanceof OwnableEntity||m.isPassenger()||m.isVehicle()||m.isLeashed()
                ||m.getPersistentData().hasUUID("CageOwner")||m.getPersistentData().contains("CagePos")
                ||!nest.getBlockPos().closerToCenterThan(m.position(),16))return false;
        var owner=l.getServer().getPlayerList().getPlayer(nest.owner);
        if(m.getTeam()!=null&&(owner==null||m.isAlliedTo(owner)||owner.isAlliedTo(m)))return false;
        if(owner!=null&&(m.isAlliedTo(owner)||owner.isAlliedTo(m)))return false;
        if(m instanceof NeutralMob&&!(m.getTarget() instanceof net.minecraft.world.entity.player.Player))return false;
        return domain(l,nest.getBlockPos(),m.blockPosition(),nest.owner);
    }
    static List<RouteNodeEntity> linked(ServerLevel l,RouteNodeEntity nest){
        var list=new ArrayList<RouteNodeEntity>();
        var center=nest.getBlockPos();
        for(var pos:RouteNetwork.positions(l)){
            if(pos.distSqr(center)>144||!l.hasChunkAt(pos)||!(l.getBlockEntity(pos) instanceof RouteNodeEntity n)
                ||n.kind()!=RouteKind.MORTAR&&n.kind()!=RouteKind.SHELL_NUT&&n.kind()!=RouteKind.TRAP||!nest.owner.equals(n.owner)||!domain(l,center,pos,nest.owner))continue;
            var tag=n.getPersistentData();
            if(tag.contains("GuardBase")){
                var old=BlockPos.of(tag.getLong("GuardBase"));
                if(!center.equals(old)&&(!l.hasChunkAt(old)||l.getBlockEntity(old) instanceof RouteNodeEntity prior&&prior.kind()==RouteKind.NEST
                    &&nest.owner.equals(prior.owner)&&old.distSqr(pos)<=144))continue;
            }
            list.add(n);
        }
        list.sort(Comparator.<RouteNodeEntity>comparingInt(n->n.getPersistentData().getBoolean("Claimed")?0:1)
            .thenComparingDouble(n->n.getBlockPos().distSqr(center)).thenComparing(RouteNodeEntity::getBlockPos));
        if(list.size()>4)list.subList(4,list.size()).clear();
        for(var n:list){
            var data=n.getPersistentData();
            if(!data.getBoolean("Claimed")||data.getLong("GuardBase")!=center.asLong()){
                data.putLong("GuardBase",center.asLong());data.putBoolean("Claimed",true);n.setChanged();
            }
        }
        return list;
    }
    static void run(ServerLevel l,RouteNodeEntity nest){
        var pods=linked(l,nest);
        GardenTactics.tick(l,nest,pods);
        nest.status="守卫母巢 · "+pods.size()+"/4";
        for(var pod:pods){
            if(pod.kind()==RouteKind.TRAP){pod.status="已连根 · 等待猎物";pod.trapLinkUntil=l.getGameTime()+20;PitcherTrap.run(l,nest,pod);continue;}
            if(pod.kind()==RouteKind.SHELL_NUT){ShellNut.mend(l,nest,pod);continue;}
            pod.status="已连根 · 警戒中";
            var ammo=pod.inventory.getItem(0);
            var payload=PodPayload.ammo(ammo);
            if(payload==PodPayload.MIST&&pod.cloud!=null)continue;
            if(nest.mana<payload.cost){pod.status="母巢缺魔";continue;}
            if(pod.flight!=null||pod.getPersistentData().getLong("NextPod")>l.getGameTime())continue;
            Vec3 from=Vec3.atCenterOf(pod.getBlockPos()).add(0,.48,0);
            var targets=l.getEntitiesOfClass(Mob.class,new AABB(from,from).inflate(12),m->{
                double d=m.position().distanceToSqr(from);
                return d>=9&&d<=144&&hostile(l,nest,m);
            });
            targets.sort(Comparator.<Mob>comparingInt(m->m.getPersistentData().getBoolean("TncThornSnare")?0:1)
                .thenComparingDouble(m->m.position().distanceToSqr(from)));
            for(var m:targets){
                var shot=new Flight(from,m.getBoundingBox().getCenter(),m.getUUID(),l.getGameTime());
                if(!clear(l,shot,m,0,12)){pod.status="弹道受阻";continue;}
                if(!nest.spend(payload.cost))break;
                if(payload!=PodPayload.BASIC)ammo.shrink(1);
                pod.payload=payload;
                pod.flight=shot;pod.status="发射 · "+payload.cost+" M";
                pod.getPersistentData().putLong("NextPod",l.getGameTime()+40);pod.setChanged();
                l.playSound(null,pod.getBlockPos(),net.minecraft.sounds.SoundEvents.SLIME_JUMP,net.minecraft.sounds.SoundSource.BLOCKS,.65f,1.5f);
                break;
            }
        }
    }
    static Vec3 at(Flight shot,int tick){
        double t=tick/12.0;
        return shot.start.lerp(shot.end,t).add(0,8*t*(1-t),0);
    }
    static boolean clear(ServerLevel l,Flight shot,Mob mob,int first,int last){
        for(int i=first;i<last;i++){
            var a=at(shot,i);var b=at(shot,i+1);
            if(!l.hasChunkAt(BlockPos.containing(a))||!l.hasChunkAt(BlockPos.containing(b))
                ||l.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob)).getType()!=HitResult.Type.MISS)return false;
        }
        return true;
    }
    static void advance(ServerLevel l,RouteNodeEntity pod){
        PodPayload.mist(l,pod);
        var shot=pod.flight;if(shot==null)return;
        int step=(int)(l.getGameTime()-shot.tick);
        if(step==0)return;
        if(step<0||step>12||!(l.getEntity(shot.target) instanceof Mob mob)||!clear(l,shot,mob,step-1,step)){
            pod.flight=null;return;
        }
        var v=at(shot,step);
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER,v.x,v.y,v.z,2,.045,.045,.045,0);
        l.sendParticles(ParticleTypes.CRIT,v.x,v.y,v.z,2,.04,.04,.04,.02);
        if(step<12)return;
        pod.flight=null;
        var home=BlockPos.of(pod.getPersistentData().getLong("GuardBase"));
        if(l.hasChunkAt(home)&&l.getBlockEntity(home) instanceof RouteNodeEntity n&&n.kind()==RouteKind.NEST
            &&n.mayUseOwner(pod.owner)&&hostile(l,n,mob)&&mob.getBoundingBox().inflate(.28).contains(v))
        {
            pod.payload.hit(l,n,pod,mob,shot);
            if(GardenTactics.burst(l,pod)){
                int extra=0;
                for(var e:l.getEntitiesOfClass(Mob.class,new AABB(v,v).inflate(3),e->e!=mob&&hostile(l,n,e))){
                    if(!clear(l,new Flight(shot.start(),e.getBoundingBox().getCenter(),e.getUUID(),0),e,0,12))continue;
                    e.hurt(l.damageSources().magic(),4);if(++extra==2)break;
                }
            }
        }
    }
}
