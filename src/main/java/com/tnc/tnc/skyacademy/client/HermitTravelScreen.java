package com.tnc.tnc.skyacademy.client;

import com.tnc.tnc.client.ui.ArcaneGui;
import com.tnc.tnc.skyacademy.AcademyNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class HermitTravelScreen extends Screen {
    private final long token;
    HermitTravelScreen(String name, long token) {
        super(Component.literal(name));
        this.token=token;
    }
    @Override protected void init() {
        int x=width/2-97, y=height/2;
        addRenderableWidget(Button.builder(Component.translatable("screen.tnc.hermit.enter"),b->choose("hermit_enter"))
                .bounds(x,y+8,194,22).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.tnc.hermit.talk"),b->choose("hermit_talk"))
                .bounds(x,y+35,194,22).build());
    }
    private void choose(String action) { AcademyNetwork.action(token,action); onClose(); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void render(GuiGraphics graphics,int x,int y,float time) {
        renderBackground(graphics);
        ArcaneGui.proportionalFrame(graphics,width/2-113,height/2-67,226,133);
        graphics.drawCenteredString(font,title,width/2,height/2-51,ArcaneGui.GOLD);
        int textY=height/2-30;
        for (var line : font.split(Component.translatable("screen.tnc.hermit.line"), 192)) {
            graphics.drawString(font,line,width/2-font.width(line)/2,textY,ArcaneGui.TEXT,false);
            textY+=12;
        }
        super.render(graphics,x,y,time);
    }
}
