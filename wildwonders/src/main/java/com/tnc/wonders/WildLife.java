package com.tnc.wonders;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.tnc.tnc.life.pasture.PastureAnimal;
import static com.tnc.wonders.Fauna.*;
import static com.tnc.wonders.Encounter.*;

@Mod.EventBusSubscriber(modid="tncwonders")
public final class WildLife {
 static BlockPos find(ServerLevel w,BlockPos p,int r,Predicate<BlockState> match){
  for(BlockPos q:BlockPos.betweenClosed(p.offset(-r,-3,-r),p.offset(r,3,r)))if(w.hasChunkAt(q)&&match.test(w.getBlockState(q)))return q.immutable();return null;
 }
 static boolean openWater(ServerLevel level, BlockPos pos) {
  var state = level.getBlockState(pos);
  return state.getFluidState().is(FluidTags.WATER) && state.getCollisionShape(level, pos).isEmpty();
 }
 static BlockPos findWater(ServerLevel level, BlockPos origin, int radius) {
  for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius,-3,-radius), origin.offset(radius,3,radius))) {
   if (level.hasChunkAt(pos) && openWater(level, pos)) return pos.immutable();
  }
  return null;
 }
 static void awaken(ServerLevel w,BlockPos q){if(w.getBlockState(q).getBlock() instanceof WonderPlant plant&&plant.k!=Wonders.Kind.OASIS)plant.begin(w,q,null,null);}
 static BlockPos caveFloor(ServerLevel w,BlockPos origin){
  for(int i=0;i<=12;i++){
   BlockPos p=origin.above((i%2==0?1:-1)*((i+1)/2));
   if(w.isEmptyBlock(p)&&w.isEmptyBlock(p.above())&&w.getBlockState(p.below()).is(BlockTags.BASE_STONE_OVERWORLD)&&w.getHeight(Heightmap.Types.OCEAN_FLOOR,p.getX(),p.getZ())>p.getY()+1)return p;
  }
  return null;
 }
 static boolean room(ServerLevel w,BlockPos p,Fauna k){
  int radius=k==ISLAND_WHALE?26:k==MOON_SNAIL?3:k.flying()?16:k==CANOPY_GIANT?3:9;
  for(int dx=-radius;dx<=radius;dx+=radius)for(int dz=-radius;dz<=radius;dz+=radius){
   BlockPos q=p.offset(dx,0,dz);if(!w.hasChunkAt(q))return false;
   if(k==ISLAND_WHALE){if(!w.getFluidState(q).is(FluidTags.WATER)||!w.getFluidState(q.below(4)).is(FluidTags.WATER))return false;}
   else if(k==MOON_SNAIL){if(!clear(w,c(q),c(q.above(6))))return false;}
   else if(!k.flying()&&Math.abs(w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,q.getX(),q.getZ())-q.getY())>4)return false;
  }return true;
 }
 static Fauna choose(ServerLevel w,BlockPos p,boolean cave,boolean rare){
  var r=w.random;var b=w.getBiome(p);
  if(cave)return rare?MOON_SNAIL:switch(r.nextInt(3)){case 0->CRYSTAL_MOLE;case 1->LIGHT_LIZARD;default->STALACTITE_BAT;};
  if(rare&&w.isThundering())return STORM_RAY;
  if(rare&&r.nextInt(5)==0)return CLOUD_SERPENT;
  if(w.getFluidState(p.below()).is(FluidTags.WATER))return rare&&b.is(BiomeTags.IS_OCEAN)?ISLAND_WHALE:MOON_FISH;
  if(b.is(net.minecraft.world.level.biome.Biomes.DESERT)||b.is(BiomeTags.IS_BADLANDS))return rare?OASIS_TURTLE:r.nextBoolean()?SPRING_CAMEL:MIRAGE_FOX;
  if(b.value().coldEnoughToSnow(p))return w.isRaining()&&r.nextInt(3)==0?SNOW_STAG:SNOW_SPRITE;
  if(b.is(BiomeTags.IS_FOREST)||b.is(BiomeTags.IS_JUNGLE))return rare?r.nextBoolean()?ELDER_STAG:CANOPY_GIANT:r.nextBoolean()?TREASURE_CAT:BLOSSOM_RABBIT;
  return r.nextBoolean()?CLOUD_SHEEP:CHIME_FINCH;
 }
 @SubscribeEvent public static void spawn(TickEvent.LevelTickEvent e){
  if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel w)||w.dimension()!=Level.OVERWORLD||w.getGameTime()%180!=0||!w.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))return;
  for(ServerPlayer a:w.players()){
   if(a.isSpectator())continue;
   if(w.getDayTime()%24000<180&&w.random.nextInt(4)==0&&w.canSeeSky(a.blockPosition()))migration(w,a);
   if(w.random.nextInt(3)!=0)continue;
   var near=w.getEntitiesOfClass(Wildling.class,a.getBoundingBox().inflate(108));if(near.size()>=10)continue;
   boolean rare=w.random.nextInt(35)==0&&w.getEntitiesOfClass(Wildling.class,a.getBoundingBox().inflate(220),m->m.kind.giant()).isEmpty();
   boolean cave=!w.canSeeSky(a.blockPosition())&&a.getY()<w.getSeaLevel()-5;
   for(int i=0;i<6;i++){
    double angle=w.random.nextDouble()*Math.PI*2;int dist=cave?14:rare?66:30;
    var p=a.blockPosition().offset((int)(Math.sin(angle)*dist),0,(int)(Math.cos(angle)*dist));
    if(!w.hasChunkAt(p)||!com.tnc.tnc.world.WildPlantIslandBounds.allows(w,new ChunkPos(p))||!safe(w,p))continue;
    if(cave){p=caveFloor(w,p);if(p==null)continue;}
    else p=w.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p);
    var k=choose(w,p,cave,rare);if(near.stream().anyMatch(m->m.kind==k))continue;
    if(k.swimming()){p=p.below(k==ISLAND_WHALE?16:1);if(!openWater(w,p))continue;}
    else if(k==STORM_RAY||k==CLOUD_SERPENT)p=p.above(65);
    else if(k==STALACTITE_BAT){while(w.isEmptyBlock(p.above())&&p.getY()<a.getY()+11)p=p.above();if(w.isEmptyBlock(p.above()))continue;}
    else if(!cave&&!w.getBlockState(p.below()).is(BlockTags.DIRT)&&!w.getBlockState(p.below()).is(BlockTags.SAND)&&!w.getBlockState(p.below()).is(Blocks.SNOW_BLOCK))continue;
    if(k.giant()&&!room(w,p,k))continue;
    if(!w.isInWorldBounds(p)||!safe(w,p)||w.getNearestPlayer(p.getX(),p.getY(),p.getZ(),10,false)!=null)continue;
    int count=k==CHIME_FINCH||k==MOON_FISH?4:k==SPRING_CAMEL?2:1;
    for(int n=0;n<count;n++){var q=p.east(n);if(!w.hasChunkAt(q)||k.swimming()&&!w.getFluidState(q).is(FluidTags.WATER))continue;
     var m=k.type.get().create(w);if(m==null)continue;m.moveTo(q.getX()+.5,q.getY(),q.getZ()+.5,0,0);if(w.noCollision(m))w.addFreshEntity(m);}
    break;
   }
  }
 }
 static void migration(ServerLevel w,ServerPlayer a){
  var birds=com.tnc.tnc.life.skywild.SkyHabitats.nearby(w,a);
  int room=com.tnc.tnc.life.skywild.SkyHabitats.SKY_LIMIT-birds.size();
  if(room<=0||birds.stream().anyMatch(b->b.species==com.tnc.tnc.life.skywild.SkySpecies.CRANE))return;
  var type=com.tnc.tnc.life.skywild.SkyWildRegistry.TYPES.get(com.tnc.tnc.life.skywild.SkySpecies.CRANE);
  var anchor=a.blockPosition().above(25);long flock=w.random.nextLong();
  for(int i=0;i<room;i++){var p=anchor.offset((i%2==0?1:-1)*(i/2)*3,i%3,20+i/2*3);if(!w.hasChunkAt(p)||!w.isEmptyBlock(p))continue;
   var bird=type.create(w);if(bird==null)continue;bird.setPos(c(p));bird.joinFlock(flock,i,anchor,Math.PI);w.addFreshEntity(bird);}
 }
 @SubscribeEvent public static void noise(BlockEvent.BreakEvent e){if(e.getLevel() instanceof ServerLevel w)for(var m:w.getEntitiesOfClass(Wildling.class,new AABB(e.getPos()).inflate(13),m->m.kind==STALACTITE_BAT)){m.show(140);tone(w,m.blockPosition(),SoundEvents.BAT_TAKEOFF,.9f);}}
 @SubscribeEvent public static void habits(LivingEvent.LivingTickEvent e){
  if(!(e.getEntity() instanceof PastureAnimal m)||!(m.level() instanceof ServerLevel w)||m.owner()!=null||m.hasHome()||m.tickCount%40!=0||w.dimension()!=Level.OVERWORLD)return;
  Player a=w.getNearestPlayer(m,30);if(a==null)return;var p=m.blockPosition();double d=a.distanceToSqr(m);var data=m.getPersistentData();
  if(m.isBaby()){
   var snare=find(w,p,2,b->b.is(Wonders.PLANTS.get(Wonders.Kind.SNARE).get()));
   if(snare!=null&&p.closerThan(snare,1.8)&&!data.getBoolean("Escaped")){awaken(w,snare);m.getNavigation().stop();if(m.tickCount%80==0)tone(w,p,SoundEvents.FOX_AMBIENT,1.5f);if(w.getBlockState(snare).getValue(WonderPlant.PHASE)==3)data.putBoolean("Escaped",true);return;}
   var family=w.getEntitiesOfClass(PastureAnimal.class,m.getBoundingBox().inflate(24),o->o.getType()==m.getType()&&!o.isBaby()&&o.owner()==null);
   if(family.isEmpty()){if(d<36&&m.isFood(a.getMainHandItem()))data.putUUID("Guide",a.getUUID());if(data.hasUUID("Guide")&&a.getUUID().equals(data.getUUID("Guide")))m.getNavigation().moveTo(a,1);if(m.tickCount%160==0)tone(w,p,SoundEvents.FOX_AMBIENT,1.25f);}
   else if(data.hasUUID("Guide")){var parent=family.get(0);parent.getNavigation().moveTo(m,1);m.getNavigation().moveTo(parent,1);if(parent.distanceToSqr(m)<6){data.remove("Guide");motes(w,ParticleTypes.HEART,m.position(),5,.6);}}return;}
  Wonders.Kind flower=switch(m.speciesId()){
   case "dusk_lantern_deer"->Wonders.Kind.FOOTSTEP;case "mirrorwing_moth"->Wonders.Kind.WISH;case "prismatic_antelope"->Wonders.Kind.GRAIN;case "drumbelly_otter"->Wonders.Kind.OASIS;case "mistbelly_otter"->Wonders.Kind.BOAT;case "starfelt_hare"->Wonders.Kind.MAW;default->null;};
  if(flower==null)return;
  if(flower==Wonders.Kind.WISH&&w.isNight()){var lamp=find(w,p,5,b->b.getLightEmission()>8&&b.getBlock() instanceof WonderPlant);if(lamp!=null){double angle=m.getId()+m.tickCount*.06;m.getNavigation().moveTo(lamp.getX()+Math.sin(angle),lamp.getY()+1, lamp.getZ()+Math.cos(angle),1);}}
  var q=find(w,p,6,b->b.is(Wonders.PLANTS.get(flower).get()));
  if(flower==Wonders.Kind.MAW&&q!=null){Vec3 away=m.position().subtract(c(q)).normalize().scale(5).add(m.position());m.getNavigation().moveTo(away.x,away.y,away.z,1.3);return;}
  if(flower==Wonders.Kind.FOOTSTEP&&w.isNight()){motes(w,ParticleTypes.GLOW,m.position().add(0,1.6,0),5,.21);if(d<20&&a.isSprinting()){var flee=m.position().subtract(a.position()).normalize().scale(7).add(m.position());m.getNavigation().moveTo(flee.x,flee.y,flee.z,1.45);}else if(a.isCrouching()&&d<90){var water=findWater(w,p,10);if(water!=null)m.getNavigation().moveTo(water.getX(),water.getY(),water.getZ(),.8);m.getLookControl().setLookAt(a);}}
  if(q==null)return;
  if(flower==Wonders.Kind.OASIS){var pond=findWater(w,p,7);if(pond!=null)q=pond;}
  if(flower==Wonders.Kind.BOAT){var ferries=w.getEntitiesOfClass(LeafFerry.class,new AABB(q).inflate(4));if(!ferries.isEmpty()&&!ferries.get(0).isVehicle())m.startRiding(ferries.get(0));return;}
  if(flower==Wonders.Kind.GRAIN&&d<49){for(var other:w.getEntitiesOfClass(PastureAnimal.class,new AABB(p).inflate(12),o->o.owner()==null&&o.getType()==m.getType())){var dest=other.position().subtract(a.position()).normalize().scale(9).add(other.position());other.getNavigation().moveTo(dest.x,dest.y,dest.z,1.4);motes(w,ParticleTypes.END_ROD,other.position().add(0,1,0),4,.3);}}
  if(flower==Wonders.Kind.WISH||flower==Wonders.Kind.OASIS)m.getNavigation().moveTo(q.getX()+.5,q.getY(),q.getZ()+.5,.82);
  if(p.closerThan(q,3))awaken(w,q);
 }
}
