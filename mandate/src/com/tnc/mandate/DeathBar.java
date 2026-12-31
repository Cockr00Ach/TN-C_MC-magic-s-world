package com.tnc.mandate;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mian.ronova.client.ClientRonovaStatus;
import dev.mian.ronova.client.RonovaKeys;
import dev.mian.ronova.client.fx.RealmFx;
import dev.mian.ronova.client.skills.RealmWorlds;
import dev.mian.ronova.client.skills.Skills;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid="tnc_mandate", value=Dist.CLIENT)
public final class DeathBar {
    private static final String[] IDS = {"beam","orb","shield","jump","feathers","rain","authority","sealing"};
    private static int pressed;
    private static boolean direct;
    private static KeyMapping hold;
    private static int holding = -1;
    public static boolean direct() { return direct; }

    private static boolean active(Minecraft mc) {
        return mc.player != null && mc.player.isAlive() && !mc.player.isSpectator()
            && mc.screen == null && mc.getOverlay() == null && mc.isWindowActive()
            && ClientRonovaStatus.is(mc.player) && !RealmFx.isPeeking();
    }

    private static int find(int slot) {
        String id = "skill.ronova." + IDS[slot];
        for (int i=0; i<Skills.ALL.size(); i++)
            if (id.equals(Skills.ALL.get(i).nameKey())) return i;
        return -1;
    }

    private static void release() {
        if (hold != null) hold.setDown(false);
        holding = -1;
    }

    public static boolean input(long window,int key,int action,int mods) {
        int slot = key - GLFW.GLFW_KEY_1;
        if (slot < 0 || slot >= 7) return false;
        Minecraft mc = Minecraft.getInstance();
        if (window != mc.getWindow().getWindow()) return false;
        int bit = 1 << slot;
        if (action == GLFW.GLFW_RELEASE) {
            if (slot == holding) release();
            pressed &= ~bit;
            return false; // vanilla must still clear any previously held input
        }
        if (!active(mc)) return false;
        if ((pressed & bit) != 0) return true;
        if (action != GLFW.GLFW_PRESS || (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0
                || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_F3)) return false;
        int chosen = slot == 6 && mc.options.keyShift.isDown() ? 7 : slot;
        int index = find(chosen);
        if (index < 0) return false;
        pressed |= bit;
        if (RonovaKeys.heldAbility() != null) return true;
        if (slot == 5 && mc.options.keyShift.isDown()) {
            int sealing = find(7);
            if (sealing >= 0) Skills.select(sealing); // RMB can now open disguises without casting
            return true;
        }
        if (RealmFx.inRealm(mc) && chosen == 7) {
            RealmWorlds.next();
            return true;
        }
        if (hold == null) hold = new KeyMapping("key.tnc.mandate_hold", GLFW.GLFW_KEY_UNKNOWN, "key.categories.tnc");
        holding = slot;
        hold.setDown(true);
        direct = true;
        try {
            RonovaKeys.slot(index,hold);
        } finally {
            direct = false;
            if (RonovaKeys.heldAbility() == null) release();
        }
        return true;
    }

    @SubscribeEvent
    public static void guard(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || pressed == 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc)) {
            release();
            pressed = 0;
            return;
        }
        for (int i=0;i<7;i++) {
            if ((pressed & (1<<i)) != 0 && !InputConstants.isKeyDown(mc.getWindow().getWindow(),GLFW.GLFW_KEY_1+i)) {
                pressed &= ~(1<<i);
                if (holding == i) release();
            }
        }
    }

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || !active(mc)) return;
        var g=e.getGuiGraphics();
        int x=g.guiWidth()/2-84, y=6;
        boolean shift=mc.options.keyShift.isDown();
        for(int i=0; i<7; i++,x+=24) {
            int idx=find(shift && (i==5 || (i==6 && !RealmFx.inRealm(mc))) ? 7 : i);
            if(idx<0) continue;
            boolean selected=Skills.selectedIndex()==idx;
            int edge=holding==i ? 0xffffe3ae : selected ? 0xffff6688 : 0xff864359;
            g.fill(x+2,y,x+21,y+25,edge);
            g.fill(x,y+2,x+23,y+23,edge);
            g.fillGradient(x+1,y+1,x+22,y+24,0xf342192f,0xf3100a17);
            g.blit(Skills.ALL.get(idx).icon(),x+3,y+2,0f,0f,17,17,17,17);
            g.drawString(mc.font,Integer.toString(i+1),x+9,y+16,0xffffe7bf,true);
        }
        String label=RealmFx.inRealm(mc) ? "潜行 + 7  切换出口" : "潜行 + 6  选替身  ·  潜行 + 7  死灭";
        g.drawCenteredString(mc.font,label,g.guiWidth()/2,y+28,0xffffc0ca);
    }
}
