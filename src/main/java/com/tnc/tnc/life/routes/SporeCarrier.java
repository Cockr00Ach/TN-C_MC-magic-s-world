package com.tnc.tnc.life.routes;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.*;
import net.minecraftforge.eventbus.api.IEventBus;

/** Local workshop encounter. No vanilla target goals, terrain edits or infection. */
public final class SporeCarrier extends Monster {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"tnc");
    static final RegistryObject<EntityType<SporeCarrier>> TYPE=TYPES.register("spore_carrier",()->
        EntityType.Builder.of(SporeCarrier::new,MobCategory.MONSTER).sized(1.32f,1.36f).clientTrackingRange(8).build("tnc:spore_carrier"));
    private static final EntityDataAccessor<Integer> INHALE=SynchedEntityData.defineId(SporeCarrier.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN=SynchedEntityData.defineId(SporeCarrier.class,EntityDataSerializers.BOOLEAN);
    private UUID keeper;
    private BlockPos home;
    private long expires;
    private int rest=30,openTicks;
    private Vec3 aim=Vec3.ZERO;

    static void register(IEventBus bus){
        TYPES.register(bus);
        bus.addListener((net.minecraftforge.event.entity.EntityAttributeCreationEvent e)->
            e.put(TYPE.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,44)
            .add(Attributes.MOVEMENT_SPEED,.235).add(Attributes.KNOCKBACK_RESISTANCE,.4).build()));
    }
    private SporeCarrier(EntityType<? extends SporeCarrier> type,Level l){super(type,l);xpReward=0;}
    @Override protected void defineSynchedData(){
        super.defineSynchedData();entityData.define(INHALE,0);entityData.define(OPEN,false);
    }
    public int windup(){return entityData.get(INHALE);}
    public boolean exposed(){return entityData.get(OPEN);}
    @Override public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);
        if(keeper!=null&&home!=null){
            t.putUUID("WorkshopKeeper",keeper);t.putLong("WorkshopPress",home.asLong());
            t.putLong("WitherAt",expires);t.putInt("ShellOpen",openTicks);
        }
    }
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);
        if(!t.hasUUID("WorkshopKeeper"))return;
        keeper=t.getUUID("WorkshopKeeper");home=BlockPos.of(t.getLong("WorkshopPress"));
        expires=t.getLong("WitherAt");openTicks=t.getInt("ShellOpen");entityData.set(OPEN,openTicks>0);
    }
    @Override public void die(DamageSource source){
        super.die(source);
        if(isDeadOrDying()&&dead&&keeper!=null&&level() instanceof ServerLevel l&&!getPersistentData().getBoolean("SporePaid")){
            getPersistentData().putBoolean("SporePaid",true);
            RouteProgress.awardOwner(l,keeper,"workshop/hold_line");
            if(exposed()&&l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT))
                spawnAtLocation(RouteContent.item("spore_film"));
        }
    }
    static boolean appear(ServerLevel l,List<RouteNodeEntity> nodes){
        if(l.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL||!l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING))return false;
        RouteNodeEntity press=null;
        for(var n:nodes)if(n.kind()==RouteKind.PULSE_PRESS){
            if(n.getPersistentData().getLong("SporeQuietUntil")>l.getGameTime())return false;
            if(press==null||n.inRate>press.inRate)press=n;
        }
        if(press==null)return false;
        var p=l.getServer().getPlayerList().getPlayer(press.owner);
        var base=press.getBlockPos();
        if(p==null||p.serverLevel()!=l||!base.closerToCenterThan(p.position(),24)||p.isSpectator())return false;
        var m=TYPE.get().create(l);
        if(m==null)return false;
        for(int i=0;i<36;i++){
            double angle=i*2.39996;
            int r=6+i%4;
            var pos=base.offset((int)Math.round(Math.cos(angle)*r),i/12==0?0:i/12==1?1:-1,(int)Math.round(Math.sin(angle)*r));
            if(!l.hasChunksAt(pos.offset(-1,-1,-1),pos.offset(1,2,1))||!l.getWorldBorder().isWithinBounds(pos)
                ||!GardenGuard.domain(l,base,pos,press.owner)||pos.closerToCenterThan(p.position(),4)
                ||!l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),net.minecraft.core.Direction.UP))continue;
            m.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            if(!l.noCollision(m)||l.containsAnyLiquid(m.getBoundingBox()))continue;
            m.keeper=press.owner;m.home=base;m.expires=l.getGameTime()+2400;
            m.getPersistentData().putBoolean("TncThornSnare",true);
            m.setPersistenceRequired();
            if(!l.addFreshEntity(m))return false;
            for(var n:nodes)if(n.kind()==RouteKind.PULSE_PRESS){
                n.getPersistentData().putLong("SporeQuietUntil",l.getGameTime()+4800);n.setChanged();
            }
            l.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,m.getX(),m.getY()+1,m.getZ(),32,.6,.5,.6,.01);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("§6孢子寄生兽 · 侧移避开喷吐，绕后击破红色腹囊"),true);
            return true;
        }
        return false;
    }
    public void pierceShell(){crack();openTicks=100;}
    private void crack(){
        if(!(level() instanceof ServerLevel l)||exposed())return;
        openTicks=100;entityData.set(OPEN,true);entityData.set(INHALE,0);rest=100;
        navigation.stop();
        l.playSound(null,blockPosition(),SoundEvents.TURTLE_EGG_BREAK,SoundSource.HOSTILE,1,.75f);
        l.sendParticles(ParticleTypes.WAX_OFF,getX(),getY()+.8,getZ(),18,.5,.2,.5,.06);
    }
    void bindShot(){crack();if(getPersistentData().getLong("RootImmune")>level().getGameTime())return;addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,40,4));}
    @Override public boolean hurt(DamageSource src,float amount){
        if(!level().isClientSide&&!exposed()&&amount>0&&src.getEntity() instanceof LivingEntity a){
            Vec3 front=windup()>0?aim:getLookAngle().multiply(1,0,1).normalize();
            Vec3 dir=a.position().subtract(position()).multiply(1,0,1).normalize();
            if(front.dot(dir)<-.5)crack();else amount*=.35f;
        }
        return super.hurt(src,amount);
    }
    @Override protected void customServerAiStep(){
        var l=(ServerLevel)level();
        if(keeper==null||l.getGameTime()>=expires||!l.hasChunkAt(home)
            ||!(l.getBlockEntity(home) instanceof RouteNodeEntity n)||n.kind()!=RouteKind.PULSE_PRESS
            ||!keeper.equals(n.owner)||!home.closerToCenterThan(position(),19)){
            discard();return;
        }
        if(openTicks>0&&--openTicks==0)entityData.set(OPEN,false);
        var p=l.getServer().getPlayerList().getPlayer(keeper);
        if(p==null||p.serverLevel()!=l||!p.isAlive()||p.isCreative()||p.isSpectator()||!home.closerToCenterThan(p.position(),16)){
            navigation.stop();entityData.set(INHALE,0);return;
        }
        if(rest>0){rest--;return;}
        if(windup()==0){
            if(tickCount%10!=0)return;
            if(!GardenGuard.domain(l,home,p.blockPosition(),keeper)||!GardenGuard.domain(l,home,blockPosition(),keeper)){navigation.stop();return;}
            if(distanceToSqr(p)>49||!hasLineOfSight(p)){navigation.moveTo(p,1);return;}
            navigation.stop();aim=p.position().subtract(position()).multiply(1,0,1).normalize();
            if(aim.lengthSqr()<.5)return;
            float yaw=(float)Math.toDegrees(Math.atan2(-aim.x,aim.z));
            setYRot(yaw);setYHeadRot(yaw);setYBodyRot(yaw);
            l.playSound(null,blockPosition(),SoundEvents.BEE_LOOP_AGGRESSIVE,SoundSource.HOSTILE,.65f,.6f);
        }
        int frame=windup()+1;
        if(frame%5==0){
            for(float angle:new float[]{-.56f,0,.56f}){
                var v=position().add(aim.yRot(angle).scale(frame/7.5));
                l.sendParticles(ParticleTypes.COMPOSTER,v.x,v.y+.2,v.z,3,.08,.08,.08,.01);
            }
        }
        if(frame<60){entityData.set(INHALE,frame);return;}
        entityData.set(INHALE,0);rest=45;
        if(!GardenGuard.domain(l,home,p.blockPosition(),keeper)||!GardenGuard.domain(l,home,blockPosition(),keeper))return;
        for(int i=-5;i<=5;i++){
            var v=aim.yRot(i*.112f);
            l.sendParticles(ParticleTypes.SNEEZE,getX(),getY()+.85,getZ(),0,v.x,.02,v.z,.54);
        }
        for(int i=1;i<=8;i++){
            var at=BlockPos.containing(position().add(aim.scale(i)).add(0,.85,0));
            if(!l.hasChunkAt(at)||GardenTactics.intercept(l,at,p))break;
            var tank=com.tnc.tnc.arcana.BloomVat.locate(l,at);
            if(tank!=null){tank.guardSpores(keeper);break;}
            if(!l.getBlockState(at).getCollisionShape(l,at).isEmpty())break;
        }
        Vec3 dir=p.position().subtract(position()).multiply(1,0,1).normalize();
        if(distanceToSqr(p)<=64&&hasLineOfSight(p)&&dir.dot(aim)>=Math.cos(.56)&&!ShellNut.shield(l,this,p)&&p.hurt(damageSources().mobAttack(this),6))
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,45,0));
    }
}
