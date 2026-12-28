package com.tnc.tnc.life.routes;

import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/** An input-only endpoint for a real vine rail, never a generic inventory capability. */
final class RootPort extends Item {
    private static final String FILTER="RootIntake";
    RootPort(){super(new Properties());}
    @Override public void appendHoverText(ItemStack stack,Level l,java.util.List<Component> lines,TooltipFlag flag){
        lines.add(Component.literal("§a主手持入库口，副手持成品样本，右击自己的生命之树。"));
        lines.add(Component.literal("§7藤轨朝向树干。双手空时潜行右击拆回，再装可换样。"));
    }
    static boolean installed(RouteNodeEntity n){
        return n.kind()==RouteKind.TREE&&n.getPersistentData().contains(FILTER);
    }
    static void detach(RouteNodeEntity n){
        if(installed(n)&&n.getLevel() instanceof ServerLevel l){
            n.getPersistentData().remove(FILTER);
            net.minecraft.world.level.block.Block.popResource(l,n.getBlockPos(),new ItemStack(RouteContent.item("root_port")));
        }
    }
    static boolean configure(ServerPlayer p,RouteNodeEntity n,InteractionHand hand){
        if(hand!=InteractionHand.MAIN_HAND)return false;
        var data=n.getPersistentData();
        var main=p.getMainHandItem();
        boolean installed=data.contains(FILTER);
        if(!main.is(RouteContent.item("root_port"))&&!(installed&&main.isEmpty()&&p.isShiftKeyDown()))return false;
        if(!n.mayUse(p)||p.isSpectator())return true;
        var sample=p.getOffhandItem();
        if(installed&&sample.isEmpty()&&main.isEmpty()){
            data.remove(FILTER);
            p.setItemInHand(hand,new ItemStack(RouteContent.item("root_port")));
            p.displayClientMessage(Component.literal("根须已收回 · 在途物品停在藤轨上"),true);
        }else if(!RelicChamber.plain(sample)||sample.is(RouteContent.item("life_tree"))||sample.is(RouteContent.item("travelling_leaf"))){
            p.displayClientMessage(Component.literal("请在副手放一件普通成品作样本，不消耗。"),true);
            return true;
        }else{
            if(!installed)main.shrink(1);
            data.putString(FILTER,ForgeRegistries.ITEMS.getKey(sample.getItem()).toString());
            p.displayClientMessage(Component.literal("根须只接收 · ").append(sample.getHoverName()),true);
        }
        n.setChanged();
        p.serverLevel().sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);
        return true;
    }
    static int transfer(ServerLevel l,RouteNodeEntity n,UUID owner,ItemStack stack,boolean commit){
        if(n.kind()!=RouteKind.TREE||owner==null||!owner.equals(n.owner)||!TreeLedger.active(n))return 0;
        var data=n.getPersistentData();
        if(!data.hasUUID("TreeId")||!data.contains(FILTER)||!RelicChamber.plain(stack)
            ||!data.getString(FILTER).equals(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString())
            ||stack.is(RouteContent.item("life_tree"))||stack.is(RouteContent.item("travelling_leaf"))
            ||!n.mayUseOwner(owner))return 0;
        var ledger=TreeLedger.get(l);
        var tree=ledger.trees.get(data.getUUID("TreeId"));
        int pages=TreeLedger.pages(n);
        if(!TreeLedger.matches(tree,n)||tree.pageCount()>pages)return 0;
        return (int)TreeTransfer.move(tree,ledger,pages,stack,Math.min(8,stack.getCount()),commit,true);
    }
}
