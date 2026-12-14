package com.tnc.menu;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

@Mod("tncmenu")
public class MenuMod {
    @Mod.EventBusSubscriber(modid="tncmenu", value=Dist.CLIENT)
    public static class Client {
        static boolean failed;
        @SubscribeEvent(priority=EventPriority.LOWEST)
        public static void opening(ScreenEvent.Opening event) {
            if (!failed && event.getNewScreen() instanceof TitleScreen && !Minecraft.getInstance().isDemo())
                event.setNewScreen(new OriginScreen());
        }
    }
}
