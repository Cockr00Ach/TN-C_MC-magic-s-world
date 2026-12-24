package com.tnc.tnc.titles;

import com.tnc.tnc.skyweather.SkyWeather;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import static com.tnc.tnc.titles.Title.*;
import static com.tnc.tnc.titles.Titles.*;

@Mod.EventBusSubscriber(modid="tnc")
public final class TitleEffects {
    private static final UUID MOD=UUID.fromString("bfcc833c-4d37-4703-a284-39f970174cd5");
    private static void modifier(LivingEntity p,Attribute type,double value,boolean flat){
        var attr=p.getAttribute(type);
        if(attr==null)return;
        var old=attr.getModifier(MOD);
        if(old!=null&&old.getAmount()==value)return;
        if(old!=null)attr.removeModifier(MOD);
        if(value!=0)attr.addTransientModifier(new AttributeModifier(MOD,"tnc.title",value,
            flat?AttributeModifier.Operation.ADDITION:AttributeModifier.Operation.MULTIPLY_TOTAL));
        if(type==Attributes.MAX_HEALTH&&p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
    }
    static void refresh(ServerPlayer p){
        var a=active(p);var l=p.serverLevel();var pos=p.blockPosition();
        for(Attribute type:List.of(Attributes.ATTACK_DAMAGE,Attributes.MAX_HEALTH,Attributes.ARMOR))
            modifier(p,type,a==CROWN?.1:0,false);
        modifier(p,Attributes.LUCK,a==LUCK?5:0,true);
        modifier(p,ForgeMod.SWIM_SPEED.get(),a==DIVER?.15:0,false);
        var n=data(p);
        boolean woods=l.getBiome(pos).is(BiomeTags.IS_FOREST);
        double speed=0;
        if(a==WOOD&&woods)speed=.15;
        if(a==GROVE&&woods)speed=.1;
        if(a==WANDER&&!fighting(p))speed=.15;
        if(a==HOME&&!fighting(p)&&p.getRespawnPosition()!=null&&l.dimension()==p.getRespawnDimension()){
            var to=p.getRespawnPosition().getCenter().subtract(p.position());
            var motion=p.position().subtract(p.xo,p.yo,p.zo);
            if(to.length()>200&&motion.dot(to)>0)speed=.2;
        }
        if(a==THUNDER&&(l.isThundering()||SkyWeather.titleWeather(l)>0&&SkyWeather.titleWeather(l)<4))speed=.15;
        if(a==SPRING&&!fighting(p)&&SkyWeather.titleSeason(l)==0&&l.canSeeSky(pos))speed=.15;
        if(a==QUAKE&&n.getLong("escape")>now(p))speed=.2;
        if(!fighting(p)&&n.getLong("lit")>now(p))speed=Math.max(speed,.1);
        modifier(p,Attributes.MOVEMENT_SPEED,speed,false);
        if(p.getVehicle() instanceof AbstractHorse mount)
            modifier(mount,Attributes.MOVEMENT_SPEED,a==FEATHER?.15:a==HORSE?.1:0,false);
    }
    @SubscribeEvent public static void leave(net.minecraftforge.event.entity.EntityMountEvent e){
        if(e.isDismounting()&&e.getEntityMounting() instanceof ServerPlayer&&e.getEntityBeingMounted() instanceof AbstractHorse h)
            modifier(h,Attributes.MOVEMENT_SPEED,0,false);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||!p.isAlive()||p.isSpectator())return;
        var a=active(p);var n=data(p);int tick=p.tickCount;
        TitleCombat.tick(p);
        if(tick%10==0)refresh(p);
        if(tick%5==0)TitleWork.footprints(p);
        if(tick%20==0){TitleLife.tick(p);if(a!=null)TitleWork.hints(p);}
        if(a==GROVE&&tick%100==0&&p.level().getBiome(p.blockPosition()).is(BiomeTags.IS_FOREST))p.heal(1);
        if(a==SPRING&&tick%100==0&&!fighting(p)&&SkyWeather.titleSeason(p.serverLevel())==0
            &&p.level().canSeeSky(p.blockPosition())&&p.walkDist>p.walkDistO)p.heal(1);
        if(a==WANDER&&p.isSprinting()&&p.onGround()){
            var food=p.getFoodData();
            float dist=(float)p.getDeltaMovement().horizontalDistance();
            food.setExhaustion(Math.max(0,food.getExhaustionLevel()-Math.min(.012f,dist*.03f)));
        }
        if(a==SNOW&&p.level().getBlockState(p.blockPosition()).is(Blocks.POWDER_SNOW)){
            p.setIsInPowderSnow(false);p.setTicksFrozen(0);
        }

        if(a==BOAT&&p.getVehicle() instanceof Boat boat&&boat.getControllingPassenger()==p&&boat.getPassengers().size()>1&&boat.isInWater()){
            var v=boat.getDeltaMovement();double s=v.horizontalDistance();
            if(s>.04&&s<.45)boat.setDeltaMovement(v.multiply(1.02,1,1.02));
        }
        if(tick%10==0){
            if(a==GUIDE||a==TORCH&&p.isHolding(Items.TORCH)){
                int r=a==GUIDE?16:12;
                for(var other:p.serverLevel().players())if(other==p||other.isAlliedTo(p)&&p.distanceToSqr(other)<=r*r)
                    data(other).putLong(a==GUIDE?"air":"lit",now(p)+12);
            }
            if(a==ARCHER&&p.getUseItem().getItem() instanceof BowItem&&p.getTicksUsingItem()>=20){
                var hit=p.pick(96,0,false);
                TitleCombat.hint(p,"距离  "+Math.round(p.getEyePosition().distanceTo(hit.getLocation()))+" 格");
            }
            if(a==BONES)for(var s:p.level().getEntitiesOfClass(AbstractSkeleton.class,p.getBoundingBox().inflate(24)))
                if(s.getTarget()==p&&s.isUsingItem()&&s.getTicksUsingItem()>=10){TitleCombat.hint(p,"骷髅正在瞄准你");break;}
            if(a==HOME&&p.isHolding(Items.CLOCK)&&p.getRespawnPosition()!=null&&p.getRespawnDimension()==p.level().dimension())
                point(p,p.getRespawnPosition(),"家");
            if(a==WANDER&&p.isHolding(Items.COMPASS)&&n.getString("campDim"+n.getInt("camp")).equals(p.level().dimension().location().toString()))
                point(p,BlockPos.of(n.getLong("campPos"+n.getInt("camp"))),"营地");
        }
        if(p.isUnderWater()&&p.getAirSupply()<p.getMaxAirSupply()){
            int period=a==GUIDE?2:a==DIVER?3:n.getLong("air")>now(p)?4:0;
            if(period>0&&tick%period==0)p.setAirSupply(p.getAirSupply()+1);
        }
    }
    static void point(ServerPlayer p,BlockPos to,String what){
        int dx=to.getX()-p.getBlockX(),dz=to.getZ()-p.getBlockZ();
        String dir=(Math.abs(dz)>2?(dz>0?"南":"北"):"")+(Math.abs(dx)>2?(dx>0?"东":"西"):"");
        TitleCombat.hint(p,what+"  "+dir+"  "+Math.round(Math.hypot(dx,dz))+" 格");
    }
    @SubscribeEvent public static void mine(PlayerEvent.BreakSpeed e){
        var p=e.getEntity();
        var a=p instanceof ServerPlayer?active(p):Title.of(p.getPersistentData().getString("tnc.clientPassive"));
        if(a==ORE&&e.getState().is(net.minecraftforge.common.Tags.Blocks.ORES))e.setNewSpeed(e.getNewSpeed()*1.25f);
        if(a==TOOLS&&p.getMainHandItem().getDestroySpeed(e.getState())>1){
            int lvl=p.getMainHandItem().getEnchantmentLevel(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY);
            e.setNewSpeed((e.getNewSpeed()+(lvl==0?2:2*lvl+1))*1.15f);
        }
    }
}
