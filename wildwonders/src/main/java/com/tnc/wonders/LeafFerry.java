package com.tnc.wonders;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** A short lived leaf ferry. Passengers use vanilla dismount/position synchronization. */
public final class LeafFerry extends Entity {
    private Vec3 goal=Vec3.ZERO;
    public LeafFerry(EntityType<? extends LeafFerry> type,Level level){super(type,level);setNoGravity(true);}
    void launch(Vec3 from,Vec3 to){setPos(from);goal=to;var d=to.subtract(from);setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));yRotO=getYRot();}
    @Override protected void defineSynchedData(){}
    @Override protected void readAdditionalSaveData(CompoundTag n){goal=new Vec3(n.getDouble("xGoal"),n.getDouble("yGoal"),n.getDouble("zGoal"));}
    @Override protected void addAdditionalSaveData(CompoundTag n){n.putDouble("xGoal",goal.x);n.putDouble("yGoal",goal.y);n.putDouble("zGoal",goal.z);}
    @Override public void tick(){super.tick();if(!(level() instanceof ServerLevel l))return;
        var d=goal.subtract(position()).multiply(1,0,1);if(d.length()<.2||tickCount>260||!isVehicle()){discard();return;}
        var step=d.normalize().scale(Math.min(.065,d.length()));var ahead=BlockPos.containing(position().add(step));if(!l.hasChunkAt(ahead)||!l.getFluidState(ahead.below()).is(FluidTags.WATER)||!l.getBlockState(ahead.above()).getCollisionShape(l,ahead.above()).isEmpty()){discard();return;}
        move(MoverType.SELF,step);if(horizontalCollision){discard();return;}if(tickCount%5==0)l.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,getX(),getY(),getZ(),2,.32,.03,.32,0);}
    @Override protected boolean canAddPassenger(Entity e){return !isVehicle()||getPassengers().size()==1&&e instanceof com.tnc.tnc.life.pasture.PastureAnimal;}
    @Override protected void positionRider(Entity rider,Entity.MoveFunction move){super.positionRider(rider,move);if(getPassengers().indexOf(rider)==1){var aft=getLookAngle().scale(-.56);move.accept(rider,getX()+aft.x,getY()+.23,getZ()+aft.z);}}
    @Override public double getPassengersRidingOffset(){return .24;}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
}
