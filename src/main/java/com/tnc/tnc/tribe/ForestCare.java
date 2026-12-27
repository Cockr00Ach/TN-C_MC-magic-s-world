package com.tnc.tnc.tribe;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc")
public final class ForestCare {
    private static final String ROOTS="tnc.forestDebts.";
    private static final Map<ServerPlayer,BlockPos> zone=new WeakHashMap<>();
    private static CompoundTag data(ServerPlayer p,BlockPos c) {
        var n=p.getPersistentData();
        if(!n.contains(Player.PERSISTED_NBT_TAG))n.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        n=n.getCompound(Player.PERSISTED_NBT_TAG);
        String k=ROOTS+p.level().dimension().location()+"."+c.asLong();
        if(!n.contains(k))n.put(k,new CompoundTag());
        return n.getCompound(k);
    }
    private static boolean log(BlockState s){return s.is(BlockTags.LOGS);}
    private static BlockPos root(ServerLevel l,BlockPos hit){
        if(!log(l.getBlockState(hit))||!l.hasChunksAt(hit.offset(-3,0,-3),hit.offset(3,0,3)))return null;
        BlockPos base=hit;
        for(int k=0;k<34&&log(l.getBlockState(base.below()));k++)base=base.below();
        if(!l.getBlockState(base.below()).is(BlockTags.DIRT))return null;
        BlockPos crown=base;
        while(crown.getY()<base.getY()+36&&log(l.getBlockState(crown)))crown=crown.above();
        if(crown.getY()-base.getY()<3)return null;
        for(BlockPos p:BlockPos.betweenClosed(crown.offset(-2,-1,-2),crown.offset(2,3,2))){
            BlockState state=l.getBlockState(p);
            if(state.getBlock() instanceof LeavesBlock&&!state.getValue(LeavesBlock.PERSISTENT))return base;
        }
        return null;
    }
    private static boolean within(BlockPos a,BlockPos c){
        int dx=a.getX()-c.getX(),dz=a.getZ()-c.getZ();
        return dx*dx+dz*dz<=4096&&Math.abs(c.getY()-a.getY())<=30;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void chop(BlockEvent.BreakEvent e){
        if(!(e.getPlayer() instanceof ServerPlayer p))return;
        ServerLevel l=p.serverLevel();BlockPos hit=e.getPos();
        BlockPos c=Settlements.get(l).nearest(hit,Tribe.HEARTWOOD,64);
        if(c==null||!log(e.getState()))return;
        BlockPos tree=root(l,hit);
        if(tree==null||!within(tree,c))return;
        CompoundTag n=data(p,c);
        for(String k:n.getAllKeys()){
            BlockPos other=BlockPos.of(Long.parseLong(k));
            if(other.closerThan(tree,1.5))return;
        }
        n.put(Long.toString(tree.asLong()),new CompoundTag());
        p.sendSystemMessage(Component.literal("§c巡林者 · 这棵树还活着！木精灵好感 −5。欠补 "+n.size()+" 棵，请在树桩旁补种并等它长大。"));
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void plant(BlockEvent.EntityPlaceEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p)||!e.getPlacedBlock().is(BlockTags.SAPLINGS))return;
        var c=Settlements.get(p.serverLevel()).nearest(e.getPos(),Tribe.HEARTWOOD,66);
        if(c==null)return;
        var n=data(p,c);
        for(String k:n.getAllKeys()){
            var record=n.getCompound(k);
            if(record.contains("sapling")&&record.getLong("sapling")==e.getPos().asLong())return;
        }
        for(String k:n.getAllKeys())if(BlockPos.of(Long.parseLong(k)).closerThan(e.getPos(),2.1)){
            var record=n.getCompound(k);
            if(record.contains("sapling")){
                BlockPos old=BlockPos.of(record.getLong("sapling"));
                if(p.serverLevel().getBlockState(old).is(BlockTags.SAPLINGS)||log(p.serverLevel().getBlockState(old)))continue;
            }
            record.putLong("sapling",e.getPos().asLong());p.sendSystemMessage(Component.literal("§a已标记补种，待树长成后恢复好感。"));break;
        }
    }
    static boolean blocked(ServerPlayer p,BlockPos c,Resident n){
        int due=data(p,c).size();
        if(due<3)return false;
        n.say(p,"还有 "+due+" 棵树需要补种。长成后再来，我会记得。");return true;
    }
    static void tick(ServerPlayer p,Settlements sites){
        var l=p.serverLevel();BlockPos pos=p.blockPosition();
        BlockPos c=sites.nearest(pos,Tribe.HEARTWOOD,64);
        if(c==null||!within(pos,c)){zone.remove(p);return;}
        if(!c.equals(zone.put(p,c)))p.sendSystemMessage(Component.literal("§a❧ 木精灵护林区 · 请勿砍伐活树。"));
        if(p.pick(5,1,false) instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK&&root(l,hit.getBlockPos())!=null)
            p.displayClientMessage(Component.literal("§c砍伐活树会引起木精灵厌恶"),true);
        if(p.tickCount%100!=0)return;
        var n=data(p,c);
        for(String k:new ArrayList<>(n.getAllKeys())){
            var record=n.getCompound(k);
            if(!record.contains("sapling"))continue;
            BlockPos repl=BlockPos.of(record.getLong("sapling"));
            if(!l.hasChunkAt(repl)||!repl.closerThan(pos,32))continue;
            if(repl.equals(root(l,repl))){n.remove(k);p.sendSystemMessage(Component.literal("§a树木已恢复，木精灵好感 +5。"));}
        }
    }
}
