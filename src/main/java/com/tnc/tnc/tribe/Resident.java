package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import com.tnc.tnc.dialogue.DialogueNetwork;
import com.tnc.tnc.dialogue.DialogueScript;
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
    private boolean challenger, fixedArcher;
    private boolean grounded;
    private Vec3 lastStep;
    private int routeDirection=1;
    // Manual server movement does not give GeckoLib a reliable vanilla limb swing.
    // Send only changes of gait, never a position packet per joint.
    private static final EntityDataAccessor<Byte> GAIT=SynchedEntityData.defineId(Resident.class,EntityDataSerializers.BYTE);
    @Override protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(GAIT,(byte)0);
    }
    private void updateGait(){
        double d=lastStep==null?0:position().distanceToSqr(lastStep);
        lastStep=position();
        entityData.set(GAIT,(byte)(d<.0001||d>1?0:d>.065?3:d>.015?2:1));
    }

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
    void holdShootingLine(Vec3 post){
        station=post;fixedArcher=true;
        moveTo(post.x,post.y,post.z,-90,0);
        lastStep=post;
        face(new Vec3(1,0,0));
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
    void say(ServerPlayer p,String words){
        var lines=java.util.Arrays.stream(words.split("(?<=[。！？])|\\n"))
                .filter(line->!line.isBlank()).map(line->new DialogueScript.Line(role.label,line)).toList();
        if(lines.isEmpty())return;
        var script=new DialogueScript(new net.minecraft.resources.ResourceLocation("tnc","tribal/"+role.id),null,
                role.tribe==Tribe.TIDEGLASS?"blue":null,java.util.List.of(),null,java.util.List.of(),java.util.List.of(),lines);
        if(role.tribe==Tribe.TIDEGLASS&&p.isUnderWater()){
            p.setAirSupply(p.getMaxAirSupply());
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING,600,0,false,false,true));
        }
        pause=100;
        DialogueNetwork.openFor(p,script,getUUID());
    }

    private void alignStation(ServerLevel l) {
        if(role==Role.MARSHAL&&station.x>home.getX()+10) {
            Vec3 clear=Vec3.atBottomCenterOf(home.offset(-1,1,-8));
            if(!l.hasChunkAt(BlockPos.containing(clear)))return;
            if(l.noCollision(role.type.getAABB(clear.x,clear.y,clear.z))
                    &&l.getBlockState(BlockPos.containing(clear).below()).isSolid()){
                station=clear;facing=0;
            }
        }
        if(role==Role.KHAN||role==Role.ELDER){
            // Older yurts used full wool here. The newer woven runner is only 1/16 high.
            BlockPos feet=BlockPos.containing(station);
            for(int i=0;i<=2;i++){
                BlockPos pos=feet.below(i);
                var shape=l.getBlockState(pos).getCollisionShape(l,pos);
                if(!shape.isEmpty()){
                    double y=pos.getY()+shape.max(net.minecraft.core.Direction.Axis.Y);
                    if(Math.abs(y-station.y)<=1.05)station=new Vec3(station.x,y,station.z);
                    break;
                }
            }
        }
        grounded=true;
    }

    @Override public void tick() {
        Vec3 before=position();
        float previousBody=yBodyRot;
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        if(level().isClientSide){
            // NoAI disables normal path yaw. Use the actual interpolated travel vector
            // after vanilla's body controller, including turns through +/-180 degrees.
            Vec3 moved=position().subtract(before);
            float yaw=entityData.get(GAIT)!=0 && moved.horizontalDistanceSqr()<4
                    ?TribalMotion.yaw(moved.x,moved.z,getYRot()):getYRot();
            yBodyRotO=yHeadRotO=yaw-net.minecraft.util.Mth.wrapDegrees(yaw-previousBody);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            return;
        }
        if(!(level() instanceof ServerLevel level)||station==null)return;
        if(!grounded&&!challenger)alignStation(level);
        if(shore()&&level.getDayTime()>=leaveAt){discard();return;}
        if(challenger){
            if(fixedArcher&&position().distanceToSqr(station)>1e-6)setPos(station);
            updateGait();
            setYBodyRot(getYRot());setYHeadRot(getYRot());
            return;
        }
        Vec3 target = TribeQuests.destination(this,level);
        if (target != null || role==Role.RANGER && position().distanceToSqr(station)>25) {
            // Scripted escorts may cross the bridge and swim above the nursery walls.
            walkTo = null;
            Vec3 delta = (target == null ? station : target).subtract(position());
            if (delta.lengthSqr()>.0001) {
                Vec3 next = position().add(delta.scale(Math.min(1,.16/delta.length())));
                if(level.hasChunkAt(BlockPos.containing(next))) setPos(next);
            }
        } else if (mobile()) {
            wander(level);
        } else {
            if (position().distanceToSqr(station)>.001) setPos(station);
            setYRot(facing);
        }
        if(mobile())face(position().subtract(before));
        updateGait();
        setYBodyRot(getYRot());setYHeadRot(getYRot());
    }

    private boolean mobile() {
        return switch (role) {
            case OUTRIDER,FOAL,HARPOON,GUIDE,FRY,RANGER,WARDEN,SPROUT -> !shore();
            default -> false;
        };
    }
    void face(Vec3 delta) {
        float yaw=TribalMotion.yaw(delta.x,delta.z,getYRot());
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }
    // Short, staggered local walks. No path searches or chunk loads for background residents.
    private void wander(ServerLevel l) {
        if (pause>0) { pause--; return; }
        boolean swimmer = role.tribe==Tribe.TIDEGLASS;
        if (walkTo==null) {
            if (!l.hasNearbyAlivePlayer(getX(),getY(),getZ(),60)) { pause=60; return; }
            double reach=role==Role.FRY?13:role==Role.RANGER||role==Role.SPROUT?2.5:4.5;
            double angle = random.nextDouble()*2*Math.PI;
            double radius = reach*(.42+.58*random.nextDouble());
            walkTo = station.add(Math.sin(angle)*radius,swimmer ? random.nextDouble()*1.6-.55 : 0,
                    Math.cos(angle)*radius);
            stride=125;
            if(role==Role.FRY){
                // Distinct schools in open water at different depths. Avoid snapping back after a failed escort.
                if(l.getFluidState(BlockPos.containing(station)).isEmpty()&&station.y<home.getY()+5){
                    walkTo=station.add(Math.sin(angle)*3,.3,Math.cos(angle)*3);
                } else {
                    double y=home.getY()+3+random.nextDouble()*10;
                    walkTo=new Vec3(walkTo.x,y,walkTo.z);
                }
                stride=310;
            } else if(role.tribe==Tribe.HEARTWOOD&&slot!=0&&station.y==home.getY()+13){
                if(position().distanceToSqr(station)<1)routeDirection=1;
                double span=random.nextInt(6)+7;
                walkTo=routeDirection>0
                        ?station.add(role==Role.WARDEN?-Math.signum(slot)*span:0,0,role==Role.SPROUT?span-3:0)
                        :station;
                routeDirection=-routeDirection;
                stride=230;
            }
        }
        Vec3 delta = walkTo.subtract(position());
        if (--stride<0 || delta.lengthSqr()<.02) {
            walkTo=null; pause=role==Role.FRY?6:24+random.nextInt(56); return;
        }
        Vec3 step=delta.normalize().scale(role==Role.FOAL?.115:role==Role.FRY?.104:swimmer?.069:.082);
        var box=getBoundingBox().move(step);
        BlockPos foot=BlockPos.containing(position().add(step));
        boolean lane=role.tribe==Tribe.WINDSTEP && foot.getX()>=home.getX()
                && Math.abs(foot.getZ()-home.getZ())<=15 && step.x>=0;
        if (lane || !l.hasChunkAt(foot) || !l.noCollision(this,box)
                || !swimmer && !l.getBlockState(foot.below()).isFaceSturdy(l,foot.below(),net.minecraft.core.Direction.UP)
                || swimmer && isInWater() && l.getFluidState(foot).isEmpty()
                || (tickCount%5==0 && !l.getEntitiesOfClass(Resident.class,box.inflate(.18),r->r!=this).isEmpty())) {
            walkTo=null;pause=6+random.nextInt(12);return;
        }
        move(MoverType.SELF,step);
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
            byte gait=entityData.get(GAIT);
            state.getController().setAnimationSpeed(gait==3?2.15:gait==2?1.35:1.0);
            return state.setAndContinue(gait!=0?moving:idle);
        });
        if(!role.action.isEmpty())body.triggerableAnim(role.action,RawAnimation.begin().thenPlay(role.action));
        controllers.add(body);
    }
}
