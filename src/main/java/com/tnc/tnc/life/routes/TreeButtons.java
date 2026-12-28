package com.tnc.tnc.life.routes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class TreeButtons {
    @SubscribeEvent public static void init(ScreenEvent.Init.Post event){
        if(!(event.getScreen() instanceof ContainerScreen screen)||!screen.getTitle().getString().startsWith("生命之树  "))return;
        for(int i=0;i<2;i++){
            final int page=i;
            event.addListener(Button.builder(Component.literal(i==0?"‹":"›"),b->{
                var game=Minecraft.getInstance().gameMode;
                if(game!=null)game.handleInventoryButtonClick(screen.getMenu().containerId,page);
            }).bounds(screen.getGuiLeft()+135+i*18,screen.getGuiTop()+2,17,14).build());
        }
    }
}
