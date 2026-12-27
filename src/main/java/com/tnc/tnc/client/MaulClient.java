package com.tnc.tnc.client;

import com.tnc.tnc.magic.*;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class MaulClient {
    public static void show(int id,int step){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        var e=level.getEntity(id);
        if(e==null)return;
        e.getPersistentData().putInt("TncMaulAnim",step);
        e.getPersistentData().putInt("TncMaulStart",e.tickCount);
        var forward=e.getLookAngle().multiply(1,0,1).normalize();
        var origin=step==3?e.position().add(forward.scale(2.1)):e.position();
        int angle=(int)Math.round(Math.toDegrees(Math.atan2(forward.z,forward.x)));
        StoneStage.add(new StoneScene(step==3?"maul_slam":step==2?"maul_back":"maul_cut",
            angle,-1,origin,level.getGameTime(),step==3?19:9));
    }
    private static boolean active(){
        var mc=Minecraft.getInstance();
        return mc.screen==null && mc.player!=null && RockMaul.locked(mc.player);
    }
    @SubscribeEvent public static void attack(InputEvent.InteractionKeyMappingTriggered e){
        if(!e.isAttack()||!active())return;
        e.setSwingHand(false);
        e.setCanceled(true);
        MaulChannel.swing();
    }
    @SubscribeEvent public static void scroll(InputEvent.MouseScrollingEvent e){
        if(active())e.setCanceled(true);
    }
}
