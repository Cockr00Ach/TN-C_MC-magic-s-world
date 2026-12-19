package com.tnc.tnc.adventure.client;

import com.tnc.tnc.adventure.AdventurePackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class PropertyTourButton {
    static boolean visible;
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){visible=false;}
    @SubscribeEvent public static void pause(ScreenEvent.Init.Post event){
        if(!visible||!(event.getScreen() instanceof PauseScreen pause))return;
        var mc=Minecraft.getInstance();
        event.addListener(CounterStyle.button(mc.font,"看完了 · 返回",pause.width-105,6,98,()->{
            mc.setScreen(null);
            AdventurePackets.send(AdventurePackets.Action.PROPERTY_LOOK,"return");
        },true));
    }
}
