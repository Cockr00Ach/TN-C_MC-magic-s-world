package com.tnc.tnc.home;
import com.tnc.tnc.TNMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.player.PlayerEvent;
import com.tnc.tnc.adventure.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=TNMod.MODID)
public final class PropertyGuidance {
    private static final String TOUR="TncHouseVisit";
    public static boolean visiting(ServerPlayer p){return p.getPersistentData().contains(TOUR,10);}

    public static String look(ServerPlayer p,String id){
        var plot=PlotCatalog.find(id);
        var level=p.serverLevel();
        if(visiting(p)||!PlotCatalog.available(p.server,plot)||level!=com.tnc.tnc.world.SkyIslandWorlds.island(p.server)
                ||!p.isAlive()||p.isSpectator()||p.isPassenger()||p.isSleeping()||com.tnc.tnc.combat.DownedCombat.isDowned(p))
            return "现在无法前往看房。";
        var o=HousingService.sourceOrigin(level);
        if(o==null)return "房源尚未就绪。";
        var deed=HousingService.home(p.server,id);
        if(deed.hasUUID("Owner")&&!deed.getUUID("Owner").equals(p.getUUID()))return "这套住宅已经售出。";
        var door=o.offset(plot.entry());
        var t=new CompoundTag();
        t.putString("House",id);
        t.putDouble("X",p.getX());t.putDouble("Y",p.getY());t.putDouble("Z",p.getZ());
        t.putFloat("Yaw",p.getYRot());t.putFloat("Pitch",p.getXRot());
        t.putInt("Mode",p.gameMode.getGameModeForPlayer().getId());
        t.putBoolean("Flying",p.getAbilities().flying);
        t.putInt("Time",6000);
        p.getPersistentData().put(TOUR,t);
        if(!p.setGameMode(GameType.SPECTATOR)){
            p.getPersistentData().remove(TOUR);
            return "无法进入旁观看房。";
        }
        p.getPersistentData().remove("TncPropertyRoute");
        var center=o.offset(plot.min()).getCenter().add(o.offset(plot.max()).getCenter()).scale(.5);
        float yaw=(float)Math.toDegrees(Math.atan2(door.getX()+.5-center.x,center.z-door.getZ()-.5));
        p.teleportTo(level,door.getX()+.5,door.getY()+.2,door.getZ()+.5,yaw,0);
        p.fallDistance=0;
        p.sendSystemMessage(Component.literal("旁观看房 · 按 Esc 点击「看完了」返回，最多停留 5 分钟。"));
        return "已抵达"+plot.number()+"号"+plot.name()+"。";
    }

    public static void finish(ServerPlayer p){
        if(!visiting(p))return;
        var tag=p.getPersistentData().getCompound(TOUR);
        var island=com.tnc.tnc.world.SkyIslandWorlds.island(p.server);
        if(island==null)return;
        p.setCamera(p);
        p.teleportTo(island,tag.getDouble("X"),tag.getDouble("Y"),tag.getDouble("Z"),tag.getFloat("Yaw"),tag.getFloat("Pitch"));
        var mode=GameType.byId(tag.getInt("Mode"));
        if(p.gameMode.getGameModeForPlayer()!=mode&&!p.setGameMode(mode))return;
        p.getAbilities().flying=p.getAbilities().mayfly&&tag.getBoolean("Flying");
        p.onUpdateAbilities();
        p.fallDistance=0;
        p.getPersistentData().remove(TOUR);
        p.displayClientMessage(Component.literal("看房结束 · 已回到出发处"),true);
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof ServerPlayer p)finish(p);
    }

    private static void tourTick(ServerPlayer p){
        var t=p.getPersistentData().getCompound(TOUR);
        var plot=PlotCatalog.find(t.getString("House"));
        int time=t.getInt("Time")-1;t.putInt("Time",time);
        if(time<=0||plot==null||!p.isSpectator()||p.serverLevel()!=com.tnc.tnc.world.SkyIslandWorlds.island(p.server)){
            finish(p);AdventureService.sync(p,false,"");return;
        }
        var origin=HousingService.sourceOrigin(p.serverLevel());
        if(origin==null){finish(p);AdventureService.sync(p,false,"");return;}
        if(p.getCamera()!=p)p.setCamera(p);
        var door=origin.offset(plot.entry());
        var bounds=net.minecraft.world.phys.AABB.encapsulatingFullBlocks(origin.offset(plot.min()),origin.offset(plot.max())).inflate(6,2,6);
        if(!bounds.contains(p.position())){
            p.teleportTo(p.serverLevel(),door.getX()+.5,door.getY()+.2,door.getZ()+.5,p.getYRot(),0);
            return;
        }
        if(time==5999||time%20==0){
            if(!AdventureService.profile(p).hasMilestone("viewed_"+plot.id()))AdventureService.milestone(p,"viewed_"+plot.id());
            p.displayClientMessage(Component.literal(plot.name()+"  ·  Esc → 看完了  ·  "+((time+19)/20)+" 秒"),true);
        }
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p) )return; if(visiting(p)){tourTick(p);return;} if(p.tickCount%20!=0||p.serverLevel()!=com.tnc.tnc.world.SkyIslandWorlds.island(p.server))return;var o=HousingService.sourceOrigin(p.serverLevel());if(o==null)return;
        if(p.isSpectator())return;
        for(var plot:PlotCatalog.ALL)if(PlotCatalog.available(p.server,plot)&&o.offset(plot.entry()).closerToCenterThan(p.position(),8)){if(!AdventureService.profile(p).hasMilestone("viewed_"+plot.id())){AdventureService.milestone(p,"viewed_"+plot.id());p.sendSystemMessage(Component.literal("你已到达"+plot.number()+"号"+plot.name()+"。门牌与边界已记录；回银行可以办理购买。"));}}
        String id=p.getPersistentData().getString("TncPropertyRoute");var a=PlotCatalog.find(id);if(!PlotCatalog.available(p.server,a)){if(!id.isEmpty())p.getPersistentData().remove("TncPropertyRoute");return;}var target=o.offset(a.entry());double distance=Math.sqrt(target.distToCenterSqr(p.position()));
        if(distance<8){p.getPersistentData().remove("TncPropertyRoute");return;}
        int dx=target.getX()-p.blockPosition().getX(),dz=target.getZ()-p.blockPosition().getZ();String direction=(dz>5?"南":dz<-5?"北":"")+(dx>5?"东":dx<-5?"西":"");p.displayClientMessage(Component.literal("看房指引 · "+a.number()+"号"+a.name()+" · 向"+direction+"约"+(int)distance+"米 · "+target.toShortString()),true);
    }
}
