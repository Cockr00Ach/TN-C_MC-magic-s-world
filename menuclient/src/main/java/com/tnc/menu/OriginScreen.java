package com.tnc.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.SharedConstants;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.multiplayer.*;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.ModListScreen;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.versions.forge.ForgeVersion;
import org.lwjgl.glfw.GLFW;

final class OriginScreen extends Screen {
    private static final ResourceLocation SKY = ResourceLocation.fromNamespaceAndPath("tncmenu","textures/night.png");
    private static long started = -1;
    private static boolean finished;
    private final String[] versions = {"Minecraft "+SharedConstants.getCurrentVersion().getName(),
            "Forge "+ForgeVersion.getVersion(), "TN-C "+ModList.get().getModContainerById("tnc")
            .map(m -> m.getModInfo().getVersion().toString()).orElse("—")};
    private Layout layout;
    private Loop loop;
    private Film film;
    private SimpleSoundInstance cue;
    private long next;
    OriginScreen() { super(Component.literal("TN-C · Origin Miracle")); }

    @Override protected void init() {
        layout = Layout.fit(width,height);
        row(0,"单人游戏", b -> minecraft.setScreen(new SelectWorldScreen(this)));
        Button multi = row(1,"多人游戏", b -> minecraft.setScreen(minecraft.options.skipMultiplayerWarning
                ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
        multi.active = minecraft.allowsMultiplayer();
        if (!multi.active) multi.setTooltip(Tooltip.create(Component.translatable("title.multiplayer.disabled")));
        row(2,"模组与资源包", b -> minecraft.setScreen(new Library(this)));
        row(3,"选项", b -> minecraft.setScreen(new OptionsScreen(this,minecraft.options)));
        row(4,"退出游戏", b -> minecraft.stop());
    }

    private Button row(int index,String name,Button.OnPress action) {
        return addRenderableWidget(new Button(layout.left(),layout.top(index),layout.right()-layout.left(),
                layout.bottom(index)-layout.top(index),Component.literal(name),action,supplier -> supplier.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float tick) {
                if (!active) g.fill(getX(),getY(),getX()+getWidth(),getY()+getHeight(),0x7509152c);
                else if (isHoveredOrFocused()) {
                    int x=getX(), y=getY(), w=getWidth(), h=getHeight();
                    g.fillGradient(x,y,x+w,y+h,0x24fff5ca,0x4bffc260);
                    g.fill(x,y,x+w,y+1,0xfff7e3b4);
                    g.fill(x,y+h-1,x+w,y+h,0xffe8c384);
                    int r=Math.max(2,h/5);
                    for(int cx : new int[]{x-r*2,x+w+r*2})
                        for(int i=-r;i<=r;i++) {
                            int d=r-Math.abs(i);
                            g.fill(cx-d,y+h/2+i,cx+d+1,y+h/2+i+1,0xffffefbd);
                        }
                }
            }
        });
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean mouseClicked(double x,double y,int key) {
        if (!finished) { finished=true; return true; }
        return super.mouseClicked(x,y,key);
    }
    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (!finished) {
            finished=true;
            if (key!=GLFW.GLFW_KEY_TAB && key!=GLFW.GLFW_KEY_DOWN && key!=GLFW.GLFW_KEY_UP) return true;
        }
        if (getFocused()==null && (key==GLFW.GLFW_KEY_DOWN || key==GLFW.GLFW_KEY_UP)) {
            setFocused(children().get(key==GLFW.GLFW_KEY_DOWN?0:children().size()-1));
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public void removed() {
        releaseFilm();
        if (loop!=null) { loop.close(); loop=null; }
        super.removed();
    }

    @Override public void render(GuiGraphics g,int mx,int my,float tick) {
        long now=Util.getMillis();
        if (loop==null || now>=next) {
            try {
                if (loop==null) loop=new Loop();
                loop.advance();
                next=now+100;
            } catch(Exception ex) {
                LogUtils.getLogger().error("TN-C menu unavailable, restoring title screen",ex);
                MenuMod.Client.failed=true;
                minecraft.setScreen(new TitleScreen());
                return;
            }
        }
        g.fillGradient(0,0,width,height,0xff161d39,0xff070d1d);
        g.pose().pushPose();
        g.pose().translate(layout.x(),layout.y(),0);
        g.pose().scale(layout.scale(),layout.scale(),1);
        g.blit(loop.id,0,0,0,0,1280,720,1280,720);
        // Opaque backing covers the supplied 1.21.1 badge, even at fractional scales.
        g.fillGradient(0,646,170,720,0xff10182a,0xff080d1c);
        g.fill(0,646,170,647,0xffbda577);
        g.pose().pushPose();
        g.pose().scale(1.8f,1.8f,1);
        for(int i=0;i<3;i++) g.drawString(font,versions[i],10,365+i*12,i==2?0xfff5cf:0xe0e8fd,false);
        g.pose().popPose();
        if (!finished) {
            if (started<0 && minecraft.getOverlay()==null) {
                started=now;
                cue=SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath("tncmenu","opening")),1f,.72f);
                minecraft.getSoundManager().play(cue);
                LogUtils.getLogger().info("TN-C opening started, menu {}",String.join(", ",versions));
            }
            float t=started<0?0:Math.min(1,(now-started)/6000f);
            if (t>=1) finished=true;
            else intro(g,t);
        }
        g.pose().popPose();
        if (finished) { releaseFilm(); super.render(g,mx,my,tick); }
    }

    private void releaseFilm() {
        if(cue!=null) { minecraft.getSoundManager().stop(cue); cue=null; }
        if(film!=null) { film.close(); film=null; }
    }

    private void intro(GuiGraphics g,float t) {
        try {
            if (film==null) film=new Film();
            film.seek(Math.min(179,(int)(180*t)));
        } catch (Exception e) {
            LogUtils.getLogger().warn("Skipping unavailable TN-C opening",e);
            finished=true;
            return;
        }
        float u=Math.max(0,(t*6-5.12f)/.88f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1,1,1,1-u*u*(3-2*u));
        g.blit(film.id,0,0,0,0,1280,720,1280,720);
        g.setColor(1,1,1,1);
        RenderSystem.disableBlend();
    }
    private static final class Library extends Screen {
        private final Screen parent;
        Library(Screen parent) { super(Component.literal("模组与资源包")); this.parent=parent; }
        @Override protected void init() {
            addRenderableWidget(Button.builder(Component.literal("模组"),b->minecraft.setScreen(new ModListScreen(this)))
                    .bounds(width/2-100,height/2-30,200,20).build());
            addRenderableWidget(Button.builder(Component.translatable("options.resourcepack"),b->
                    minecraft.setScreen(new PackSelectionScreen(minecraft.getResourcePackRepository(),repo->{
                        minecraft.options.updateResourcePacks(repo);
                        minecraft.setScreen(this);
                    },minecraft.getResourcePackDirectory(),Component.translatable("resourcePack.title"))))
                    .bounds(width/2-100,height/2-5,200,20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.back"),b->onClose())
                    .bounds(width/2-100,height/2+30,200,20).build());
        }
        @Override public void onClose() { minecraft.setScreen(parent); }
        @Override public void render(GuiGraphics g,int x,int y,float tick) {
            g.blit(SKY,0,0,width,height,0,0,1280,720,1280,720);
            g.drawCenteredString(font,title,width/2,height/2-60,0xffe6ae);
            super.render(g,x,y,tick);
        }
    }
}
