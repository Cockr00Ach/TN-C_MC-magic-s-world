package com.tnc.tnc.world.ink;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import static com.tnc.tnc.world.ink.InkScrollRules.*;

/** Owned by a single encounter. Only the completed landscape survives a restart. */
final class InkScroll {
    private static final class Mark {
        int value,age=-1;
        long next;
        Vec3 origin=Vec3.ZERO;
    }
    private final Map<UUID,Mark> marks=new HashMap<>();
    private int echoClock;
    private Vec3 mural,source=Vec3.ZERO;
    private float yaw;
    private long wonAt=Long.MIN_VALUE;
    void save(CompoundTag n){
        if(mural==null)return;
        n.putDouble("scrollX",mural.x);n.putDouble("scrollZ",mural.z);
    }
    void load(CompoundTag n){
        if(n.contains("scrollX"))mural=new Vec3(n.getDouble("scrollX"),0,n.getDouble("scrollZ"));
    }
    void clear(){marks.clear();echoClock=0;}
    void fallen(Entity boss,int phase,Vec3 anchor){
        clear();source=boss.position();yaw=boss.getYRot();
        if(phase==3){mural=anchor;wonAt=boss.level().getGameTime();}
    }
    void hit(ServerPlayer player,float damage){
        if(!available(player)||damage<=0)return;
        long now=player.level().getGameTime();
        Mark m=marks.computeIfAbsent(player.getUUID(),id->new Mark());
        if(m.age>=0||now<m.next)return;
        m.value=stain(m.value,damage);m.next=now+10;
    }
    private static boolean available(ServerPlayer p){return p.isAlive()&&!p.isCreative()&&!p.isSpectator();}
    private static boolean restrained(ServerPlayer p){return InkRestraints.held(p)||InkDragonDread.active(p);}
    private static void advance(ServerPlayer p,Mark m,int phase,Entity boss){
        if(m.age<0){
            if(m.value<LIMIT||restrained(p))return;
            m.age=0;m.origin=p.position();
            p.displayClientMessage(Component.literal("墨满 · 踏入白圈，或脱离墨阵"),true);
        }else if(m.age<WARNING&&restrained(p)){
            m.age=-1;return; // redraw at the new location, with a full warning, after release
        }else if(++m.age==WARNING){
            Vec3 v=p.position().subtract(m.origin);
            if(boss instanceof net.minecraft.world.entity.LivingEntity caster && exposed(phase,v.x,v.z))
                p.hurt(caster.damageSources().mobAttack(caster),6+phase*2);
            else p.displayClientMessage(Component.literal("踏白 · 墨散"),true);
            m.value=0;
        }else if(m.age>=WARNING+AFTER){m.age=-1;m.next=p.level().getGameTime()+40;}
    }
    void tick(ServerLevel level,int phase,int pending,int intro,Vec3 anchor,Entity boss,boolean immediate){
        long now=level.getGameTime();
        int victory=mural==null?-1:wonAt==Long.MIN_VALUE?FINALE:(int)Math.min(FINALE,now-wonAt);
        if(phase==0&&!immediate&&(mural==null||now%20!=0))return;
        boolean fighting=phase>0&&intro==0&&pending==0&&boss!=null&&boss.isAlive();
        if(fighting&&boss instanceof InkCelestialDragonEntity dragon && ++echoClock>=260 && dragon.inkMove()==0){
            var target=level.players().stream().filter(p->available(p)&&!restrained(p)&&p.distanceToSqr(anchor)<192*192)
                    .min(Comparator.comparingDouble(dragon::distanceToSqr)).orElse(null);
            if(target!=null){
                Vec3 side=Vec3.directionFromRotation(0,target.getYRot()+65);
                InkCranePhantomEntity.echo(dragon,target,target.position().add(side.scale(24)).add(0,8,0));
                InkTigerEffectEntity.echo(dragon,target,target.position().subtract(side.scale(28)).add(0,1,0));
                target.displayClientMessage(Component.literal("画中走兽 · 鹤先，虎后"),true);
                echoClock=0;
            }
        }
        for(var player:level.players()){
            boolean inside=phase>0&&player.distanceToSqr(anchor)<256*256;
            if(!inside||!available(player))marks.remove(player.getUUID());
            var m=marks.get(player.getUUID());
            if(fighting&&m!=null&&!immediate)advance(player,m,phase,boss);
            if(!immediate&&now%5!=0&&(m==null||m.age!=0&&m.age!=WARNING))continue;
            if(!inside&&!immediate&&(mural==null||player.position().subtract(mural).horizontalDistanceSqr()>320*320))continue;
            InkEncounterNetwork.scroll(player,new InkEncounterNetwork.Scroll(inside?phase:0,inside?pending:0,anchor,source,
                    m==null?0:m.value,m==null?-1:m.age,m==null?Vec3.ZERO:m.origin,
                    phase>0?-1:victory,mural==null?Vec3.ZERO:mural,yaw));
        }
        if(now%100==0)marks.keySet().removeIf(id->level.getPlayerByUUID(id)==null);
    }
}
