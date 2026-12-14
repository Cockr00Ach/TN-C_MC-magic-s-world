package com.tnc.wonders;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import static com.tnc.wonders.Encounter.*;
import com.tnc.tnc.life.pasture.PastureAnimal;

@Mod.EventBusSubscriber(modid="tncwonders")
public final class Neighbours {
 @SubscribeEvent public static void watch(LivingEvent.LivingTickEvent e){
  var m=e.getEntity();if(!(m.level() instanceof ServerLevel w)||w.dimension()!=net.minecraft.world.level.Level.OVERWORLD)return;
  if(m instanceof PastureAnimal otter&&otter.speciesId().equals("mistbelly_otter"))OtterRaft.tick(w,otter);
  if(m.tickCount%20!=0)return;
  if(!(m instanceof PastureAnimal||m instanceof com.tnc.tnc.life.skywild.SkyBird||m instanceof com.tnc.tnc.life.seawild.SeaCreature))return;
  if(m instanceof PastureAnimal animal&&(animal.owner()!=null||animal.hasHome()))return;
  var a=w.getNearestPlayer(m,48);if(a==null)return;var p=m.blockPosition();var v=m.position();var n=m.getPersistentData();
  String id=ForgeRegistries.ENTITY_TYPES.getKey(m.getType()).getPath();
  switch(id){
   case "lantern_nudibranch" -> {if(w.isNight()){motes(w,ParticleTypes.GLOW,v,4,.25);if(m.distanceToSqr(a)<14)line(w,v,a.position(),ParticleTypes.GLOW,7);}}
   case "windchime_crane" -> {if(w.getDayTime()%24000<2200&&m.tickCount%140==0){tone(w,p,SoundEvents.PARROT_AMBIENT,.64f);var q=WildLife.find(w,p.below(18),6,b->b.is(Wonders.PLANTS.get(Wonders.Kind.GLIDER).get()));if(q!=null)WildLife.awaken(w,q);}
    if(m.isVehicle()&&m.tickCount>=n.getInt("LandAt")){for(var passenger:m.getPassengers())if(passenger instanceof LivingEntity living)living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING,420));m.ejectPassengers();}}
   case "mistbelly_otter" -> {if(m.isInWater()&&m.tickCount%120==0){tone(w,p,SoundEvents.STONE_HIT,1.6f);motes(w,ParticleTypes.SPLASH,v,6,.2);
     if(m.distanceToSqr(a)<16&&w.random.nextInt(12)==0&&w.getGameTime()>n.getLong("GiftAt")){m.spawnAtLocation(net.minecraft.world.item.Items.PRISMARINE_CRYSTALS);n.putLong("GiftAt",w.getGameTime()+24000);}}
    if(!m.isPassenger()&&!m.hasEffect(OtterRaft.FLOAT.get())){var fs=w.getEntitiesOfClass(LeafFerry.class,m.getBoundingBox().inflate(2));if(!fs.isEmpty())m.startRiding(fs.get(0));}}
   case "mirrorwing_moth" -> {if(w.isNight()&&a.isCrouching()&&a.getMainHandItem().isEmpty()&&a.getDeltaMovement().horizontalDistanceSqr()<.002&&m.distanceToSqr(a)<8){var hand=a.getEyePosition().add(a.getLookAngle().scale(.6)).add(0,-.38,0);m.setDeltaMovement(hand.subtract(v).scale(.25));motes(w,ParticleTypes.GLOW,v,2,.1);}}
   case "prismatic_antelope" -> {if(m.getDeltaMovement().horizontalDistanceSqr()>.01)motes(w,new DustParticleOptions(new org.joml.Vector3f(.4f+.55f*w.random.nextFloat(),.65f,.95f),.65f),v.add(0,1.4,0),4,.15);}
  }
 }
 @SubscribeEvent public static void ride(PlayerInteractEvent.EntityInteract e){
  if(!(e.getTarget() instanceof com.tnc.tnc.life.skywild.SkyBird b)||!(e.getEntity() instanceof ServerPlayer a)||!a.isCrouching()||!e.getItemStack().isEmpty()||b.isVehicle()||!ForgeRegistries.ENTITY_TYPES.getKey(b.getType()).getPath().equals("windchime_crane"))return;
  if(a.startRiding(b)){b.getPersistentData().putInt("LandAt",b.tickCount+200);e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);e.setCanceled(true);}
 }
}

