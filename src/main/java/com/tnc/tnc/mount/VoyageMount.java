package com.tnc.tnc.mount;

import com.tnc.tnc.world.skyhaven.SkyhavenContent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import com.tnc.tnc.mount.VoyageMotion.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.fluids.FluidType;
import software.bernie.geckolib.core.animation.*;
import java.util.EnumMap;
import java.util.Locale;

import static com.tnc.tnc.mount.VoyageMotion.*;

/** Uses the land family's bareback interaction, passenger placement, persistence and damage sharing. */
public final class VoyageMount extends LandMount {
    private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(VoyageMount.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FOLLOW_TURN =
            SynchedEntityData.defineId(VoyageMount.class, EntityDataSerializers.FLOAT);
    private float inputYaw, inputPitch;
    private final VoyageKind kind;
    private final VoyageMotion motion;
    private final ExpeditionController expedition;
    private boolean pendingPress;
    private int keys, lastInput=-100, movedAt=-1;
    private double lastDescent,lastTravel;
    private Vec3 momentum=Vec3.ZERO;
    private boolean hasPilot;

    public VoyageMount(EntityType<? extends Horse> type, Level level){
        super(type,level);
        kind = VoyageKind.of(species());
        if (kind == VoyageKind.PTEROSAUR || kind == VoyageKind.DOLPHIN) {
            motion = new VoyageMotion(kind.flyer);
            expedition = null;
        } else {
            var extra = new ExpeditionMotion(kind);
            motion = extra;
            expedition = new ExpeditionController(this, extra);
        }
        setMaxUpStep(motion.flyer?.85f:.15f);
        setState();
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(STATE,0);
        entityData.define(FOLLOW_TURN, 0f);
    }
    @Override protected void randomizeAttributes(RandomSource random){
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(kind.health);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.24);
    }
    @Override protected void registerGoals(){}
    public boolean flyer(){return motion.flyer;}
    private void setState(){
        boolean mode = motion instanceof ExpeditionMotion extra && (extra.latched || extra.precise);
        entityData.set(STATE, VoyageKind.pack(motion.pose, motion.reserve, motion.streak, motion.cooldown, mode));
    }
    public int capacity() { return kind.capacity; }
    public int reserve() { return VoyageKind.reserve(entityData.get(STATE)); }
    public int streak() { return VoyageKind.streak(entityData.get(STATE)); }
    public int abilityCooldown() { return VoyageKind.cooldown(entityData.get(STATE)); }
    public boolean mode() { return VoyageKind.mode(entityData.get(STATE)); }
    public Pose pose() { return VoyageKind.pose(entityData.get(STATE)); }
    public boolean critical() {
        return kind == VoyageKind.GRIFFIN ? reserve() <= 30 :
                kind == VoyageKind.WHALE ? reserve() <= capacity()/4 : reserve() < capacity()/5;
    }
    public String meterName() {
        return switch (kind) {
            case HUMMINGBIRD -> mode() ? "precision" : "hover";
            case GRIFFIN -> critical() ? "claw" : "wing";
            case CRAB -> mode() ? "grip" : "gill";
            default -> flyer() ? "wing" : "air";
        };
    }

    public float followTurn() { return entityData.get(FOLLOW_TURN); }

    @Override public void tick() {
        super.tick();
        if (kind == VoyageKind.HUMMINGBIRD || kind == VoyageKind.CRAB || kind == VoyageKind.GRIFFIN) {
            // Vanilla derives body yaw from displacement, which turns side steps into apparent backpedals.
            yBodyRot = yHeadRot = getYRot();
        }
    }

