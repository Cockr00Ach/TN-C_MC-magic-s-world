package com.tnc.tnc.boss.fire;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A thrown sun. Sweep each segment up to the first block; never modify the arena. */
public final class FlameTitanFireballEntity extends Projectile {
    static final double RADIUS=5.5;
    public FlameTitanFireballEntity(EntityType<? extends FlameTitanFireballEntity> type,Level level) {
        super(type,level);
        noPhysics=true;
    }
    @Override protected void defineSynchedData() {}
    public static FlameTitanFireballEntity launch(ServerLevel level,FlameTitanEntity owner,Vec3 origin,Vec3 aim) {
        var ball=new FlameTitanFireballEntity(FlameTitanRegistration.BALL,level);
        ball.setOwner(owner);
        ball.setPos(origin);
        ball.setDeltaMovement(aim.normalize().scale(1.15));
        level.addFreshEntity(ball);
        return ball;
    }
    private boolean eligible(LivingEntity v) {
        return v.isAlive() && v!=getOwner() && !v.isSpectator() && !(v instanceof Player p && p.isCreative());
    }
    @Override public void tick() {
        super.tick();
        Vec3 from=position(),motion=getDeltaMovement(),end=from.add(motion);
        if(!(level() instanceof ServerLevel server)) {
            setPos(end);
            for(int i=0;i<3;i++)level().addParticle(ParticleTypes.FLAME,getRandomX(.4),getY()+random.nextDouble()-.5,
                    getRandomZ(.4),-motion.x*.13,-motion.y*.13,-motion.z*.13);
            return;
        }
        if(!(getOwner() instanceof FlameTitanEntity owner) || !owner.isAlive() || owner.isRemoved()
                || tickCount>100 || !server.hasChunkAt(blockPosition())){discard();return;}
        HitResult wall=server.clip(new ClipContext(from,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this));
        boolean hit=wall.getType()!=HitResult.Type.MISS;
        if(hit)end=wall.getLocation();
        for(var v:server.getEntitiesOfClass(LivingEntity.class,new AABB(from,end).inflate(.8),this::eligible)){
            AABB box=v.getBoundingBox().inflate(.75);
            Vec3 p=box.contains(from)?from:box.clip(from,end).orElse(null);
            if(p!=null){end=p;hit=true;}
        }
        setPos(end);
        if(hit)explode(server,owner);
    }
    private void explode(ServerLevel server,FlameTitanEntity owner) {
        Vec3 at=position();
        for(var v:server.getEntitiesOfClass(LivingEntity.class,new AABB(at,at).inflate(RADIUS),this::eligible)){
            double r=Math.sqrt(v.getBoundingBox().distanceToSqr(at));
            if(r>RADIUS || server.clip(new ClipContext(at.subtract(getDeltaMovement().scale(.02)),
                    v.getBoundingBox().getCenter(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this))
                    .getType()!=HitResult.Type.MISS)continue;
            if(v.hurt(damageSources().explosion(this,owner),(float)(34*(1-.75*r/RADIUS)))){
                v.setSecondsOnFire(5);
                Vec3 d=v.position().subtract(at).multiply(1,0,1).normalize();
                v.push(d.x*.48,.31,d.z*.48);
                v.hurtMarked=true;
            }
        }
        server.sendParticles(ParticleTypes.EXPLOSION_EMITTER,at.x,at.y,at.z,1,0,0,0,0);
        server.sendParticles(ParticleTypes.FLAME,at.x,at.y,at.z,42,1.2,.8,1.2,.18);
        server.sendParticles(ParticleTypes.LAVA,at.x,at.y,at.z,12,.8,.6,.8,.08);
        server.playSound(null,blockPosition(),SoundEvents.GENERIC_EXPLODE,SoundSource.HOSTILE,2,.62F);
        discard();
    }
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<160*160;}
}
