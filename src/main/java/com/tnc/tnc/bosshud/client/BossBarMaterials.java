package com.tnc.tnc.bosshud.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tnc.tnc.bosshud.BossHudTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Shaded material field and scalable relief frame. All artwork is static; only health clipping moves. */
final class BossBarMaterials {
    private static final ResourceLocation ATLAS=ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/boss_hud/materials_v1.png");
    private static final ResourceLocation FRAME=ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/boss_hud/reliquary.png");
    private static final ResourceLocation ICHOR=ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/boss_hud/ichor.png");
    private static final ResourceLocation RELICS=ResourceLocation.fromNamespaceAndPath("tnc","textures/gui/boss_hud/relics.png");
    private BossBarMaterials(){}

    static void seal(GuiGraphics g,int row,int right,int middle,boolean compact){
        int unit=compact?3:4;
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        tint(1,1,1,1);
        g.blit(RELICS,right-6*unit,middle-4*unit,16*unit,8*unit,0F,row*128F,256,128,256,2048);
    }

    static void draw(GuiGraphics g,BossHudTheme theme,boolean sanctum,int phase,int x,int y,int w,int h,float health,float ghost,double time){
        int index=sanctum?12+Math.max(1,Math.min(3,phase)):theme.relief();
        int filled=Math.max(0,Math.min(w,Math.round(w*health))),trail=Math.max(filled,Math.min(w,Math.round(w*ghost)));
        float red=theme==BossHudTheme.CANGLAN&&phase==2?.78F:1;
        float green=theme==BossHudTheme.CANGLAN&&phase==2?.96F:1;
        g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        try {
            // The empty slot retains its own faint material, rather than a featureless black rectangle.
            tint(red*.10F,green*.11F,.12F,1);
            field(g,ICHOR,index,x,y,w,h);
            if(trail>filled){
                g.enableScissor(x,y,x+trail,y+h);
                try {tint(1,1,1,1);
                    g.fillGradient(x+filled,y,x+trail,y+h,0xFFEBB866,0xFF562422);
                    g.flush();}
                finally {g.disableScissor();}
            }
            if(filled>0){
                g.enableScissor(x,y,x+filled,y+h);
                try {
                    tint(red,green,1,1);field(g,ICHOR,index,x,y,w,h);
                    // Broad, slow specular movement is intentionally subtle. Ink receives a dim flowing wash.
                    int glint=x+(int)((time*15)%(w+44))-22;
                    float sheen=theme.ink()?.08F:.13F;
                    tint(1,1,1,sheen);
                    g.blit(ATLAS,glint,y,18,h,0F,1920F,128,32,1024,2048);
                    tint(red,green,1,.6F);
                    g.blit(ATLAS,x+filled-3,y,4,h,128F,1920F,32,32,1024,2048);
                } finally {g.disableScissor();}
            }
            tint(red,green,1,1);
            frame(g,index,x,y,w,h);
        } finally {RenderSystem.setShaderColor(1,1,1,1);}
    }

    // Pin the end bosses to the gauge; scale only the long rails on narrow screens.
    static void frame(GuiGraphics g,int row,int x,int y,int w,int h){
        int side=Math.min(w/3,6*h),top=y-3*h/2,overhang=Math.round(29*h/8F);
        int v=row*128;
        g.blit(FRAME,x-overhang,top,side+overhang,4*h,0F,v,308,128,1536,2048);
        g.blit(FRAME,x+side,top,w-2*side,4*h,308F,v,920,128,1536,2048);
        g.blit(FRAME,x+w-side,top,side+overhang,4*h,1228F,v,308,128,1536,2048);
    }
    private static void field(GuiGraphics g,ResourceLocation atlas,int index,int x,int y,int width,int height){
        g.blit(atlas,x,y,width,height,0F,index*32F,1304,32,1304,512);
    }
    private static void tint(float r,float g,float b,float alpha){RenderSystem.setShaderColor(r,g,b,alpha);}
}
