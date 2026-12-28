package com.tnc.tnc.life.routes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

final class FlowFuse {
    private static final String KEY="flow_fuse";
    private static final String INSTALLED="FlowFuse", OPEN="FlowTripped";
    private static ItemStack part(){
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("tnc",KEY)));
    }
    static boolean open(RouteNodeEntity n){
        return n.kind()==RouteKind.PULSE_PRESS&&n.getPersistentData().getBoolean(OPEN);
    }
    static void sample(ServerLevel l,RouteNodeEntity n,int pressure){
        if(n.kind()!=RouteKind.PULSE_PRESS||!n.getPersistentData().getBoolean(INSTALLED)||pressure<58||open(n))return;
        n.getPersistentData().putBoolean(OPEN,true);
        n.setChanged();
        var p=n.getBlockPos();
        l.playSound(null,p,SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.8f,.5f);
        l.sendParticles(ParticleTypes.WAX_OFF,p.getX()+.5,p.getY()+1,p.getZ()+.5,10,.22,.12,.22,.04);
    }
    static boolean interact(ServerPlayer p,RouteNodeEntity n,InteractionHand hand){
        if(n.kind()!=RouteKind.PULSE_PRESS)return false;
        var held=p.getItemInHand(hand);
        var tag=n.getPersistentData();
        boolean installed=tag.getBoolean(INSTALLED);
        int pressure=tag.getInt("WorkshopPressure");
        String message;
        if(held.is(part().getItem())){
            if(installed)message="已装断流种荚 · 潜行空手操作";
            else{
                if(!p.isCreative())held.shrink(1);
                tag.putBoolean(INSTALLED,true);
                sample(p.serverLevel(),n,pressure);
                message=open(n)?"已装入并断流 · 降至30%后潜行空手复位":"断流种荚已接入 · 58%自动断流";
            }
        }else if(installed&&held.isEmpty()&&p.isShiftKeyDown()){
            if(open(n)){
                if(pressure>30)message="压力 "+pressure+"% · 降至30%后方可复位";
                else{
                    tag.remove(OPEN);
                    message="种荚重新导通 · 保留原有锻压进度";
                    p.serverLevel().playSound(null,n.getBlockPos(),SoundEvents.LEVER_CLICK,SoundSource.BLOCKS,.7f,1.25f);
                }
            }else{
                tag.remove(INSTALLED);
                if(!p.isCreative())p.getInventory().placeItemBackInInventory(part());
                message="已拆下断流种荚";
            }
        }else return false;
        n.setChanged();
        p.displayClientMessage(Component.literal(message),true);
        return true;
    }
    static void release(ServerLevel l,RouteNodeEntity n){
        if(n.kind()==RouteKind.PULSE_PRESS&&n.getPersistentData().getBoolean(INSTALLED)){
            n.getPersistentData().remove(INSTALLED);
            Block.popResource(l,n.getBlockPos(),part());
        }
    }
}
