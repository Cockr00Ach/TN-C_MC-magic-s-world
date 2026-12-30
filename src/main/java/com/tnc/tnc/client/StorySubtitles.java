package com.tnc.tnc.client;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** Independent of vanilla title scaling, including during the crane's letterboxed introduction. */
@Mod.EventBusSubscriber(modid="tnc", value=Dist.CLIENT)
public final class StorySubtitles {
    private static String speaker="", text="", world="";
    private static int start, length;
    static void receive(CompoundTag data) {
        var player=Minecraft.getInstance().player;
        if(player==null)return;
        start=player.tickCount;length=data.getInt("Ticks");world=player.level().dimension().location().toString();
        speaker=data.getString("Speaker");text=data.getString("Line");
    }
    @SubscribeEvent public static void clear(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){length=0;}
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void draw(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.player==null||length==0)return;
        int age=mc.player.tickCount-start;
        if(age<0||age>=length||!world.equals(mc.player.level().dimension().location().toString())){length=0;return;}
        int width=mc.getWindow().getGuiScaledWidth(), height=mc.getWindow().getGuiScaledHeight();
        int x=width/2,w=Math.min(width-24,364);
        var lines=mc.font.split(Component.literal(text),w-16);
        int bottom=height-48,top=bottom-21-12*lines.size();
        int alpha=Math.min(255,Math.min(age+1,length-age)*43);
        var g=e.getGuiGraphics();
        g.fillGradient(x-w/2,top,x+w/2,bottom,(alpha*2/3<<24)|0x0d161c,(alpha*4/5<<24)|0x06090e);
        g.fill(x-23,top,x+23,top+1,(alpha<<24)|0xb09058);
        g.drawCenteredString(mc.font,speaker,x,top+5,(alpha<<24)|0xffdb94);
        int y=top+18;
        for(var line:lines){g.drawString(mc.font,line,x-mc.font.width(line)/2,y,(alpha<<24)|0xf7f3e4,true);y+=12;}
    }
    private StorySubtitles(){}
}
