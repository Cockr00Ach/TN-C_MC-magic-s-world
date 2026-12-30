package com.tnc.tnc.tribe.client;

import com.tnc.tnc.network.MagicStoneNetwork;
import com.tnc.tnc.tribe.TribePanel;
import com.tnc.tnc.tribe.TribeRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

public final class TribeScreen extends Screen {
    private static final int GOLD=0xFFFFD682, INK=0xFF15202A, TEXT=0xFFF1F1E8, MUTED=0xFFB1C2CB;
    private final TribePanel.Page page;
    private int x,y,w,h;

    private TribeScreen(TribePanel.Page page){
        super(Component.literal(page.offer()==0?"三族恩礼":"逐风骑射  ·  选择难度"));
        this.page=page;
    }
    public static void open(TribePanel.Page page){Minecraft.getInstance().setScreen(new TribeScreen(page));}
    @Override public boolean isPauseScreen(){return false;}

    @Override protected void init(){
        w=Math.min(392,width-16);h=page.offer()==0?222:162;
        x=(width-w)/2;y=(height-h)/2;
        if(page.offer()!=0){
            for(int i=0;i<2;i++){
                boolean hard=i==1;
                addRenderableWidget(Button.builder(Component.literal(hard?"§6困难  ·  追风射手":"§a简单  ·  练习骑射"),b->{
                    onClose();
                    MagicStoneNetwork.CHANNEL.sendToServer(new TribePanel.Choice(page.offer(),hard));
                }).bounds(x+10+i*(w-12)/2,y+108,(w-28)/2,20).build());
            }
        }
        addRenderableWidget(Button.builder(Component.literal(page.offer()==0?"关闭":"暂不参赛"),b->onClose())
                .bounds(width/2-42,y+h-26,84,18).build());
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        renderBackground(g);
        g.fill(x-1,y-1,x+w+1,y+h+1,0xFF896D41);
        g.fill(x,y,x+w,y+h,INK);
        g.fill(x+8,y+24,x+w-8,y+25,0xFF735B3D);
        g.drawCenteredString(font,title,width/2,y+9,GOLD);
        if(page.offer()!=0)drawChoice(g);
        else drawGifts(g);
        super.render(g,mx,my,partial);
    }

    private void drawChoice(GuiGraphics g){
        g.drawCenteredString(font,"骑上赛马，先中五箭获胜。越界或下马判负。",width/2,y+32,TEXT);
        for(int i=0;i<2;i++){
            int left=x+10+i*(w-12)/2,mid=left+(w-28)/4;
            boolean hard=i==1;
            g.fill(left,y+49,left+(w-28)/2,y+106,hard?0xFF402C24:0xFF193836);
            g.renderItem(new ItemStack(hard?Items.GOLDEN_HORSE_ARMOR:Items.SADDLE),mid-8,y+54);
            g.drawCenteredString(font,hard?"预判走位，主动闪避":"慢速回射，不侧闪",mid,y+76,TEXT);
            g.drawCenteredString(font,hard?"称号 + 首领永久奖励":"可获得骑射称号",mid,y+91,hard?GOLD:0xFF94E7CA);
        }
    }

    private void drawGifts(GuiGraphics g){
        for(var gift:TribeRules.Gift.values()){
            int top=y+30+gift.ordinal()*55;
            boolean owned=gift.earned(page.flags());
            boolean pending=gift==TribeRules.Gift.RIDERS&&TribeRules.claimable(page.flags());
            int accent=switch(gift){case RIDERS -> GOLD;case SEA -> 0xFF87DFFF;case FOREST -> 0xFF9DDD93;};
            g.fill(x+8,top,x+w-8,top+52,0xFF202E39);
            g.fill(x+8,top,x+10,top+52,accent);
            g.drawString(font,gift.name,x+16,top+5,accent);
            String status=owned?"永久生效":pending?"待领取":"未获得";
            g.drawString(font,status,x+w-16-font.width(status),top+5,owned?accent:MUTED);
            int at=top+18;
            for(var line:font.split(Component.literal(gift.description),w-32)){
                g.drawString(font,line,x+16,at,TEXT,false);at+=10;
            }
            String hint=owned?"无需佩戴称号":pending?"与赤旌大汗交谈领取":gift.requirement;
            g.drawString(font,hint,x+16,top+40,MUTED,false);
        }
    }
}
