package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Blocks;

@Mod.EventBusSubscriber(modid="tnc")
public final class SoulBloom {
    private static final String KEY="TncSoulBloom";
    static CompoundTag record(ServerPlayer p){
        var tag=p.getPersistentData();
        if(!tag.contains(Player.PERSISTED_NBT_TAG))tag.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return tag.getCompound(Player.PERSISTED_NBT_TAG);
    }
    static boolean same(CompoundTag t,RouteNodeEntity n){
        var data=n.getPersistentData();
        return data.hasUUID(KEY)&&t.hasUUID("Bloom")&&t.getUUID("Bloom").equals(data.getUUID(KEY))
            &&n.getBlockPos().asLong()==t.getLong("Pos");
    }
    static void use(ServerPlayer p,RouteNodeEntity n){
        if(p.level().dimension()!=Level.OVERWORLD){say(p,"命魂莲只能在主世界扎根");return;}
        var r=record(p);var t=r.getCompound(KEY);
        if(p.isShiftKeyDown()&&p.getMainHandItem().isEmpty()){
            if(same(t,n))t.putBoolean("Paused",!t.getBoolean("Paused"));
            else{
                if(t.hasUUID("Bloom")&&!t.getBoolean("Paused")){
                    if(n.getPersistentData().getLong("Confirm")<=p.level().getGameTime()){
                        n.getPersistentData().putLong("Confirm",p.level().getGameTime()+100);
                        say(p,"五秒内再次确认改绑，旧莲的命瓣、储备和进度将清空");return;
                    }
                }
                n.getPersistentData().remove("Confirm");
                UUID id=UUID.randomUUID();n.getPersistentData().putUUID(KEY,id);n.setChanged();
                t=new CompoundTag();t.putUUID("Bloom",id);t.putLong("Pos",n.getBlockPos().asLong());r.put(KEY,t);
            }
        }
        say(p,same(t,n)?status(t):"潜行空手右击绑定命魂莲 · 周围留一处安全落脚点");
    }
    private static String status(CompoundTag t){
        return (t.getBoolean("Paused")?"已休眠":t.getInt("Buffer")<2?"断魔":"守命")+" · 花瓣 "+t.getInt("Growth")/36+"% · 花心 "+t.getInt("Reserve")+"/12000 M · 缓存 "+t.getInt("Buffer")+"/1200 M";
    }
    private static void say(ServerPlayer p,String s){p.displayClientMessage(Component.literal(s),true);}
    private static void fill(RouteNodeEntity n,CompoundTag t,String key,int limit,int rate){
        int amount=Math.min(n.mana,Math.min(rate,limit-t.getInt(key)));
        if(amount>0&&n.spend(amount))t.putInt(key,t.getInt(key)+amount);
    }
    @SubscribeEvent public static void online(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.tickCount%20!=0)return;
        var t=record(p).getCompound(KEY);
        if(!t.hasUUID("Bloom")||t.getBoolean("Paused"))return;
        var l=p.server.overworld();var pos=BlockPos.of(t.getLong("Pos"));
        RouteNodeEntity n=null;
        if(l.hasChunkAt(pos)){
            if(!(l.getBlockEntity(pos) instanceof RouteNodeEntity node)||node.kind()!=RouteKind.SOUL_LOTUS||!same(t,node)||!node.mayUseOwner(p.getUUID())){
                t.putBoolean("Paused",true);return;
            }
            n=node;fill(n,t,"Buffer",1200,8);
        }
        if(t.getInt("Buffer")<2)return;
        t.putInt("Buffer",t.getInt("Buffer")-2);
        if(n==null)return;
        if(t.getInt("Growth")<3600&&n.spend(4))t.putInt("Growth",t.getInt("Growth")+1);
        fill(n,t,"Reserve",12000,20);
        n.status=status(t);
        if(t.getInt("Growth")==3600&&t.getInt("Reserve")==12000&&!t.getBoolean("BloomAward")){RouteProgress.award(p,"workshop/petal");t.putBoolean("BloomAward",true);}
        if(t.getInt("Growth")==3600)l.sendParticles(ParticleTypes.END_ROD,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,2,.23,.08,.23,.012);
    }
    private static BlockPos landing(ServerLevel l,BlockPos pos,UUID id){
        for(var d:Direction.Plane.HORIZONTAL){
            var b=pos.relative(d);
            if(!l.hasChunkAt(b)||!l.getWorldBorder().isWithinBounds(b)||!RouteAccess.allowed(l,b,id))continue;
            var floor=l.getBlockState(b.below());
            if(!floor.isFaceSturdy(l,b.below(),Direction.UP)||floor.is(Blocks.MAGMA_BLOCK)||floor.is(Blocks.CAMPFIRE)||floor.is(Blocks.SOUL_CAMPFIRE))continue;
            if(l.isEmptyBlock(b)&&l.isEmptyBlock(b.above())&&l.noCollision(new AABB(b).expandTowards(0,1,0)))return b;
        }
        return null;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void rescue(LivingDeathEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||p.isCreative()||p.isSpectator()||p.isPassenger()
            ||e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)||e.getSource().is(DamageTypes.GENERIC_KILL)
            ||e.getSource().getEntity() instanceof Player||p.getKillCredit() instanceof Player)return;
        var world=p.level().dimension();
        boolean inDungeon=com.tnc.tnc.dungeon.DungeonService.active(p);
        if(inDungeon){
            if(com.tnc.tnc.dungeon.DungeonService.recovering(p)||com.tnc.tnc.combat.DownedCombat.isDowned(p)
                ||com.tnc.tnc.dungeon.leyline.LeylineService.sealedMask(com.tnc.tnc.dungeon.DungeonService.run(p))!=0)return;
        }else if(world!=Level.OVERWORLD&&world!=Level.NETHER&&world!=Level.END)return;
        var t=record(p).getCompound(KEY);
        if(!t.hasUUID("Bloom")||t.getBoolean("Paused")||t.getInt("Buffer")<2||t.getInt("Growth")<3600||t.getInt("Reserve")<12000)return;
        var l=p.server.overworld();var pos=BlockPos.of(t.getLong("Pos"));
        if(!l.getWorldBorder().isWithinBounds(pos))return;
        l.getChunkAt(pos);
        if(!(l.getBlockEntity(pos) instanceof RouteNodeEntity n)||!same(t,n)||!n.mayUseOwner(p.getUUID()))return;
        var b=landing(l,pos,p.getUUID());if(b==null)return;
        t.putInt("Growth",0);t.putInt("Reserve",0);
        long departure=p.blockPosition().asLong();
        p.setHealth(1);
        p.teleportTo(l,b.getX()+.5,b.getY(),b.getZ()+.5,p.getYRot(),0);
        if(p.level()!=l||!p.blockPosition().equals(b)){
            t.putInt("Growth",3600);t.putInt("Reserve",12000);p.setHealth(0);return;
        }
        if(inDungeon){
            var dungeon=com.tnc.tnc.dungeon.DungeonData.get(p.server);
            dungeon.profile(p.getUUID()).putLong("ResumePos",departure);dungeon.setDirty();
            com.tnc.tnc.journey.Preparation.clearReady(p);
            p.getPersistentData().putLong("DungeonGateCooldown",l.getGameTime()+100);
        }
        e.setCanceled(true);p.setHealth(p.getMaxHealth());p.clearFire();p.fallDistance=0;
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);p.invulnerableTime=40;
        l.sendParticles(ParticleTypes.HAPPY_VILLAGER,b.getX()+.5,b.getY()+1,b.getZ()+.5,45,.45,.7,.45,.05);
        RouteProgress.award(p,"workshop/rescue");say(p,"命瓣破碎 · 已归家");
    }
}

