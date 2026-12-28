package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.Mob;
import static com.tnc.tnc.life.routes.RouteContent.item;

final class GardenTactics {
    static boolean use(ServerPlayer p,RouteNodeEntity n,InteractionHand h){
        var l=p.serverLevel();var t=n.getPersistentData();var held=p.getItemInHand(h);var b=n.getBlockPos();
        if(n.kind()==RouteKind.NEST){
            if(held.is(item("crown_heart"))){
                if(!t.getBoolean("Heart")){
                    if(!p.isCreative())held.shrink(1);t.putBoolean("Heart",true);n.setChanged();
                }
                CrownTrial.say(p,"心核已就位 · 潜行手持木棍右击一株守卫强化十秒");return true;
            }
            if(held.is(Items.TARGET)){
                int mode=Math.floorMod(t.getInt("TestWave"),3);String[] waves={"荆棘","寄生兽","普通怪群"};
                if(p.isShiftKeyDown()){mode=(mode+1)%3;t.putInt("TestWave",mode);n.setChanged();CrownTrial.say(p,"演练 · "+waves[mode]);return true;}
                var targets=l.getEntitiesOfClass(com.tnc.tnc.warrior.TestDummyEntity.class,new AABB(b).inflate(16));
                if(targets.isEmpty()||!n.spend(4)){CrownTrial.say(p,"附近需要测试木桩与4 M");return true;}
                int count=0,cost=0;
                for(var pod:GardenGuard.linked(l,n)){
                    if(pod.kind()!=RouteKind.MORTAR)continue;
                    var a=Vec3.atCenterOf(pod.getBlockPos()).add(0,.48,0);
                    for(var dummy:targets){
                        var end=dummy.getBoundingBox().getCenter();double dist=a.distanceTo(end);
                        if(dist<3||dist>12||!GardenGuard.clear(l,new GardenGuard.Flight(a,end,dummy.getUUID(),l.getGameTime()),dummy,0,12))continue;
                        for(int i=0;i<12;i++){
                            var v=GardenGuard.at(new GardenGuard.Flight(a,end,dummy.getUUID(),0),i);
                            l.sendParticles(ParticleTypes.HAPPY_VILLAGER,v.x,v.y,v.z,1,0,0,0,0);
                        }
                        count++;cost+=PodPayload.ammo(pod.inventory.getItem(0)).cost*(mode+1);break;
                    }
                }
                if(count>0)RouteProgress.award(p,"workshop/drill");
                CrownTrial.say(p,waves[mode]+" · 可命中炮位 "+count+" · "+(mode+1)+"轮预计 "+cost+" M · 演练消耗4 M");return true;
            }
            return false;
        }
        if(n.kind()!=RouteKind.MORTAR&&n.kind()!=RouteKind.SHELL_NUT&&n.kind()!=RouteKind.TRAP)return false;
        if(n.kind()==RouteKind.SHELL_NUT&&held.is(item("vine_sinew"))){
            for(var d:Direction.Plane.HORIZONTAL)for(int i=2;i<=3;i++){
                var other=b.relative(d,i);
                if(!l.hasChunkAt(other)||!(l.getBlockEntity(other) instanceof RouteNodeEntity m)||m.kind()!=RouteKind.SHELL_NUT||!m.mayUse(p))continue;
                if(t.contains("Wall")&&t.getLong("Wall")==other.asLong()){CrownTrial.say(p,"此处已经结网");return true;}
                if(!p.isCreative())held.shrink(1);
                t.putLong("Wall",other.asLong());m.getPersistentData().putLong("Wall",b.asLong());n.setChanged();m.setChanged();
                RouteProgress.award(p,"workshop/wall");CrownTrial.say(p,"树墙已结网 · 请将两端连入同一母巢");return true;
            }
            CrownTrial.say(p,"同一高度直线相距两至三格，种下第二颗坚果");return true;
        }
        if(!held.is(Items.STICK)||!p.isShiftKeyDown())return false;
        var pos=BlockPos.of(t.getLong("GuardBase"));
        if(!l.hasChunkAt(pos)||!(l.getBlockEntity(pos) instanceof RouteNodeEntity nest)||nest.kind()!=RouteKind.NEST||!nest.mayUse(p)
            ||!nest.getPersistentData().getBoolean("Heart")||!GardenGuard.linked(l,nest).contains(n)){CrownTrial.say(p,"未连接装有心核的母巢");return true;}
        var data=nest.getPersistentData();long now=l.getGameTime();
        if(data.getLong("HeartReady")>now){CrownTrial.say(p,"心核冷却 · "+((data.getLong("HeartReady")-now+19)/20)+"秒");return true;}
        data.putLong("HeartReady",now+2400);t.putLong("Burst",now+200);n.setChanged();nest.setChanged();
        CrownTrial.say(p,"孢冠共鸣 · 十秒");return true;
    }
    static boolean burst(ServerLevel l,RouteNodeEntity n){return n.getPersistentData().getLong("Burst")>l.getGameTime();}
    static void tick(ServerLevel l,RouteNodeEntity nest,List<RouteNodeEntity> pods){
        long now=l.getGameTime();
        for(var n:pods){
            var b=n.getBlockPos();var t=n.getPersistentData();
            if(burst(l,n)){
                l.sendParticles(ParticleTypes.END_ROD,b.getX()+.5,b.getY()+1,b.getZ()+.5,8,.3,.1,.3,.02);
                if(n.kind()==RouteKind.TRAP&&nest.mana>=12)
                    for(var m:l.getEntitiesOfClass(Mob.class,new AABB(b).inflate(6),m->GardenGuard.hostile(l,nest,m)&&PitcherTrap.safe(m)))
                        m.getNavigation().moveTo(b.getX()+.5,b.getY(),b.getZ()+.5,1.1);
            }
            if(n.kind()!=RouteKind.SHELL_NUT||ShellNut.hp(n)<=0)continue;
            if(burst(l,n))t.putLong("WingEnd",now+20);
            if(!t.contains("Wall"))continue;
            var end=BlockPos.of(t.getLong("Wall"));
            if(b.compareTo(end)>=0||b.distSqr(end)>9||!l.hasChunkAt(end)||!(l.getBlockEntity(end) instanceof RouteNodeEntity m)
                ||!pods.contains(m)||ShellNut.hp(m)<=0||!m.getPersistentData().contains("Wall")||m.getPersistentData().getLong("Wall")!=b.asLong())continue;
            if(t.getLong("WallUntil")<=now&&!l.getEntitiesOfClass(Mob.class,new AABB(b).inflate(8),e->GardenGuard.hostile(l,nest,e)).isEmpty())t.putLong("WallUntil",now+100);
            if(t.getLong("WallUntil")<=now||!nest.spend(4))continue;
            t.putLong("Screen",now+20);n.setChanged();
            for(int j=0;j<=10;j++){
                var v=Vec3.atCenterOf(b).lerp(Vec3.atCenterOf(end),j*.1);
                l.sendParticles(ParticleTypes.HAPPY_VILLAGER,v.x,v.y+.6,v.z,3,.04,.45,.04,.01);
            }
        }
    }
    static boolean intercept(ServerLevel l,BlockPos b,ServerPlayer p){
        for(var d:Direction.Plane.HORIZONTAL)for(int j=1;j<=3;j++){
            var a=b.relative(d,j);
            if(!l.hasChunkAt(a)||!(l.getBlockEntity(a) instanceof RouteNodeEntity n)||n.kind()!=RouteKind.SHELL_NUT||ShellNut.hp(n)<=0||!n.mayUse(p))continue;
            var t=n.getPersistentData();if(j==1&&t.getLong("WingEnd")>l.getGameTime())return true;
            if(t.getLong("Screen")<=l.getGameTime())continue;
            var e=BlockPos.of(t.getLong("Wall"));
            if(e.distSqr(a)<=9&&(e.equals(a.relative(d.getOpposite(),2))&&j<=2||e.equals(a.relative(d.getOpposite(),3)))&&l.hasChunkAt(e)&&l.getBlockEntity(e) instanceof RouteNodeEntity m&&m.kind()==RouteKind.SHELL_NUT&&m.mayUse(p)&&ShellNut.hp(m)>0)return true;
        }
        return false;
    }
}
