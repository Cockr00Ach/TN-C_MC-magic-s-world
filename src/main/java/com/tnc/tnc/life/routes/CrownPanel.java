package com.tnc.tnc.life.routes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class CrownPanel {
    @SubscribeEvent public static void clear(ScreenEvent.Closing e){CrownMeter.latest=null;}
    @SubscribeEvent public static void draw(ScreenEvent.Render.Post e){
        var s=CrownMeter.latest;
        if(s==null||s.capacity()+s.asleep()==0||!(e.getScreen() instanceof AbstractContainerScreen<?> screen)
            ||screen.getMenu().containerId!=s.menu())return;
        var g=e.getGuiGraphics();var font=Minecraft.getInstance().font;
        String text="生命之树  "+s.used()+"/"+s.capacity()+" 格  "+s.rate()+" M/s"+(s.asleep()>0?"  休眠 ×"+s.asleep():"");
        int w=font.width(text)+23,x=(screen.width-w)/2,y=Math.max(0,screen.getGuiTop()-17);
        if(screen.getGuiTop()<17){x=2;y=2;}
        g.pose().pushPose();g.pose().translate(0,0,380);
        g.fill(x,y,x+w,y+16,0xffa68a4b);g.fill(x+1,y+1,x+w-1,y+15,0xff112e29);
        int green=s.capacity()==0?0xffc09067:0xff78dc9d;
        g.fill(x+3,y+13,x+3+(int)((long)(w-6)*Math.min(s.used(),s.capacity())/Math.max(1,s.capacity())),y+15,green);
        g.fill(x+8,y+6,x+10,y+12,0xffdaa55c);
        g.fill(x+5,y+5,x+13,y+8,green);g.fill(x+7,y+3,x+11,y+9,green);
        g.drawString(font,text,x+17,y+3,0xfff5e6bc,false);g.pose().popPose();
    }
}