    // Clients send keys and look angles only. Positions and ability turns are server-authored.
    @Override public boolean isControlledByLocalInstance(){return !level().isClientSide;}
    @Override public boolean canJump(){return false;}
    @Override public void onPlayerJump(int amount){}
    @Override protected void tickRidden(Player player,Vec3 input){}
    @Override protected Vec3 getRiddenInput(Player player,Vec3 input){return Vec3.ZERO;}
    void accept(ServerPlayer player,int input,float yaw,float pitch){
        if(isAlive()&&player.isAlive()&&getControllingPassenger()==player&&player.getVehicle()==this
                && player.level()==level()&&(input&~127)==0){
            inputYaw = yaw;
            inputPitch = pitch;
            if ((expedition != null || kind == VoyageKind.DOLPHIN) && held(input, ABILITY) && !held(keys, ABILITY)) pendingPress = true;
            keys=input;
            lastInput=tickCount;
        }
    }
    @Override protected void removePassenger(Entity passenger){
        super.removePassenger(passenger);
        keys=0;lastInput=-100;hasPilot=false;
        pendingPress = false;
        motion.clearPilot();
        if (!level().isClientSide) entityData.set(FOLLOW_TURN, 0f);
        if (expedition != null) {
            expedition.reset();
            momentum = Vec3.ZERO;
        }
    }
    @Override public boolean canBeRiddenUnderFluidType(FluidType type,Entity passenger){
        return !flyer()&&(type==net.minecraftforge.common.ForgeMod.WATER_TYPE.get()||type==SkyhavenContent.TYPE)
                ||super.canBeRiddenUnderFluidType(type,passenger);
    }
    boolean suppliesAir(){
        return !flyer()&&isAlive()&&reserve()>0&&
                (isInWater()||SkyhavenContent.TYPE!=null&&isInFluidType(SkyhavenContent.TYPE));
    }
    boolean water(BlockPos pos){
        if(!level().hasChunkAt(pos))return false;
        var fluid=level().getFluidState(pos);
        return fluid.is(FluidTags.WATER)||!fluid.isEmpty()&&fluid.getFluidType()==SkyhavenContent.TYPE;
    }
    boolean clear(AABB box){
        return level().hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),
                BlockPos.containing(box.maxX,box.maxY,box.maxZ))&&level().getWorldBorder().isWithinBounds(box)
                &&level().noCollision(this,box);
    }
    private void dolphin(int input,int steer,double errorYaw){
        BlockPos pos=blockPosition();
        boolean wet=water(pos)||water(pos.above())||water(BlockPos.containing(getX(),getY()+.37,getZ()));
        int n=0;
        while(n<4&&water(pos.above(n)))n++;
        BlockPos top=pos.above(n);
        double surface=top.getY();
        if(n>0)surface=top.getY()-1+level().getFluidState(top.below()).getHeight(level(),top.below());
        boolean breathable=!wet||!water(BlockPos.containing(getX(),getY()+.99,getZ()))
                &&level().getBlockState(BlockPos.containing(getX(),getY()+.99,getZ())).isAir();
        boolean shallow=surface-getY()<=1.5;
        boolean deep=wet&&water(top.below())&&water(top.below(2));
        boolean room=held(input,UP)&&wet&&shallow&&clear(getBoundingBox().deflate(.025).expandTowards(0,4.9,0));
        int chain=motion.streak;
        motion.swim(input,wet,shallow,room,deep,breathable,surface-.84-getY(),errorYaw,steer);
        if(motion.jumped&&motion.jumpTicks==1)playSound(SoundEvents.DOLPHIN_JUMP,.7f,1);
        if(motion.contactDelay==3)playSound(SoundEvents.DOLPHIN_SPLASH,.64f,1);
        if(motion.streak>chain)playSound(SoundEvents.DOLPHIN_PLAY,.5f,.88f+.15f*motion.streak);
        if(wet&&motion.speed>.48&&tickCount%3==0&&level() instanceof ServerLevel server){
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE,getX(),getY()+.45,getZ(),3,.24,.1,.24,.02);
        }
    }
    @Override public void travel(Vec3 unused){
        if(level().isClientSide||movedAt==tickCount||!isAlive())return;
        movedAt=tickCount;
        Player pilot=getControllingPassenger() instanceof Player p&&p.isAlive()?p:null;
        hasPilot=pilot!=null;
        boolean fresh = hasPilot && tickCount-lastInput <= 8;
        int input = fresh ? keys : 0;
        if (hasPilot && pendingPress && tickCount-lastInput <= 8) input |= ABILITY;
        pendingPress = false;
        if (tickCount-lastInput > 8 && motion instanceof ExpeditionMotion extra) extra.hold = 0;
        int steer=(held(input,RIGHT)?1:0)-(held(input,LEFT)?1:0);
        if (kind == VoyageKind.HUMMINGBIRD || kind == VoyageKind.CRAB) steer = 0;
        float target = !fresh ? getYRot() : inputYaw + (kind == VoyageKind.DOLPHIN ? followTurn() : steer * 42);
        float yawError=Mth.wrapDegrees(target-getYRot());
        int bank=steer!=0?steer:Math.abs(yawError)>12?(yawError<0?-1:1):0;
        double vx=Math.sin(Math.toRadians(-getYRot())),vz=Math.cos(Math.toRadians(getYRot()));
        Pose old=motion.pose;
        if (expedition != null) {
            boolean permitted = (level().dimension() == Level.OVERWORLD || level().dimension() == SkyhavenContent.KEY)
                    && !isInWater() && !isInLava() && getY() < level().getMaxBuildHeight() - 4;
            setYRot(expedition.yaw(yawError));
            momentum = expedition.step(pilot, input, permitted, bank);
        } else if(flyer()){
            boolean managed=level().dimension()==Level.OVERWORLD||level().dimension()==SkyhavenContent.KEY;
            boolean grounded=onGround();
            boolean request=hasPilot&&!motion.flying&&held(input,UP);
            AABB box=getBoundingBox().deflate(.04);
            boolean drop=request&&clear(box.move(vx*1.9,0,vz*1.9).expandTowards(0,-4,0));
            boolean room=request&&clear(box.expandTowards(vx*2.6,2.4,vz*2.6));
            motion.air(input,grounded,drop,room,managed&&!isInWater()&&!isInLava()&&getY()<level().getMaxBuildHeight()-3,
                    hasPilot,fresh ? inputPitch : 0,lastDescent,lastTravel,bank);
            if(old!=motion.pose&&(motion.pose==Pose.TAKEOFF||motion.pose==Pose.PULL_UP))
                playSound(SoundEvents.PHANTOM_FLAP,.65f,1.1f);
            if(old!=motion.pose&&motion.pose==Pose.DIVE)playSound(SoundEvents.PHANTOM_SWOOP,.55f,1.3f);
            if(motion.flying&&motion.pose==Pose.FLIGHT&&tickCount%26==0)playSound(SoundEvents.PHANTOM_FLAP,.33f,1.2f);
        }else dolphin(input,steer,yawError);
        if (expedition == null) {
            float rate=flyer()?(motion.speed>1.15?3:motion.flying?6:12):10;
            float turn = Mth.clamp(yawError,-rate,rate);
            if (kind == VoyageKind.DOLPHIN && fresh) {
                float delta = (float)(motion.turn + motion.steering);
                if (delta != 0) entityData.set(FOLLOW_TURN, RiderControls.wrap(followTurn() + delta));
                turn += delta;
            }
            setYRot(getYRot()+turn);
            double yaw=Math.toRadians(getYRot());
            Vec3 desired=new Vec3(-Math.sin(yaw)*motion.speed,motion.vertical,Math.cos(yaw)*motion.speed);
            momentum=momentum.lerp(desired,flyer()&&motion.flying?.48:.73);
            momentum=new Vec3(momentum.x,desired.y,momentum.z);
        }
        yHeadRot=yBodyRot=getYRot();
        setXRot(0);
        if(!flyer()||motion.flying)fallDistance=0;
        boolean wall=false,ceiling=false;
        Vec3 start=position();
        int steps=Math.max(1,Mth.ceil(momentum.length()/.37));
        Vec3 step=momentum.scale(1.0/steps);
        for(int i=0;i<steps;i++){
            AABB next=getBoundingBox().move(step);
            if(!level().hasChunksAt(BlockPos.containing(next.minX-1,next.minY,next.minZ-1),
                    BlockPos.containing(next.maxX+1,next.maxY+1,next.maxZ+1))||!level().getWorldBorder().isWithinBounds(next)){
                wall=ceiling=true;break;
            }
            if (kind == VoyageKind.HUMMINGBIRD && motion.pose == Pose.DART
                    && !expedition.beakClear(step, Vec3.directionFromRotation(0, getYRot()))) {
                wall = ceiling = true;
                break;
            }
            if(pilot!=null){
                Vec3 offset=position().subtract(start).add(step);
                // Sweep the rider's head too. The passenger box itself overlaps the mount.
                AABB head=pilot.getBoundingBox().move(offset).deflate(.04);
                if(level().getBlockCollisions(pilot,head).iterator().hasNext()){wall=ceiling=true;break;}
            }
            // A crab can step onto a block only when the rider also fits above it.
            if (pilot != null && kind == VoyageKind.CRAB && maxUpStep() >= 1
                    && level().getBlockCollisions(this, next.move(0, .09, 0)).iterator().hasNext()) {
                AABB raised = pilot.getBoundingBox().move(position().subtract(start).add(step))
                        .deflate(.025).expandTowards(0, 1.1, 0);
                if (level().getBlockCollisions(pilot, raised).iterator().hasNext()) { wall = true; break; }
            }
            move(MoverType.SELF,step);
            wall |= horizontalCollision || (motion.pose == Pose.DART && verticalCollision && step.y < 0);
            ceiling|=verticalCollision&&step.y>0;
            if(wall||ceiling)break;
        }
        Vec3 displacement=position().subtract(start);
        lastTravel=displacement.horizontalDistance();lastDescent=Math.max(0,-displacement.y);
        motion.collision(wall,ceiling);
        if(ceiling&&motion.jumped){motion.jumped=false;motion.validEntry=false;}
        if(wall||ceiling)momentum=Vec3.ZERO;
        setDeltaMovement(displacement);
        setState();
    }
    @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source){
        return flyer()&&!motion.flying&&super.causeFallDamage(distance,multiplier,source);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.putInt("VoyageReserve",motion.reserve);
        tag.putInt("VoyageCapacity",capacity());
        tag.putBoolean("VoyageAirborne",motion.flying);
        tag.putInt("VoyageCooldown",motion.cooldown);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(tag.contains("VoyageReserve"))motion.reserve=RiderControls.restore(tag.getInt("VoyageReserve"),
                tag.contains("VoyageCapacity") ? tag.getInt("VoyageCapacity") : kind.originalCapacity(), capacity());
        motion.flying=flyer()&&tag.getBoolean("VoyageAirborne");
        motion.cooldown=Mth.clamp(tag.getInt("VoyageCooldown"),0,kind.cooldown);
        if (motion instanceof ExpeditionMotion extra && extra.flying) motion.pose = Pose.GLIDE;
        setState();
    }
    @Override protected SoundEvent getAmbientSound(){return kind == VoyageKind.DOLPHIN ? SoundEvents.DOLPHIN_AMBIENT : null;}
    @Override protected SoundEvent getHurtSound(DamageSource src){return kind == VoyageKind.CRAB ? SoundEvents.TURTLE_HURT : flyer()?SoundEvents.PHANTOM_HURT:SoundEvents.DOLPHIN_HURT;}
    @Override protected SoundEvent getDeathSound(){return kind == VoyageKind.CRAB ? SoundEvents.TURTLE_DEATH : flyer()?SoundEvents.PHANTOM_DEATH:SoundEvents.DOLPHIN_DEATH;}
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        var clips=new EnumMap<Pose,RawAnimation>(Pose.class);
        for(Pose p:kind.clips){
            String key="animation."+species()+"."+p.name().toLowerCase(Locale.ROOT);
            clips.put(p,switch(p){
                case TAKEOFF, LAND, PULL_UP, LEAP, ENTRY, FLICK_LEFT, FLICK_RIGHT, POUNCE, BLOW, SONG, SOUND_DIVE, ATTACH, CREST, RELEASE -> RawAnimation.begin().thenPlayAndHold(key);
                default -> RawAnimation.begin().thenLoop(key);
            });
        }
        controllers.add(new AnimationController<VoyageMount>(this,"journey",2,state->state.setAndContinue(clips.get(pose()))));
    }
}
