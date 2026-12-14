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
    private static final ResourceLocation ELEMENTS = ResourceLocation.fromNamespaceAndPath("tncmenu","textures/elements.png");
    private static final ResourceLocation TITLE = ResourceLocation.fromNamespaceAndPath("tncmenu","textures/title.png");
    private static final ResourceLocation REALM = ResourceLocation.fromNamespaceAndPath("tncmenu","textures/realm.png");
    private static final ResourceLocation ROWS = ResourceLocation.fromNamespaceAndPath("tncmenu","textures/rows.png");
    private static final ResourceLocation GLINT = ResourceLocation.fromNamespaceAndPath("tncmenu","textures/glint.png");
    private final Button[] buttons = new Button[5];
    private final float[] illumination = new float[5];
    private long previousTime;
    private static long started = -1;
    private static boolean finished;
    private final String[] versions = {"Minecraft "+SharedConstants.getCurrentVersion().getName(),
            "Forge "+ForgeVersion.getVersion(), "TN-C "+ModList.get().getModContainerById("tnc")
            .map(m -> m.getModInfo().getVersion().toString()).orElse("—")};
    private Layout layout;

    private Film film;
    private SimpleSoundInstance cue;

    OriginScreen() { super(Component.literal("Origin: Miracle")); }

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
        return buttons[index]=addRenderableWidget(new Button(layout.left(),layout.top(index),layout.right()-layout.left(),
                layout.bottom(index)-layout.top(index),Component.literal(name),action,supplier -> supplier.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float tick) {
                // Drawn from the shared atlas below, including during the dissolve.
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

        super.removed();
    }

    @Override public void render(GuiGraphics g,int mx,int my,float tick) {
        long now=Util.getMillis();
        g.fillGradient(0,0,width,height,0xff161d39,0xff070d1d);
        g.pose().pushPose();
        g.pose().translate(layout.x(),layout.y(),0);
        g.pose().scale(layout.scale(),layout.scale(),1);
        g.blit(REALM,0,0,1280,720,0f,0f,1672,941,1672,941);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1,1,1,1);
        g.blit(TITLE,425,54,430,215,0f,0f,1774,887,1774,887);
        double time=now/1000.0;
        // Catch the two engraved compass stars, then let dust rise over the foreground.
        for(int i=0;i<29;i++){
            double phase=time*(.54+(i%7)*.09)+i*12.27;
            float alpha=(float)Math.pow(.5+.5*Math.cos(phase),3);
            int x=i==0?489:i==1?632:32+(i*211)%1210;
            int y=i==0?138:i==1?75:(int)(677+(i*71)%42-(time*8+i*19)%155);
            if (i>=2 && x>430 && x<850 && y<610) continue;
            int r=i<2?14:2+i%4;
            g.setColor(1,.96f,.82f,alpha*(i<2?.78f:.47f));
            g.blit(GLINT,x-r,y-r,r*2,r*2,0f,0f,96,96,96,96);
        }
        // Local motion follows the traveler's map, the spire and the two cascades.
        g.setColor(1,.92f,.65f,(float)(.53+.27*Math.sin(time*1.65)));
        g.blit(GLINT,187,-2,34,34,0f,0f,96,96,96,96);
        for(int i=0;i<13;i++){
            double u=(time*(.37+i*.018)+i*.618)%1;
            double drift=(12+2*i)*u*Math.sin(i*8.1+2*u);
            int x=929+(int)(drift+5*Math.sin(u*8+i));
            int y=282-(int)(u*(38+3*i));
            int r=i%3+2;
            g.setColor(1,.91f,.48f,(float)(.94*Math.sin(Math.PI*u)));
            g.blit(GLINT,x-r,y-r,2*r,2*r,0f,0f,96,96,96,96);
        }
        for(int i=0;i<14;i++){
            double u=(time*.28+i*.618)%1;
            int x=(int)((i%2==0?189-2*u:235-3*u)+4*Math.sin(11*u+i));
            int y=(int)((i%2==0?173+134*u:181+119*u));
            g.setColor(.42f,.96f,1,(float)(.75*Math.sin(Math.PI*u)));
            g.blit(GLINT,x-4,y-6,8,12,0f,0f,96,96,96,96);
        }
        // Seven non-interactive seals echo the order of the spellbook.
        g.setColor(1,1,1,1);
        g.blit(ELEMENTS,500,285,280,40,0f,0f,1120,160,1120,320);
        double phase=(now-Math.max(started,0L)-6000L)/920.0;
        for(int i=0;i<7;i++){
            float light=(float)Math.pow(.5+.5*Math.cos((phase-i)*Math.PI*2/7),9);
            if(light<.015f)continue;
            g.setColor(1,1,1,.88f*light);
            g.blit(ELEMENTS,500+i*40,285,40,40,i*160f,160f,160,160,1120,320);
        }
        float step=Math.min(1f,(now-previousTime)/160f);
        previousTime=now;
        for(int i=0;i<buttons.length;i++){
            Button b=buttons[i];
            boolean hot=finished && b.active && (minecraft.getLastInputType().isKeyboard()
                    ? b.isFocused() : b.isMouseOver(mx,my));
            float u=illumination[i]=Math.max(0,Math.min(1,illumination[i]+(hot?step:-step)));
            float glow=u*u*(3-2*u);
            int y=368+i*48;
            g.setColor(1,1,1,b.active?1f:.6f);
            g.blit(ROWS,448,y-24,384,48,0f,i*144f,1152,144,1152,1440);
            if(glow>0) {
                g.setColor(1,1,1,glow);
                g.blit(ROWS,448,y-24,384,48,0f,(i+5)*144f,1152,144,1152,1440);
                float sparkle=(float)(.66+.28*Math.sin(time*3.4));
                g.setColor(1,.96f,.78f,glow*sparkle);
                for(int x:new int[]{513,767}) {
                    g.blit(GLINT,x-13,y-13,26,26,0f,0f,96,96,96,96);
                }
            }
        }
        g.setColor(1,1,1,1);
        RenderSystem.disableBlend();
        g.pose().pushPose();
        g.pose().translate(21,690,0);
        g.pose().scale(1.36f,1.36f,1);
        String info=String.join("    /    ",versions);
        g.fill(-7,-3,font.width(info)+7,12,0xb4143472);
        g.fill(-7,-3,-6,12,0xffffda82);
        g.drawString(font,info,0,0,0xfffcf1,true);
        g.pose().popPose();
        if (!finished) {
            if (started<0 && minecraft.getOverlay()==null) {
                started=now;
                cue=SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath("tncmenu","opening")),1f,.72f);
                minecraft.getSoundManager().play(cue);
                LogUtils.getLogger().info("Origin: Miracle opening started, menu {}",String.join(", ",versions));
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
            LogUtils.getLogger().warn("Skipping unavailable Origin: Miracle opening",e);
            finished=true;
            return;
        }
        float u=Math.max(0,(t*6-5.12f)/.88f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1,1,1,1-u*u*(3-2*u));
        g.blit(film.id,0,0,1280,720,0f,0f,1920,1080,1920,1080);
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
            g.fillGradient(0,0,width,height,0xff529ee9,0xff183e8f);
            var frame=Layout.fit(width,height);
            g.blit(REALM,frame.x(),frame.y(),Math.round(1280*frame.scale()),Math.round(720*frame.scale()),
                    0f,0f,1672,941,1672,941);
            g.fill(0,0,width,height,0x99133163);
            g.drawCenteredString(font,title,width/2,height/2-60,0xffe6ae);
            super.render(g,x,y,tick);
        }
    }
}
