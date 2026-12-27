package com.tnc.tnc.dark;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class SoulHud {
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){SoulSync.client=null;}

    @SubscribeEvent public static void draw(RenderGuiEvent.Post e){
        var mc=Minecraft.getInstance();
        var p=mc.player;
        var state=SoulSync.client;
        if(p==null||state==null||mc.options.hideGui||p.isSpectator())return;
        int tier=SoulPact.held(p);
        if(tier==0)return;
        int cap=SoulRules.capacity(tier), energy=Math.min(cap,state.energy());
        var g=e.getGuiGraphics();
        int right=g.guiWidth()-10, x=right-116, y=g.guiHeight()-(g.guiWidth()<490?86:56);
        int w=Math.round(116f*energy/cap);
        boolean locked=state.required()>0;
        g.fill(x-6,y-(locked?26:15),right+5,y+10,0xb411091e);
        g.fill(x-2,y-1,right+2,y+6,0xff806394);
        g.fill(x-1,y,right+1,y+5,0xff170e2c);
        if(w>0){
            g.fillGradient(x,y,x+w,y+5,0xffdfacff,0xff6325af);
            g.fill(x+w-1,y,x+w,y+5,0xfff5ddff);
        }
        for(int i=1;i<5;i++)g.fill(x+116*i/5,y,x+116*i/5+1,y+5,0x90150a25);
        for(int i=-3;i<=3;i++){
            int r=3-Math.abs(i);
            g.fill(x-2-r,y+2+i,x-1+r,y+3+i,locked?0xffef779f:0xffe4bbff);
        }
        g.drawString(mc.font,"魂能",x,y-11,0xffdbb9ff);
        String value=energy+" / "+cap;
        g.drawString(mc.font,value,right-mc.font.width(value),y-11,0xfff2e7ff);
        if(locked)g.drawString(mc.font,"封锁 "+state.seconds()+"s  "+state.progress()+"/"+state.required(),x,y-22,0xffffa6c4);
    }
}
