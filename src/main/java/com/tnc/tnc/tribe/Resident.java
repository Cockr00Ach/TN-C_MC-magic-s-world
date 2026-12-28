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
    private Vec3 walkTo;
    private int pause, stride;
    private boolean challenger;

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
    static Resident rival(ServerLevel l, BlockPos home, Vec3 at) {
        Resident n = Role.OUTRIDER.type.create(l);
        if (n == null) return null;
        n.home = home;
        n.station = at;
        n.challenger = true;
        n.moveTo(at.x, at.y, at.z, 90, 0);
        n.setYHeadRot(90);n.setYBodyRot(90);
        n.setCustomName(Component.literal("追风射手"));
        n.setCustomNameVisible(true);
        return l.addFreshEntity(n) ? n : null;
    }
    @Override public boolean shouldBeSaved() { return !challenger && super.shouldBeSaved(); }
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
            if(challenger)return InteractionResult.CONSUME;
            pause=65; walkTo=null;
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
        if (challenger) return; // The match owns this mobile archer.
        Vec3 target = TribeQuests.destination(this,level);
        if (target != null || (role==Role.FRY || role==Role.RANGER) && position().distanceToSqr(station)>25) {
            // Scripted escorts may cross the bridge and swim above the nursery walls.
            walkTo = null;
            Vec3 delta = (target == null ? station : target).subtract(position());
            if (delta.lengthSqr()>.0001) {
                Vec3 next = position().add(delta.scale(Math.min(1,.16/delta.length())));
                if(level.hasChunkAt(BlockPos.containing(next))) setPos(next);
                face(delta);
            }
        } else if (mobile()) {
            wander(level);
        } else {
            if (position().distanceToSqr(station)>.001) setPos(station);
            setYRot(facing);
        }
        setYBodyRot(getYRot());setYHeadRot(getYRot());
    }

    private boolean mobile() {
        return switch (role) {
            case OUTRIDER,FOAL,HARPOON,GUIDE,FRY,RANGER,WARDEN,SPROUT -> !shore();
            default -> false;
        };
    }
    private void face(Vec3 delta) {
        if (delta.horizontalDistanceSqr()>.0001)
            setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
    }
    // Short, staggered local walks. No path searches or chunk loads for background residents.
    private void wander(ServerLevel l) {
        if (pause>0) { pause--; return; }
        boolean swimmer = role.tribe==Tribe.TIDEGLASS;
        if (walkTo==null) {
            if (!l.hasNearbyAlivePlayer(getX(),getY(),getZ(),60)) { pause=60; return; }
            double reach = role==Role.FRY || role==Role.RANGER || role==Role.SPROUT ? 2.5 : 4.5;
            double angle = random.nextDouble()*2*Math.PI;
            double radius = reach*(.42+.58*random.nextDouble());
            walkTo = station.add(Math.sin(angle)*radius,swimmer ? random.nextDouble()*1.6-.55 : 0,
                    Math.cos(angle)*radius);
            stride=125;
        }
        Vec3 delta = walkTo.subtract(position());
        if (--stride<0 || delta.lengthSqr()<.02) {
            walkTo=null; pause=24+random.nextInt(56); return;
        }
        Vec3 step=delta.normalize().scale(role==Role.FOAL?.115:swimmer?.069:.082);
        var box=getBoundingBox().move(step);
        BlockPos foot=BlockPos.containing(position().add(step));
        if (!l.hasChunkAt(foot) || !l.noCollision(this,box)
                || !swimmer && !l.getBlockState(foot.below()).isFaceSturdy(l,foot.below(),net.minecraft.core.Direction.UP)
                || swimmer && isInWater() && l.getFluidState(foot).isEmpty()
                || (tickCount%5==0 && !l.getEntitiesOfClass(Resident.class,box.inflate(.18),r->r!=this).isEmpty())) {
            walkTo=null;pause=6+random.nextInt(12);return;
        }
        move(MoverType.SELF,step);
        face(delta);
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
