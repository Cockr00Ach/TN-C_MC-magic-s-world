package com.tnc.tnc.life.routes;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;

/** One sample per second per owner and 32x32 workshop. No chunk tickets. */
final class WorkshopPressure {
    record Area(UUID owner,int x,int z){}
    private static final Map<ServerLevel,Map<Area,Window>> windows=new WeakHashMap<>();
    static final class Window {
        final int[] samples=new int[30];
        int index,total,lastStage,stable;
        long last;
        int add(long now,int input){
            int elapsed=(int)Math.min(30,Math.max(1,now-last));
            for(int i=1;i<=elapsed;i++){
                total-=samples[index];samples[index]=i==elapsed?input:0;
                total+=samples[index];index=(index+1)%30;
            }
            last=now;
            return total/30;
        }
    }
    static boolean passive(RouteKind k){
        return k==RouteKind.GAUGE_FLOWER||k==RouteKind.SPILLWAY||k==RouteKind.CALM_BED;
    }
    static boolean inspect(ServerPlayer p,RouteNodeEntity n){
        if(!passive(n.kind()))return false;
        if(n.kind()==RouteKind.SPILLWAY&&p.isShiftKeyDown()&&p.getMainHandItem().isEmpty()){
            var data=n.getPersistentData();
            boolean vent=!data.getBoolean("Vent");
            data.putBoolean("Vent",vent);n.setChanged();
            p.displayClientMessage(Component.literal(vent?"§6备用池满时，允许散热消耗余量":"§b只转存，不消耗余量"),true);
        }else p.displayClientMessage(Component.literal(n.status),true);
        return true;
    }
    static void sample(ServerLevel l){
        var zones=new HashMap<Area,List<RouteNodeEntity>>();
        long now=l.getGameTime()/20;
        var records=windows.computeIfAbsent(l,k->new HashMap<>());
        records.values().removeIf(w->now-w.last>30);
        for(var p:RouteNetwork.positions(l)){
            if(!l.hasChunkAt(p)||!(l.getBlockEntity(p) instanceof RouteNodeEntity n)||n.owner==null||n.kind().wire())continue;
            if(!RouteAccess.allowed(l,p,n.owner))continue;
            var a=new Area(n.owner,p.getX()>>5,p.getZ()>>5);
            zones.computeIfAbsent(a,k->new ArrayList<>()).add(n);
        }
        zones.forEach((a,nodes)->{
            if(nodes.stream().noneMatch(n->passive(n.kind())||n.kind()==RouteKind.PULSE_PRESS))return;
            var w=records.computeIfAbsent(a,k->new Window());
            int load=0,beds=0,vent=0,spill=0;
            var used=new HashSet<BlockPos>();
            nodes.sort(Comparator.comparing(RouteNodeEntity::getBlockPos));
            for(var n:nodes){
                if(n.kind()==RouteKind.SPILLWAY){
                    int relieved=divert(l,n,used);vent+=Math.max(0,relieved);
                }else if(n.kind()==RouteKind.CALM_BED){
                    boolean wet=watered(l,n.getBlockPos());
                    boolean works=wet&&beds<3;
                    if(works)beds++;
                    n.status=!wet?"四周八格留空，花坛同层相邻处引水":works?"稳压生效 · 负荷 −24":"本区已有三座花坛工作";
                }else if(!n.kind().supply()&&!passive(n.kind()))load+=Math.max(0,n.inRate);
            }
            for(var n:nodes)if(n.kind().storage()&&n.inRate>0&&n.mana>n.kind().capacity*9/10)
                spill+=Math.min(Math.min(n.inRate,32),n.mana-n.kind().capacity*9/10);
            if(now-w.last>1)w.stable=0;
            int avg=w.add(now,load+spill);
            int pressure=Math.min(100,Math.max(0,avg-beds*24));
            // A steady working forge is an alternative to provoking an incursion.

            if(pressure<40&&load>=8&&beds>0&&nodes.stream().anyMatch(n->n.kind()==RouteKind.PULSE_PRESS&&n.inRate>=8)){
                if(++w.stable==30)RouteProgress.awardOwner(l,a.owner(),"workshop/hold_line");
            }else w.stable=0;
            int stage=pressure>=100?4:pressure>=85?3:pressure>=60?2:pressure>=40?1:0;
            String report="压力 "+pressure+"% · 30秒综合负荷 "+avg+" · 满池余压 "+spill+" · 散热 "+vent+" M/s · 稳压 −"+beds*24;
            for(var n:nodes){
                if(n.kind()==RouteKind.GAUGE_FLOWER)n.status=report+" · 再接一台满载锻压机预计 "+Math.min(100,Math.max(0,avg+32-beds*24))+"%";
                if(n.kind()==RouteKind.CALM_BED||n.kind()==RouteKind.GAUGE_FLOWER){
                    var pos=n.getBlockPos();
                    if((n.kind()==RouteKind.GAUGE_FLOWER&&stage>0)||(n.kind()==RouteKind.CALM_BED&&n.status.startsWith("稳压")&&avg+spill>0))
                        l.sendParticles(stage>=2?ParticleTypes.FLAME:ParticleTypes.HAPPY_VILLAGER,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,2,.16,.08,.16,.01);
                }
                if(n.kind()==RouteKind.PULSE_PRESS||n.kind()==RouteKind.GAUGE_FLOWER){
                    var tag=n.getPersistentData();
                    FlowFuse.sample(l,n,pressure);
                    if(tag.getInt("WorkshopPressure")!=pressure){tag.putInt("WorkshopPressure",pressure);n.setChanged();
                        if(n.kind()==RouteKind.GAUGE_FLOWER)l.sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);}
                }
            }
            if(stage>0&&w.lastStage==0){
                var player=l.getServer().getPlayerList().getPlayer(a.owner());
                if(player!=null)l.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","hearth/flow_fuse")).ifPresent(r->player.awardRecipes(java.util.List.of(r)));
            }
            if(stage>0&&(stage>w.lastStage||now%15==0)){
                var owner=l.getServer().getPlayerList().getPlayer(a.owner());
                if(owner!=null&&owner.serverLevel()==l&&owner.getBlockX()>>5==a.x()&&owner.getBlockZ()>>5==a.z())
                    owner.displayClientMessage(Component.literal("§6"+report+(stage==4?" · 锻压暂停":stage>=2?" · 检查锻压机须根":"")),true);
            }
            if(stage>=2&&w.lastStage<2)PressureBriar.surge(l,nodes);
            if(stage>=3&&w.lastStage<3)SporeCarrier.appear(l,nodes);
            w.lastStage=stage;
        });
    }
    private static boolean watered(ServerLevel l,BlockPos p){
        boolean water=false;
        for(var b:BlockPos.betweenClosed(p.offset(-1,0,-1),p.offset(1,0,1))){
            if(b.equals(p))continue;
            if(!l.hasChunkAt(b))return false;
            if(l.getFluidState(b).is(FluidTags.WATER)){water=true;continue;}
            if(!l.isEmptyBlock(b))return false;
        }
        return water;
    }
    private static RouteNodeEntity pool(ServerLevel l,RouteNodeEntity n,BlockPos p){
        return l.hasChunkAt(p)&&l.getBlockEntity(p) instanceof RouteNodeEntity b&&b.kind().storage()
            &&b.owner!=null&&b.owner.equals(n.owner)&&RouteAccess.allowed(l,p,b.owner)?b:null;
    }
    private static int divert(ServerLevel l,RouteNodeEntity n,Set<BlockPos> used){
        var pos=n.getBlockPos();
        var from=pool(l,n,pos.west());var to=pool(l,n,pos.east());
        if(from==null){n.status="西侧放主池，东侧放备用池；潜行空手切换散热";return 0;}
        int amount=Math.min(32,Math.min(from.kind().rate,from.mana-Math.max(from.reserve,from.kind().capacity*9/10)));
        if(amount<=0||!used.add(from.getBlockPos())){n.status="主池未越过九成水位或已有阀门工作";return 0;}
        int moved=to==null?0:com.tnc.tnc.arcana.ArcanaEnergy.move(from,to,Math.min(amount,Math.min(to.kind().rate,Math.max(0,to.kind().capacity*9/10-to.mana))));
        int vent=n.getPersistentData().getBoolean("Vent")?from.extract(amount-moved):0;
        n.status="转存 "+moved+" · 散热 "+vent+" M/s · "+(n.getPersistentData().getBoolean("Vent")?"允许散热":"只转存");
        return vent;
    }
}
