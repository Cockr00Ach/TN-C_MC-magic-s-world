package com.tnc.tnc.home;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.adventure.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=TNMod.MODID)
public final class PropertyGuidance {
    public static String look(ServerPlayer p,String id){
        var plot=PlotCatalog.find(id);
        var level=p.serverLevel();
        if(!PlotCatalog.available(p.server,plot)||level!=com.tnc.tnc.world.SkyIslandWorlds.island(p.server)
                ||!p.isAlive()||p.isSpectator()||p.isPassenger()||com.tnc.tnc.combat.DownedCombat.isDowned(p))
            return "现在无法前往看房。";
        var o=HousingService.sourceOrigin(level);
        if(o==null)return "房源尚未就绪。";
        var deed=HousingService.home(p.server,id);
        if(deed.hasUUID("Owner")&&!deed.getUUID("Owner").equals(p.getUUID()))return "这套住宅已经售出。";
        var door=o.offset(plot.entry());
        for(int r=0;r<=3;r++)for(int dy:new int[]{0,1,-1,2,-2})
            for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
                var at=door.offset(dx,dy,dz);
                if(!level.getWorldBorder().isWithinBounds(at)||!level.getBlockState(at.below()).isFaceSturdy(level,at.below(),net.minecraft.core.Direction.UP)
                        ||!level.getBlockState(at).isAir()||!level.getBlockState(at.above()).isAir())continue;
                var floor=level.getBlockState(at.below());
                if(floor.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)||floor.is(net.minecraft.world.level.block.Blocks.CACTUS)
                        ||floor.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)||floor.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE))continue;
                var feet=net.minecraft.world.phys.Vec3.atBottomCenterOf(at);
                if(!level.noCollision(p,p.getBoundingBox().move(feet.subtract(p.position()))))continue;
                var center=o.offset(plot.min()).getCenter().add(o.offset(plot.max()).getCenter()).scale(.5);
                float yaw=(float)Math.toDegrees(Math.atan2(feet.x-center.x,center.z-feet.z));
                p.teleportTo(level,feet.x,feet.y,feet.z,yaw,0);
                p.fallDistance=0;
                p.getPersistentData().remove("TncPropertyRoute");
                return "已抵达"+plot.number()+"号"+plot.name()+"。";
            }
        p.getPersistentData().putString("TncPropertyRoute",id);String line="米洛："+plot.number()+"号"+plot.name()+"，位置 "+o.offset(plot.entry()).toShortString()+"。到门口后实地看看，再回来决定。";p.sendSystemMessage(Component.literal(line));return line;
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.tickCount%20!=0||p.serverLevel()!=com.tnc.tnc.world.SkyIslandWorlds.island(p.server))return;var o=HousingService.sourceOrigin(p.serverLevel());if(o==null)return;
        for(var plot:PlotCatalog.ALL)if(PlotCatalog.available(p.server,plot)&&o.offset(plot.entry()).closerToCenterThan(p.position(),8)){if(!AdventureService.profile(p).hasMilestone("viewed_"+plot.id())){AdventureService.milestone(p,"viewed_"+plot.id());p.sendSystemMessage(Component.literal("你已到达"+plot.number()+"号"+plot.name()+"。门牌与边界已记录；回银行可以办理购买。"));}}
        String id=p.getPersistentData().getString("TncPropertyRoute");var a=PlotCatalog.find(id);if(!PlotCatalog.available(p.server,a)){if(!id.isEmpty())p.getPersistentData().remove("TncPropertyRoute");return;}var target=o.offset(a.entry());double distance=Math.sqrt(target.distToCenterSqr(p.position()));
        if(distance<8){p.getPersistentData().remove("TncPropertyRoute");return;}
        int dx=target.getX()-p.blockPosition().getX(),dz=target.getZ()-p.blockPosition().getZ();String direction=(dz>5?"南":dz<-5?"北":"")+(dx>5?"东":dx<-5?"西":"");p.displayClientMessage(Component.literal("看房指引 · "+a.number()+"号"+a.name()+" · 向"+direction+"约"+(int)distance+"米 · "+target.toShortString()),true);
    }
}
