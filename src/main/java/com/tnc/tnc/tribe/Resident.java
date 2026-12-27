package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** A settlement resident or interactable prop. Positions and encounters belong to the server. */
public final class Resident extends PathfinderMob implements GeoEntity {
    public final Role role;
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private BlockPos home;
    private Vec3 station;
    private int slot;
    private long leaveAt;
    private float facing;

    Resident(EntityType<? extends Resident> type,Level level,Role role) {
        super(type,level);
        this.role=role;
        setPersistenceRequired(); setNoAi(true); setNoGravity(true); setInvulnerable(true);
    }
    public static void spawn(ServerLevel world,Role role,BlockPos center,double x,double y,double z,float angle,int slot,long leaveAt) {
        Resident n=role.type.create(world);
        if(n==null)return;
        n.home=center.immutable(); n.facing=angle; n.slot=slot;n.leaveAt=leaveAt;
        n.station=new Vec3(center.getX()+x+.5,center.getY()+y,center.getZ()+z+.5);
        n.moveTo(n.station.x,n.station.y,n.station.z,angle,0);
        n.setYBodyRot(angle);n.setYHeadRot(angle);
        world.addFreshEntity(n);
    }
    BlockPos home(){return home==null?blockPosition():home;}
    int slot(){return slot;}
    Vec3 station(){return station==null?position():station;}
    boolean shore(){return leaveAt!=0;}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBreatheUnderwater(){return true;}
    @Override public boolean isPushedByFluid(){return false;}
    @Override public boolean canBeLeashed(Player player){return false;}
    @Override public boolean hurt(DamageSource source,float amount){return source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)&&super.hurt(source,amount);}
    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(player instanceof ServerPlayer p&&hand==InteractionHand.MAIN_HAND&&!p.isSpectator()) {
            if(!role.action.isEmpty())triggerAnim("body",role.action);
            if(home==null||!TribeQuests.interact(p,this))say(p,role.line);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    void say(ServerPlayer p,String words){p.sendSystemMessage(Component.literal("§6"+role.label+" §8· §f"+words));}
    @Override public void tick() {
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if(!(level() instanceof ServerLevel level)||station==null)return;
        if(shore()&&level.getDayTime()>=leaveAt){discard();return;}
        Vec3 target=TribeQuests.destination(this,level);
        if(target==null)target=station;
        Vec3 delta=target.subtract(position());
        if(delta.lengthSqr()>.0001) {
            double speed=role==Role.OUTRIDER?.25:.16;
            Vec3 step=delta.scale(Math.min(1,speed/delta.length()));
            Vec3 next=position().add(step);
            if(level.hasChunkAt(BlockPos.containing(next))) {
                setPos(next);
                if(delta.horizontalDistanceSqr()>.0001)setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
            }
        } else if(target==station)setYRot(facing);
        setYBodyRot(getYRot());setYHeadRot(getYRot());
    }
    @Override public void addAdditionalSaveData(CompoundTag n) {
        super.addAdditionalSaveData(n);
        if(home==null)return;
        n.putLong("Village",home.asLong());n.putInt("Slot",slot);n.putLong("LeaveAt",leaveAt);n.putFloat("Facing",facing);
        n.putDouble("StationX",station.x);n.putDouble("StationY",station.y);n.putDouble("StationZ",station.z);
    }
    @Override public void readAdditionalSaveData(CompoundTag n) {
        super.readAdditionalSaveData(n);
        if(n.contains("Village")) {
            home=BlockPos.of(n.getLong("Village"));slot=n.getInt("Slot");leaveAt=n.getLong("LeaveAt");facing=n.getFloat("Facing");
            station=new Vec3(n.getDouble("StationX"),n.getDouble("StationY"),n.getDouble("StationZ"));
        }
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if(role.travel.isEmpty()&&role.action.isEmpty())return;
        RawAnimation idle=RawAnimation.begin().thenLoop("idle");
        RawAnimation moving=RawAnimation.begin().thenLoop(role.travel);
        AnimationController<Resident> body=new AnimationController<>(this,"body",3,state->{
            if(role.travel.isEmpty())return PlayState.STOP;
            return state.setAndContinue(state.isMoving()?moving:idle);
        });
        if(!role.action.isEmpty())body.triggerableAnim(role.action,RawAnimation.begin().thenPlay(role.action));
        controllers.add(body);
    }
}
