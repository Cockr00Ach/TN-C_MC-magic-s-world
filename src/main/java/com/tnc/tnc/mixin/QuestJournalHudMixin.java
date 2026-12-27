package com.tnc.tnc.mixin;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

// Whispering Quests 3.2 owns the position, key labels, objective count and animation.
@Pseudo
@Mixin(targets="com.lirxowo.whisperingquests.client.gui.QuestHudOverlay", remap=false)
public abstract class QuestJournalHudMixin {
    @Inject(method="lambda$render$0", at=@At(value="INVOKE",
            target="Lcom/mojang/blaze3d/systems/RenderSystem;enableBlend()V"),
            locals=LocalCapture.CAPTURE_FAILSOFT, require=0, remap=false)
    private static void tnc$journal(Minecraft mc, int height, GuiGraphics g, @Coerce Object quest,
            CallbackInfo ci, float progress, Component hint, Font font, List<?> goals,
            int textWidth, int width, int margin, int hidden, int x, int step,
            int rowsHeight, int y, float alpha, int textAlpha) {
        int right=x+width, top=y-5, bottom=y+rowsHeight+2;
        int shade=(int)(59*alpha)<<24;
        g.fill(x-4,top,right,bottom,shade|0x231b19);
        g.fill(x-4,top,right,y+step-1,((int)(28*alpha)<<24)|0x85522c);
        for(int i=0;i<16;i++){
            float fade=alpha*(16-i)/16f;
            g.fill(right+i,top,right+i+1,bottom,((int)(59*fade)<<24)|0x231b19);
            g.fill(right+i,top,right+i+1,y+step-1,((int)(28*fade)<<24)|0x85522c);
        }
        g.fill(x-3,top,x-1,bottom,textAlpha|0x963e2e);
        g.fill(x-3,top,x-1,y+step-1,textAlpha|0xecc481);
        g.fill(x+5,y+14,x+6,bottom-7,((int)(72*alpha)<<24)|0xe0bc80);
    }

    @ModifyConstant(method="lambda$render$0", constant=@Constant(intValue=16769136), require=0, remap=false)
    private static int tnc$titleColor(int old) { return 0xffda8c; }

    @ModifyConstant(method="lambda$render$0", constant=@Constant(intValue=16777215), require=0, remap=false)
    private static int tnc$summaryColor(int old) { return 0xf6ead1; }

    @ModifyConstant(method="lambda$render$0", constant=@Constant(intValue=10543232), require=0, remap=false)
    private static int tnc$progressColor(int old) { return 0xa7dfbd; }

    @ModifyConstant(method="lambda$render$0", constant=@Constant(intValue=11184810), require=0, remap=false)
    private static int tnc$hintColor(int old) { return 0xcfbda0; }
}
