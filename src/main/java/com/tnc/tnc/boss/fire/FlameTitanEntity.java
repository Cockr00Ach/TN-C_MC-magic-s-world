package com.tnc.tnc.boss.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static com.tnc.tnc.boss.fire.FlameTitanMotion.*;

/** A rooted enemy. No player capability, movement modifier or permanent grab flag is ever set. */
public final class FlameTitanEntity extends Monster {
    public static final float MAX_HP=5600;
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(FlameTitanEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AGE=SynchedEntityData.defineId(FlameTitanEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FACING=SynchedEntityData.defineId(FlameTitanEntity.class,EntityDataSerializers.FLOAT);
    private static final List<EntityDataAccessor<BlockPos>> MARKS=List.of(mark(),mark(),mark());
    private static EntityDataAccessor<BlockPos> mark() {
        return SynchedEntityData.defineId(FlameTitanEntity.class,EntityDataSerializers.BLOCK_POS);
    }
    private final ServerBossEvent bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.NOTCHED_10);
    private UUID victim;
    private int pause,sequence;
    private boolean enraged;

    public FlameTitanEntity(EntityType<? extends FlameTitanEntity> type, Level level) {
        super(type,level);
        xpReward=900;
        setPersistenceRequired();
        setNoGravity(true);
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,MAX_HP)
                .add(Attributes.ATTACK_DAMAGE,24).add(Attributes.ARMOR,16)
                .add(Attributes.ARMOR_TOUGHNESS,8).add(Attributes.KNOCKBACK_RESISTANCE,1)
                .add(Attributes.MOVEMENT_SPEED,0).add(Attributes.FOLLOW_RANGE,72);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION,RISE);
        entityData.define(AGE,0);
        entityData.define(FACING,0F);
        for(var m:MARKS)entityData.define(m,BlockPos.ZERO);
    }
    public int action(){return entityData.get(ACTION);}
    public int actionTick(){return entityData.get(AGE);}
    public float facing(){return entityData.get(FACING);}
    public BlockPos vent(int i){return entityData.get(MARKS.get(i));}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canChangeDimensions(){return false;}
    @Override public void travel(Vec3 ignored){setDeltaMovement(Vec3.ZERO);}
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TitanSequence",sequence);
        tag.putFloat("TitanFacing",facing());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sequence=tag.getInt("TitanSequence");
        entityData.set(FACING,tag.getFloat("TitanFacing"));
        rest(30); // unloaded arenas never resume a grab or throw an untelegraphed fireball
    }
    @Override public void tick() {
        super.tick();
        if(!(level() instanceof ServerLevel server)||!isAlive()||isRemoved())return;
        bar.setProgress(getHealth()/getMaxHealth());
        if(isNoAi())return;
        if(!enraged && getHealth()<=getMaxHealth()*.5f) {
            enraged=true;
            bar.setColor(BossEvent.BossBarColor.YELLOW);
            sound(SoundEvents.ENDER_DRAGON_GROWL,.64F);
        }
        if(action()==REST){
            if(pause>0){pause--;return;}
            Player target=server.players().stream().filter(this::valid)
                    .min(Comparator.comparingDouble(p->distanceToSqr(p))).orElse(null);
            if(target==null){pause=10;return;}
            float yaw=(float)Math.toDegrees(Math.atan2(getX()-target.getX(),target.getZ()-getZ()));
            entityData.set(FACING,yaw);
            setYRot(yaw);
            yBodyRot=yHeadRot=yaw;
            victim=target.getUUID();
            int turn=Math.floorMod(sequence++,4);
            boolean near=distanceToSqr(target)<23*23;
            int move=switch(turn){
                case 0 -> near?GRAB:THROW;
                case 1 -> SLAM;
                case 2 -> near?GRAB:THROW;
                default -> VENTS;
            };
            if(turn==2 && near && lastOffense==GRAB)move=THROW;
            if(turn==0||turn==2)lastOffense=move;
            entityData.set(ACTION,move);
            sound(move==SLAM?SoundEvents.RAVAGER_ROAR:SoundEvents.BLAZE_AMBIENT,.62F);
            return;
        }
        int t=actionTick()+1;
        entityData.set(AGE,t);
        Player target=victim==null?null:server.getPlayerByUUID(victim);
        if(!valid(target))target=null;
        switch(action()) {
            case RISE -> {
                if(t==25||t==43||t==56)sound(SoundEvents.GENERIC_EXPLODE,.52F);
                if(t==64)sound(SoundEvents.ENDER_DRAGON_GROWL,.67F);
            }
            case GRAB -> {
                if(target==null || !grab(target,t)){rest(22);return;}
            }
            case THROW -> {
                if(t==RELEASE && target!=null) {
                    Vec3 at=world(position(),facing(),orb(t));
                    FlameTitanFireballEntity.launch(server,this,at,target.getBoundingBox().getCenter().subtract(at));
                    sound(SoundEvents.BLAZE_SHOOT,.55F);
                }
            }
            case SLAM -> slam(server,t);
            case VENTS -> vents(server,target,t);
        }
        if(t>=duration(action()))rest(enraged?9:32);
    }
    private int lastOffense;
    private void sound(SoundEvent event,float pitch) {
        level().playSound(null,blockPosition(),event,SoundSource.HOSTILE,3.8F,pitch);
    }
    private boolean valid(Player p) {
        return p!=null && p.isAlive() && !p.isRemoved() && !p.isSpectator() && !p.isCreative()
                && p.level()==level() && distanceToSqr(p)<=72*72;
    }
    private void rest(int ticks) {
        pause=ticks;
        victim=null;
        entityData.set(ACTION,REST);
        entityData.set(AGE,0);
        for(var m:MARKS)entityData.set(m,BlockPos.ZERO);
    }
    private boolean clear(Vec3 a, Vec3 b) {
        return level().clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this))
                .getType()==HitResult.Type.MISS;
    }
    public Vec3 palmPoint(int t) {
        return world(position(),facing(),hand(GRAB,t,-1).add(0,.43,.51));
    }
    private boolean grab(Player p,int t) {
        if(t<19 || t>90)return true;
        Vec3 palm=palmPoint(t),center=p.getBoundingBox().getCenter();
        double distance=palm.distanceTo(center);
        if(p.isPassenger() || !clear(center,palm) || distance>(t<CATCH?13:t==CATCH?4:3))return false;
        if(t<CATCH){
            p.setDeltaMovement(palm.subtract(center).scale(Math.min(.42,1.55/Math.max(.01,distance))));
        } else {
            Vec3 feet=palm.add(0,-p.getBbHeight()*.5,0);
            if(!level().noCollision(p,p.getBoundingBox().move(feet.subtract(p.position()))))return false;
            p.setDeltaMovement(Vec3.ZERO);
            p.teleportTo(feet.x,feet.y,feet.z);
            if(t==CATCH || t%20==0)p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,135,0,false,false));
            if(t==BURN)sound(SoundEvents.BLAZE_SHOOT,.72F);
            if(t>=BURN && (t-BURN)%10==0)burn(p,7);
            if(t==90)p.setDeltaMovement(p.position().subtract(position()).multiply(1,0,1).normalize().scale(.7));
        }
        p.fallDistance=0;
        p.hurtMarked=true;
        return true;
    }
    private void burn(Player p,float amount) {
        if(p.hurt(damageSources().mobAttack(this),amount))p.setSecondsOnFire(3);
    }
    private void slam(ServerLevel server,int t) {
        if(t<IMPACT)return;
        if(t==IMPACT)sound(SoundEvents.GENERIC_EXPLODE,.5F);
        for(var p:server.players()) {
            if(!valid(p))continue;
            Vec3 rel=p.position().subtract(position());
            if(waveHits(t,rel.horizontalDistance(),rel.y))burn(p,19);
        }
    }
    private void vents(ServerLevel server,Player target,int t) {
        for(int i=0;i<3;i++){
            int age=t-1-i*SPACING;
            if(age==0 && target!=null) {
                var point=new BlockPos(target.getBlockX(),getBlockY(),target.getBlockZ());
                entityData.set(MARKS.get(i),point);
                server.playSound(null,point,SoundEvents.FIRECHARGE_USE,SoundSource.HOSTILE,1.5F,.6F);
            }
            if(age!=WARNING || vent(i).equals(BlockPos.ZERO))continue;
            Vec3 at=Vec3.atBottomCenterOf(vent(i));
            server.playSound(null,vent(i),SoundEvents.GENERIC_EXPLODE,SoundSource.HOSTILE,2,.85F);
            server.sendParticles(ParticleTypes.LAVA,at.x,at.y+.1,at.z,12,1,.2,1,.05);
            for(var p:server.players()) {
                Vec3 d=p.position().subtract(at);
                if(valid(p)&&ventHits(age,d.x,d.y,d.z)&&clear(at.add(0,.1,0),p.getEyePosition()))burn(p,24);
            }
        }
    }
    @Override public void die(DamageSource source) {
        super.die(source);
        if(isDeadOrDying() && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER,getX(),getY()+8,getZ(),2,1,1,1,0);
            sound(SoundEvents.GENERIC_EXPLODE,.5F);
        }
    }
}
