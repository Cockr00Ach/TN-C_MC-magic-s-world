package com.tnc.tnc.mixin;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InventoryScreen.class)
public abstract class TwoSlotInventoryScreenMixin {
    @Inject(method="renderBg",at=@At("HEAD"),cancellable=true,require=1)
    private void tnc$panels(GuiGraphics g,float partial,int mx,int my,CallbackInfo ci){
        var s=(InventoryScreen)(Object)this;int x=s.getGuiLeft()+6,y=s.getGuiTop()+6;
        var mc=Minecraft.getInstance();
        if(mc.player==null) return;
        int left=x-6,top=y-6;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(com.tnc.tnc.client.Ironwork.BAG,left-20,top-26,0,0,216,224,216,224);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        InventoryScreen.renderEntityInInventoryFollowsMouse(g,left+51,top+75,30,left+51-mx,top+25-my,mc.player);
        g.drawManaged(() -> com.tnc.tnc.client.Ironwork.inventory(g,x-6,y-6));
        for(int row=0;row<2;row++){
            int py=y+row*36;
            g.pose().pushPose();g.pose().translate(x+4,py+2,0);g.pose().scale(.55f,.55f,1);
            g.drawString(Minecraft.getInstance().font,row==0?"帽子":"全身",0,0,0xFFF2CA87,false);g.pose().popPose();
        }
        ci.cancel();
    }
}
