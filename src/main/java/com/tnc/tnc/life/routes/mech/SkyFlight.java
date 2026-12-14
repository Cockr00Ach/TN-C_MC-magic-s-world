package com.tnc.tnc.life.routes.mech;

import com.tnc.tnc.life.routes.RouteChargeLedger;
import com.tnc.tnc.life.routes.RouteMechItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class SkyFlight {
    private static final String INPUT="TncThrustUntil";
    private static final String CONTROLS="TncFlightControls";
    private static final String HOVER="TncFlightHover";
    private static final String METEOR="TncMeteorFlight";
    static final double METEOR_ENTER=3.6, METEOR_EXIT=3.25;
    private static final DustParticleOptions COMET_CORE=new DustParticleOptions(new Vector3f(1f,.93f,.79f),1.55f);
    private static final DustParticleOptions COMET_FLAME=new DustParticleOptions(new Vector3f(1f,.52f,.19f),1.4f);
    private static final DustParticleOptions COMET_WAKE=new DustParticleOptions(new Vector3f(.66f,.47f,1f),.95f);
    static final int BRAKE=0, CRUISE=1, BOOST=2;
    static int cost(int mode){return switch(mode){case BRAKE->1;case BOOST->9;default->3;};}
    static double speed(int mode){return switch(mode){case BRAKE->0;case BOOST->6;default->1.65;};}

    public static boolean ready(Player p,ItemStack suit){
        if(p.getItemBySlot(EquipmentSlot.CHEST)!=suit||!(suit.getItem() instanceof RouteMechItem)
                ||!p.isAlive()||p.isSpectator()||p.isPassenger()||p.isInWaterOrBubble()||p.getAbilities().flying)return false;
        return p.isCreative()||(p instanceof ServerPlayer sp?RouteChargeLedger.get(sp.serverLevel()).amount(suit)>0:
                suit.hasTag()&&suit.getTag().getInt("ChargedMana")>0);
    }
    static void thrust(Player p,boolean held){
        if(!held){p.getPersistentData().remove(INPUT);return;}
        if(p.isFallFlying()&&ready(p,p.getItemBySlot(EquipmentSlot.CHEST)))
            p.getPersistentData().putLong(INPUT,p.level().getGameTime()+14);
    }
    static void controls(Player p,int bits){
        if(!p.isFallFlying()||!ready(p,p.getItemBySlot(EquipmentSlot.CHEST)))bits=0;
        thrust(p,(bits&1)!=0);
        p.getPersistentData().putInt(CONTROLS,bits&63);
        p.getPersistentData().putLong(CONTROLS+"Until",p.level().getGameTime()+14);
    }

    public static boolean braking(Player p){
        return !MachIntegration.active()&&p.isFallFlying()&&p.isShiftKeyDown()&&ready(p,p.getItemBySlot(EquipmentSlot.CHEST));
    }

    static boolean hovering(Player p){
        return braking(p)&&p.getPersistentData().getBoolean(HOVER);
    }

    static Vec3 hoverMotion(int bits,float yaw,float pitch){
        int forward=((bits>>1)&1)-((bits>>2)&1);
        int sideways=((bits>>3)&1)-((bits>>4)&1);
        Vec3 horizontal=new Vec3(sideways,0,forward).normalize().yRot((float)-Math.toRadians(yaw)).scale(.13);
        return horizontal.add(0,(bits&32)==0?0:pitch>32?-.10:.10,0);
    }

    static int mode(Player p,ItemStack s){
        if(p.isShiftKeyDown())return BRAKE;
        long now=p.level().getGameTime();
        if(p.getPersistentData().getLong(INPUT)<=now)return CRUISE;
        return BOOST;
    }
    // Forge calls this from the server's fall-flying update. No client supplied velocity or charge.
    public static boolean power(Player p,ItemStack s){
        if(!(p instanceof ServerPlayer sp))return ready(p,s);
        var bank=RouteChargeLedger.get(sp.serverLevel());
        if(ready(p,s)){
            if(p.isCreative())return true;
            int payment=Math.min(bank.amount(s),cost(mode(p,s)));
            if(bank.spend(s,payment)&&bank.amount(s)>0)return true;
        }
        sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,140,0,false,false));
        sp.setDeltaMovement(sp.getDeltaMovement().scale(.12));sp.hurtMarked=true;
        sp.displayClientMessage(net.minecraft.network.chat.Component.literal("推进中止 · 缓降"),true);
        return false;
    }
    static Vec3 steer(Vec3 motion,Vec3 look,int mode){
        if(mode==BRAKE)return motion.scale(.36);
        double limit=speed(mode);
        double next=Math.min(limit,Math.min(9,motion.length())+(mode==CRUISE?.105:.19));
        Vec3 heading=motion.lengthSqr()<.01||motion.dot(look)<0?look:motion.normalize().lerp(look,.38).normalize();
        return heading.scale(next).add(0,.021,0);
    }
    static boolean clear(Player p,Vec3 v){
        var level=p.level();
        var box=p.getBoundingBox().expandTowards(v);
        return box.maxY<level.getMaxBuildHeight()&&box.minY>level.getMinBuildHeight()
            &&level.getWorldBorder().isWithinBounds(box)
            &&level.hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))
            &&level.noCollision(p,box);
    }
    @SubscribeEvent public static void fly(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.START||MachIntegration.active())return;
        Player p=event.player;
        if(p.level().isClientSide&&!p.isLocalPlayer())return;
        if(!p.isFallFlying()){
            if(p.getPersistentData().contains(INPUT))thrust(p,false);
            p.getPersistentData().remove(METEOR);
            p.getPersistentData().remove(HOVER);
            p.getPersistentData().remove(CONTROLS+"Until");
            return;
        }
        ItemStack s=p.getItemBySlot(EquipmentSlot.CHEST);
        if(!ready(p,s)){p.getPersistentData().remove(METEOR);return;}
        int mode=mode(p,s);
        Vec3 old=p.getDeltaMovement(),v=steer(old,p.getLookAngle(),mode);
        var data=p.getPersistentData();
        if(mode==BRAKE){
            boolean stationary=data.getBoolean(HOVER)||old.lengthSqr()<.22*.22;
            data.putBoolean(HOVER,stationary);
            if(stationary){
                int bits=data.getLong(CONTROLS+"Until")>p.level().getGameTime()?data.getInt(CONTROLS):0;
                v=hoverMotion(bits,p.getYRot(),p.getXRot());
            }
        }else data.remove(HOVER);
        // Keep braking possible even when looking directly at an ungenerated chunk or cliff.
        if(!clear(p,v.scale(1.65))){
            v=mode==BRAKE?Vec3.ZERO:p.getLookAngle().scale(.22);
            if(!clear(p,v))v=Vec3.ZERO;
        }
        p.setDeltaMovement(v);
        p.fallDistance=0;
        if(p.level() instanceof ServerLevel level){
            meteor(level,p,v,mode);
            if(mode==BRAKE&&old.lengthSqr()>1&&v.lengthSqr()<=1){
                level.playSound(null,p.blockPosition(),SoundEvents.FIRE_EXTINGUISH,SoundSource.PLAYERS,.7f,1.4f);
            }
        }
    }

    static boolean meteorActive(int mode,double speed,boolean alreadyActive){
        return mode>=BOOST&&speed>=(alreadyActive?METEOR_EXIT:METEOR_ENTER);
    }

    private static void meteor(ServerLevel level,Player player,Vec3 velocity,int mode){
        var data=player.getPersistentData();
        boolean active=data.getBoolean(METEOR);
        double speed=velocity.length();
        if(!meteorActive(mode,speed,active)){
            data.remove(METEOR);
            return;
        }

        Vec3 axis=velocity.scale(1/speed);
        Vec3 center=player.position().add(0,player.getBbHeight()*.55,0);
        if(!active){
            data.putBoolean(METEOR,true);
            level.playSound(null,player.blockPosition(),SoundEvents.FIREWORK_ROCKET_BLAST,SoundSource.PLAYERS,1.1f,.66f);
            Vec3 side=axis.cross(new Vec3(0,1,0)).normalize();
            if(side.lengthSqr()<.5)side=new Vec3(1,0,0);
            Vec3 up=axis.cross(side);
            for(int i=0;i<12;i++){
                double angle=i*Math.PI/6;
                Vec3 ray=side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                Vec3 at=center.add(ray.scale(.8));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK,at.x,at.y,at.z,0,ray.x,ray.y,ray.z,.36);
            }
        }
        level.sendParticles(COMET_CORE,center.x,center.y,center.z,5,.31,.25,.31,0);
        // Fill each tick's travel with a continuous wake, even at maximum speed.
        int points=(int)Math.ceil(speed/.8);
        for(int i=1;i<=points;i++){
            double distance=speed*i/points;
            Vec3 at=center.subtract(axis.scale(distance));
            var dust=i*2<=points?COMET_FLAME:COMET_WAKE;
            double scatter=.13+.36*i/points;
            level.sendParticles(dust,at.x,at.y,at.z,1,scatter,scatter,scatter,0);
        }
    }
}
