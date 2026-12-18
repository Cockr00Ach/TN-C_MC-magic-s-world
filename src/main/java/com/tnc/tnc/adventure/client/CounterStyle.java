package com.tnc.tnc.adventure.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import net.minecraft.resources.ResourceLocation;

final class CounterStyle {
    private static final ResourceLocation WOOD=ResourceLocation.parse("tnc:textures/gui/commission/oak_board.png");
    private static final ResourceLocation PAPER=ResourceLocation.parse("tnc:textures/gui/commission_parchment.png");
    private static final ResourceLocation CALLIGRAPHY=ResourceLocation.parse("tnc:notice_calligraphy");
    static final int INK=0xff382820, SOFT_INK=0xff624c38, SEAL_INK=0xff754226;
    private static final ResourceLocation SERVICES=ResourceLocation.parse("tnc:textures/gui/counter/services.png");
    enum Crest {
        WAND(0,0xffdfbaff), FORGE(1,0xffffae58), SHOP(2,0xff77e2d9),
        BANK(3,0xffffd379), HOME(4,0xff97eac3), STORY(5,0xff9edaff), GUILD(-1,0xffe8c282);
        final int slot,tint;
        Crest(int slot,int tint){this.slot=slot;this.tint=tint;}
    }
    private CounterStyle() {}

    static void frame(GuiGraphics g,int x,int y,int width,int height){
        g.blit(WOOD,x,y,width,height,0,0,900,600,900,600);
        g.fill(x+9,y+7,x+width-9,y+height-7,0xed18271e);
        g.renderOutline(x+9,y+7,width-18,height-14,0xffb18b5b);
        g.fill(x+16,y+38,x+width-16,y+39,0xffa68152);
    }

    static void letter(GuiGraphics g,Font font,int x,int y,int w,int h,String service,String name,Crest crest){
        g.fill(x+4,y+5,x+w+4,y+h+5,0xa512100d);
        g.fill(x,y,x+w,y+h,0xff4d3927);
        g.blit(PAPER,x+2,y+2,w-4,h-4,48,52,160,196,256,304);
        g.fillGradient(x+2,y+2,x+w-2,y+63,0xff25362c,0xff202a20);
        g.renderOutline(x+5,y+5,w-10,h-10,0xff9d7c4e);
        g.renderOutline(x+9,y+9,w-18,47,0xff776240);
        g.fill(x+6,y+61,x+w-6,y+62,0xffac8251);
        g.fill(x+6,y+63,x+w-6,y+64,0xff9e794b);
        g.drawString(font,service,x+18,y+18,0xffdbc394,false);
        g.pose().pushPose();
        g.pose().translate(x+17,y+35,0);
        g.pose().scale(1.49f,1.49f,1);
        g.drawString(font,Component.literal(name).setStyle(Style.EMPTY.withFont(CALLIGRAPHY)),0,0,0xffffe7b1,false);
        g.pose().popPose();
        int cx=x+w-43,cy=y+32;
        int color=crest.tint;
        g.fillGradient(cx-22,cy-21,cx+22,cy+21,0x00182019,0x55131a14);
        for(int side:new int[]{-1,1}){
            int edge=cx+side*22;
            g.fill(edge-3,cy,edge+4,cy+1,color);
            g.fill(edge-1,cy-1,edge+2,cy+2,color);
            g.fill(edge,cy-3,edge+1,cy+4,color);
        }
        if(crest==Crest.GUILD)
            g.blit(CounterIllustrations.SEALS,cx-18,cy-18,36,36,896f,0f,128,128,1024,128);
        else
            g.blit(SERVICES,cx-19,cy-19,38,38,crest.slot*128f,0f,128,128,768,128);
    }

    static int paragraph(GuiGraphics g,Font font,String text,int x,int y,int width,int color){
        for(var line:font.split(Component.literal(text),Math.max(10,width))){
            g.drawString(font,line,x,y,color,false);
            y+=12;
        }
        return y;
    }

    static AbstractButton seal(Font font,String text,int x,int y,int width,Runnable action,boolean active){
        return letterButton(font,text,x,y,width,action,active,true,20);
    }

    static AbstractButton link(Font font,String text,int x,int y,int width,Runnable action,boolean active){
        return letterButton(font,text,x,y,width,action,active,false,18);
    }

    static AbstractButton choice(Font font,String text,int x,int y,int width,int height,Runnable action,boolean selected){
        return new LetterButton(font,text,x,y,width,height,action,false,selected);
    }

    private static AbstractButton letterButton(Font font,String text,int x,int y,int width,Runnable action,boolean active,boolean wax,int h){
        var button=new LetterButton(font,text,x,y,width,h,action,wax,false);
        button.active=active;
        return button;
    }

    private static final class LetterButton extends AbstractButton {
        private final Font font;
        private final boolean wax,selected;
        private final Runnable action;

        LetterButton(Font font,String text,int x,int y,int w,int h,Runnable action,boolean wax,boolean selected){
            super(x,y,w,h,Component.literal(text));
            this.font=font;this.wax=wax;this.selected=selected;this.action=action;
        }

        @Override public void onPress(){action.run();}
        @Override protected void updateWidgetNarration(NarrationElementOutput output){defaultButtonNarrationText(output);}

        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float delta){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            boolean hover=active&&isHoveredOrFocused();
            if(wax){
                int rim=active?0xffa77a46:0xff9b856b;
                g.fill(x+3,y,x+w-3,y+h,rim);
                g.fill(x,y+3,x+w,y+h-3,rim);
                int upper=active?(hover?0xff8f5039:0xff794131):0xffa5967f;
                int lower=active?(hover?0xff67402c:0xff553025):0xff8d7d67;
                g.fillGradient(x+3,y+1,x+w-3,y+h-1,upper,lower);
                g.fillGradient(x+1,y+4,x+w-1,y+h-4,upper,lower);
            }else if(selected||hover){
                g.fill(x,y,x+w,y+h,selected?0x507b5631:0x287b5631);
                if(selected)g.fill(x,y,x+2,y+h,0xff8a5133);
            }
            String text=font.plainSubstrByWidth(getMessage().getString(),Math.max(1,w-6));
            g.drawString(font,text,x+(w-font.width(text))/2,y+(h-8)/2,
                    wax?0xfff6e3b5:(active?INK:0xff695642),false);
            if(!wax&&hover)g.fill(x+3,y+h-1,x+w-3,y+h,0xffa07347);
        }
    }

    static Button button(Font font,String title,int x,int y,int width,Runnable action,boolean active){
        var button=new CounterButton(font,title,x,y,width,action);
        button.active=active;
        return button;
    }

    private static final class CounterButton extends Button {
        private final Font font;
        CounterButton(Font font,String title,int x,int y,int width,Runnable action){
            super(x,y,width,20,Component.literal(title),ignored->action.run(),DEFAULT_NARRATION);
            this.font=font;
        }
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float delta){
            int x=getX(),y=getY();
            g.fill(x,y,x+getWidth(),y+getHeight(),!active?0xff4a4037:isHoveredOrFocused()?0xff765335:0xff354739);
            g.renderOutline(x,y,getWidth(),getHeight(),active?0xffb18b5b:0xff70604d);
            g.drawCenteredString(font,getMessage(),x+getWidth()/2,y+6,active?0xfff4e5c4:0xffc1ae90);
        }
    }
}
