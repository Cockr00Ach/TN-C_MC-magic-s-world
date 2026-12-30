package com.tnc.tnc.tribe;

import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class TribeWorld {
    private static final Map<ServerLevel,SettlementSurvey> scans=new WeakHashMap<>();
    private static final int GRID=80;
    private static void survey(ServerLevel l,ServerPlayer p,Settlements data) {
        int a=Math.floorDiv(p.getBlockX(),GRID),b=Math.floorDiv(p.getBlockZ(),GRID);
        for(int i=0;i<9;i++){
            int gx=a+i%3-1,gz=b+i/3-1;
            long key=ChunkPos.asLong(gx,gz);
            if(data.checked(key))continue;
            Random rand=new Random(l.getSeed()^gx*341873128712L^gz*132897987541L);
            int x=gx*GRID+16+rand.nextInt(GRID-32),z=gz*GRID+16+rand.nextInt(GRID-32);
            if(!l.hasChunk(x>>4,z>>4))continue;
            BlockPos c=new BlockPos(x,l.getHeight(Heightmap.Types.WORLD_SURFACE,x,z),z);
            Tribe t=SettlementSurvey.classify(l,c);
            if(t==null||data.nearest(c,null,125)!=null||data.nearest(c,t,430)!=null){data.mark(key);continue;}
            var s=new SettlementSurvey(t,c,key);
            if(Math.abs(p.getBlockX()-x)<37&&Math.abs(p.getBlockZ()-z)<32)continue;
            if(s.available(l)){scans.put(l,s);return;}
        }
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.level instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD)return;
        long time=l.getGameTime();
        var scan=scans.get(l);
        if(scan!=null){
            try {
                if(scan.advance(l,Settlements.get(l)))scans.remove(l);
            } catch (RuntimeException problem) {
                scans.remove(l);
                Settlements.get(l).mark(scan.key);
                com.mojang.logging.LogUtils.getLogger().error("Settlement survey failed at {}",scan.candidate,problem);
            }
        }
        if(time%20!=0||l.players().isEmpty())return;
        Settlements data=Settlements.get(l);
        boolean generation=l.getServer().getWorldData().worldGenOptions().generateStructures();
        int offset=(int)((time/20)%l.players().size());
        for(int i=0;i<l.players().size();i++){
            ServerPlayer p=l.players().get((offset+i)%l.players().size());
            if(!p.isAlive()||p.isSpectator())continue;
            if(generation&&!scans.containsKey(l))survey(l,p,data);
            if(time%100==0)shore(l,p,data);
        }
    }
    private static void shore(ServerLevel l,ServerPlayer p,Settlements data){
        long day=l.getDayTime(),clock=Math.floorMod(day,24000L);
        if(clock<12000||clock>14500)return;
        BlockPos sea=data.nearest(p.blockPosition(),Tribe.TIDEGLASS,1024);
        if(sea==null)return;
        for(int dx=-12;dx<=12;dx+=4)for(int dz=-12;dz<=12;dz+=4){
            int x=p.getBlockX()+dx,z=p.getBlockZ()+dz;
            if(!l.hasChunk(x>>4,z>>4))continue;
            BlockPos b=new BlockPos(x,l.getHeight(Heightmap.Types.WORLD_SURFACE,x,z),z);
            if(!l.getBiome(b).is(BiomeTags.IS_BEACH)||Math.abs(b.getY()-l.getSeaLevel())>3||
                    !l.getBlockState(b.below()).isFaceSturdy(l,b.below(),net.minecraft.core.Direction.UP))continue;
            int sx=Math.floorDiv(x,128),sz=Math.floorDiv(z,128);
            long seed=l.getSeed()+sx*341873128712L+sz*132897987541L+Math.floorDiv(day,24000L)*536870923L;
            if(new Random(seed).nextInt(5)!=0)continue;
            if(!l.getEntitiesOfClass(Resident.class,new AABB(b).inflate(110),n->n.role==Role.GUIDE&&n.shore()).isEmpty())return;
            Resident.spawn(l,Role.GUIDE,sea,x-sea.getX(),b.getY()-sea.getY(),z-sea.getZ(),180,0,day-clock+24000);
            return;
        }
    }
    static String xyz(BlockPos b){return b.getX()+" "+b.getY()+" "+b.getZ();}
    @SubscribeEvent public static void commands(RegisterCommandsEvent event){
        var root=Commands.literal("tnc_tribe");
        root.then(Commands.literal("rewards").executes(c->{
            TribePanel.show(c.getSource().getPlayerOrException(),0);return 1;
        }));
        for(Tribe t:Tribe.values()) {
            var group=Commands.literal(t.id);
            group.then(Commands.literal("locate").executes(c->{
                var p=c.getSource().getPlayerOrException();
                var target=Settlements.get(p.serverLevel()).nearest(p.blockPosition(),t,60000000);
                if(target==null){c.getSource().sendFailure(Component.literal("当前维度还没有发现"+t.name+"。在主世界探索相应地形，或由管理员使用 demo。"));return 0;}
                c.getSource().sendSuccess(()->Component.literal(t.name+" · 入口 "+xyz(t.entrance(target))),false);return 1;
            }));
            group.then(Commands.literal("visit").requires(s->s.hasPermission(2)).executes(c->{
                var p=c.getSource().getPlayerOrException();
                BlockPos home=Settlements.get(p.serverLevel()).nearest(p.blockPosition(),t,60000000);
                if(home==null){c.getSource().sendFailure(Component.literal("本维度尚无此部落。"));return 0;}
                return visit(p,t,home);
            }));
            group.then(Commands.literal("demo").requires(s->s.hasPermission(2)).executes(c->{
                var p=c.getSource().getPlayerOrException();var l=p.serverLevel();
                if(t==Tribe.TIDEGLASS){
                    BlockPos sea=SettlementSurvey.seaPreview(l,p.blockPosition());
                    if(sea==null){
                        c.getSource().sendFailure(Component.literal("未建造。请到水深至少 24 格的开阔深海海面重试。需要约 60 × 48 格连续海床，可用 /locate biome minecraft:deep_ocean 寻找。"));
                        return 0;
                    }
                    return visit(p,t,sea);
                }
                BlockPos home=p.blockPosition().above(7);
                if(Settlements.get(l).nearest(home,null,124)!=null){c.getSource().sendFailure(Component.literal("距已有部落太近。请横向移开至少 125 格。"));return 0;}
                if(!new SitePlan(l,home,t).place(true,null)){
                    c.getSource().sendFailure(Component.literal("未放置。请在开阔地或空中重试，确保头顶 7 格以上留有 72 × 30 × 64 的已加载净空。"));return 0;
                }
                p.sendSystemMessage(Component.literal("已建造永久展示平台。骑射比赛只使用营地外的独立场地。"));
                return visit(p,t,home);
            }));
            root.then(group);
        }
        event.getDispatcher().register(root);
    }
    private static int visit(ServerPlayer p,Tribe t,BlockPos home){
        BlockPos dest=t.entrance(home);
        if(t==Tribe.HEARTWOOD&&p.serverLevel().isEmptyBlock(dest.below()))dest=home.offset(0,1,-16);
        if(!p.serverLevel().getWorldBorder().isWithinBounds(dest)||!p.serverLevel().getBlockState(dest).getCollisionShape(p.serverLevel(),dest).isEmpty()||
                !p.serverLevel().getBlockState(dest.above()).getCollisionShape(p.serverLevel(),dest.above()).isEmpty()){
            p.sendSystemMessage(Component.literal("入口已被占用，未传送。位置 "+xyz(dest)));return 0;
        }
        p.teleportTo(p.serverLevel(),dest.getX()+.5,dest.getY(),dest.getZ()+.5,0,0);
        p.fallDistance=0;
        if(t==Tribe.TIDEGLASS){
            p.setAirSupply(p.getMaxAirSupply());
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING,1200,0,false,false,true));
        }
        p.sendSystemMessage(Component.literal("§6"+t.name+" §7· "+xyz(dest)+"   空手右键与居民交谈"));
        return 1;
    }
}
