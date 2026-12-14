package com.tnc.wonders;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.effect.*;
import static com.tnc.wonders.Fauna.*;
import static com.tnc.wonders.Encounter.*;

public final class Wildling extends PathfinderMob {
 static final EntityDataAccessor<Integer> SHOW=SynchedEntityData.defineId(Wildling.class,EntityDataSerializers.INT);
 final Fauna kind;
 final ShellDeck[] tiles=new ShellDeck[9]; Vec3 lastDeck;
 @Override public void tick(){super.tick();if(kind==OASIS_TURTLE&&level() instanceof ServerLevel w&&isAlive())ShellDeck.follow(this,w);}
 BlockPos home,target;int until,next;UUID friend;
 public Wildling(EntityType<? extends PathfinderMob> type,Level level,Fauna k){
  super(type,level);kind=k;setMaxUpStep(k.giant()?2:1);setNoGravity(k.flying()||k.swimming());noCulling=k.giant();
  if(!isNoGravity()){goalSelector.addGoal(0,new FloatGoal(this));goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,k.giant()?.32:.74));goalSelector.addGoal(6,new RandomLookAroundGoal(this));}
 }
 protected void defineSynchedData(){super.defineSynchedData();entityData.define(SHOW,0);}
 public boolean canBreatheUnderwater(){return kind!=null&&kind.swimming();}
 public boolean removeWhenFarAway(double d){return !isVehicle()&&!hasCustomName();}
 public boolean shouldRenderAtSqrDistance(double d){return kind.giant()?d<90000:super.shouldRenderAtSqrDistance(d);}
 public void addAdditionalSaveData(CompoundTag n){super.addAdditionalSaveData(n);if(home!=null)n.putLong("Nest",home.asLong());}
 public void readAdditionalSaveData(CompoundTag n){super.readAdditionalSaveData(n);if(n.contains("Nest"))home=BlockPos.of(n.getLong("Nest"));}
 void show(int duration){until=tickCount+duration;entityData.set(SHOW,1);}
 void go(BlockPos q,double speed){if(q!=null&&level().hasChunkAt(q))getNavigation().moveTo(q.getX()+.5,q.getY(),q.getZ()+.5,speed);}
 void fly(Vec3 q,double speed){Vec3 d=q.subtract(position()).normalize();if(!clear((ServerLevel)level(),position(),position().add(d.scale(2))))d=new Vec3(-d.z,.4,d.x);setDeltaMovement(getDeltaMovement().scale(.4).add(d.scale(speed)));setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));setYBodyRot(getYRot());}
 @Override public double getPassengersRidingOffset(){return kind==OASIS_TURTLE?lengthSeat():kind==MOON_SNAIL?5.9:super.getPassengersRidingOffset();}
 double lengthSeat(){return ShellDeck.TOP+.38;}
 protected InteractionResult mobInteract(Player a,InteractionHand hand){
  var item=a.getItemInHand(hand);
  if(kind==CRYSTAL_MOLE&&(item.is(Items.IRON_INGOT)||item.is(Items.COPPER_INGOT))){
   if(level() instanceof ServerLevel w&&next<=tickCount){target=WildLife.find(w,blockPosition(),9,b->b.is(BlockTags.IRON_ORES)||b.is(BlockTags.GOLD_ORES)||b.is(BlockTags.DIAMOND_ORES));if(target!=null){if(!a.isCreative())item.shrink(1);show(220);next=tickCount+240;go(target,1);tone(w,blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,1.3f);}}return InteractionResult.sidedSuccess(level().isClientSide);}
  if(kind==OASIS_TURTLE&&item.is(Items.GLASS_BOTTLE)){if(!level().isClientSide)a.setItemInHand(hand,ItemUtils.createFilledResult(item,a,net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION),net.minecraft.world.item.alchemy.Potions.WATER)));return InteractionResult.sidedSuccess(level().isClientSide);}
  if(kind==OASIS_TURTLE&&item.isEmpty()){
   if(!(a instanceof ServerPlayer sp))return InteractionResult.SUCCESS;
   Vec3 top=position().add(2.5,ShellDeck.TOP+.08,0);
   if(tiles[4]!=null&&level().noCollision(a,a.getBoundingBox().move(top.subtract(a.position())))){
     sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,180,0,false,false));sp.teleportTo(top.x,top.y,top.z);sp.fallDistance=0;
   }return InteractionResult.CONSUME;}
  if((kind==CLOUD_SHEEP||kind==MOON_SNAIL)&&item.isEmpty()&&!isVehicle()){if(!level().isClientSide)a.startRiding(this);return InteractionResult.sidedSuccess(level().isClientSide);}
  return super.mobInteract(a,hand);
 }
 protected void customServerAiStep(){
  super.customServerAiStep();ServerLevel w=(ServerLevel)level();if(home==null)home=blockPosition();
  if(tickCount>=until)entityData.set(SHOW,0);
  var a=w.getNearestPlayer(this,kind.giant()?120:24);if(a==null&&!isVehicle())return;
  int t=tickCount;var p=blockPosition();var v=position();double d=a==null?999:distanceToSqr(a);double angle=t*.024+getId();
  if((kind==CLOUD_SHEEP||kind==OASIS_TURTLE||kind==MOON_SNAIL)&&isVehicle())for(var rider:getPassengers())if(rider instanceof LivingEntity e&&t%10==0)e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,160,0,false,false));
  if(t%4!=0)return;
  if(kind.flying()||kind.swimming()){
   double r=kind.giant()?38:kind==MOON_FISH?3:6;
   Vec3 dest=c(home).add(Math.cos(angle*.45)*r,Math.sin(angle)*Math.min(4,r*.24),Math.sin(angle*.45)*r);
   if(kind==STALACTITE_BAT&&until<=t){if(v.distanceToSqr(c(home))>1){fly(c(home),.16);return;}setDeltaMovement(Vec3.ZERO);return;}
   if(kind==CHIME_FINCH&&t%200<95&&d>12){if(t%32==0)show(12);setDeltaMovement(Vec3.ZERO);if(t%32==0)tone(w,p,SoundEvents.NOTE_BLOCK_CHIME.value(),.7f+(getId()%7)*.13f);return;}
   if(kind==ISLAND_WHALE){int phase=t%480;dest=new Vec3(dest.x,w.getSeaLevel()-(phase<170?5:17),dest.z);
    if(phase==60)for(var fish:w.getEntitiesOfClass(com.tnc.tnc.life.seawild.SeaCreature.class,getBoundingBox().inflate(22)))fish.setDeltaMovement(fish.position().subtract(v).normalize().scale(.6));if(phase<100)motes(w,ParticleTypes.BUBBLE,v.add(0,2,0),14,3);
    if(phase==100){show(70);tone(w,p,SoundEvents.WARDEN_ROAR,.52f);}
    if(phase>=100&&phase<160)for(int j=0;j<15;j++)motes(w,ParticleTypes.SPLASH,new Vec3(v.x,w.getSeaLevel()+j*1.45,v.z),4,.12+j*.09);}
   if(kind==MOON_FISH){if(t%100==0)target=WildLife.find(w,p,8,b->b.is(Wonders.PLANTS.get(Wonders.Kind.MOONLOTUS).get()));if(target!=null){dest=c(target).add(Math.cos(angle)*1.7,-.9,Math.sin(angle)*1.7);if(w.isNight())WildLife.awaken(w,target);}boolean leap=w.isNight()&&w.getMoonPhase()==0&&w.getGameTime()%160<32;dest=new Vec3(dest.x,home.getY()+ (leap?1.8:-.35),dest.z);if(leap)show(16);}
   if(kind==CLOUD_SERPENT&&t%300<32)show(10);
   if(kind==STORM_RAY&&w.isThundering()&&t%40==0){show(18);line(w,v.add(-14,0,0),v.add(14,0,0),ParticleTypes.ELECTRIC_SPARK,50);}
   if(kind.swimming()&&!w.getFluidState(BlockPos.containing(dest)).is(FluidTags.WATER)&&kind!=MOON_FISH)dest=c(home);
   fly(dest,kind.giant()?.32:.18);return;
  }
  if(kind==CLOUD_SHEEP&&isNoGravity()){setDeltaMovement(.05,.16,.025);if(!w.canSeeSky(p)){setNoGravity(false);addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,260));}}
  if(t%20!=0)return;
  if(kind==LIGHT_LIZARD&&until>t)temp(w,p.above(),Wonders.LIGHT.get());
  if(kind==MOON_SNAIL&&t%40==0){temp(w,p.above(),Wonders.LIGHT.get());motes(w,ParticleTypes.GLOW,v,8,1);}
  if(t%100==0)target=switch(kind){
   case LIGHT_LIZARD -> WildLife.find(w,p,7,b->b.is(Blocks.TORCH)||b.is(Wonders.PLANTS.get(Wonders.Kind.ROCKLAMP).get()));
   case SPRING_CAMEL -> WildLife.find(w,p,14,b->b.is(Blocks.WATER));
   case MOON_SNAIL -> WildLife.find(w,p,8,b->b.is(Wonders.PLANTS.get(Wonders.Kind.MOONLAMP).get()));
   case SNOW_SPRITE -> WildLife.find(w,p,6,b->b.is(Wonders.PLANTS.get(Wonders.Kind.HEARTH).get()));
   default -> target;};
  if(target!=null&&w.hasChunkAt(target)){go(target,1);if(p.closerThan(target,3)){WildLife.awaken(w,target);show(80);if(kind==LIGHT_LIZARD){temp(w,p.above(),Wonders.LIGHT.get());go(home,1.25);}if(kind==SNOW_SPRITE)go(home,1.4);target=null;}}
  if(a==null)return;
  var away=v.subtract(a.position()).multiply(1,0,1).normalize();
  switch(kind){
   case TREASURE_CAT -> Hollow.visit(w,this,a);
   case MIRAGE_FOX,BLOSSOM_RABBIT -> {if(d<24&&t>=next){next=t+220;show(75);motes(w,kind==MIRAGE_FOX?ParticleTypes.POOF:ParticleTypes.CHERRY_LEAVES,v.add(0,.5,0),58,.7);go(BlockPos.containing(v.add(away.scale(7))),1.5);}}
   case SNOW_SPRITE -> {if(d<100&&t>=next&&a.getLookAngle().dot(away)<.15){next=t+100;show(25);var ball=new net.minecraft.world.entity.projectile.Snowball(w,this);ball.shoot(-away.x,.22,-away.z,1.1f,3);w.addFreshEntity(ball);}}
   case CLOUD_SHEEP -> {if(w.isRainingAt(p))getPersistentData().putBoolean("Wet",true);else if(getPersistentData().getBoolean("Wet")&&w.canSeeSky(p)){show(32);setNoGravity(true);setDeltaMovement(.08,.16,.04);if(p.getY()>home.getY()+24){getPersistentData().putBoolean("Wet",false);setNoGravity(false);addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,250));}}}
   case ELDER_STAG -> {show(24);if(w.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)&&safe(w,p)&&w.isEmptyBlock(p))w.setBlock(p,Blocks.AZURE_BLUET.defaultBlockState(),3);motes(w,ParticleTypes.HAPPY_VILLAGER,v,12,2);}
   case SNOW_STAG -> {show(24);if(w.isRaining()&&d<81){a.setTicksFrozen(Math.max(0,a.getTicksFrozen()-55));motes(w,ParticleTypes.END_ROD,v,7,1.5);}}
   case CANOPY_GIANT -> {if(t%120==0){show(60);motes(w,ParticleTypes.CHERRY_LEAVES,v.add(0,12,0),18,2);}}
   default -> {}
  }
 }
}
