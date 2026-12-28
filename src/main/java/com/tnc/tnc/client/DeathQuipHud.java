package com.tnc.tnc.client;

import com.tnc.tnc.TNMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Death screens draw over the ordinary HUD. Render once on top, then carry the same timer through respawn. */
@Mod.EventBusSubscriber(modid = TNMod.MODID, value = Dist.CLIENT)
public final class DeathQuipHud {
    private static Component text;
    private static long start;
    private static int wrap;
    private static List<FormattedCharSequence> lines = List.of();

    private DeathQuipHud() {}

    static void show(String line) {
        text = Component.literal(line).withStyle(style -> style.withBold(true));
        start = Util.getMillis();
        wrap = -1;
    }

    private static void clear() {
        text = null;
        lines = List.of();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void screen(ScreenEvent.Render.Post event) {
        if (text == null) return;
        var player = Minecraft.getInstance().player;
        if (event.getScreen() instanceof DeathScreen || (player != null && player.isDeadOrDying())) {
            draw(event.getGuiGraphics(), true);
        }
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        if (text != null && Minecraft.getInstance().screen == null) draw(event.getGuiGraphics(), false);
    }

    private static void draw(GuiGraphics g, boolean deathScreen) {
        long age = Util.getMillis() - start;
        if (age >= 4800) {
            clear();
            return;
        }
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        float enter = Math.min(1f, age / 200f);
        int alpha = Math.round(255 * Math.min(enter, (4800 - age) / 600f));
        // Tiny alpha values are treated as opaque by the vanilla font.
        if (alpha < 4) return;
        int width = g.guiWidth(), height = g.guiHeight();
        int available = Math.max(60, Math.min(392, width - 24));
        if (wrap != available) {
            wrap = available;
            lines = mc.font.split(text, wrap);
        }
        int step = mc.font.lineHeight + 3;
        int slide = Math.round(6 * (1 - enter) * (1 - enter));
        int bottom = deathScreen ? height - 14 : height - 48 - mc.gui.getChat().getHeight();
        int y = Math.max(8, bottom - lines.size() * step) + slide;
        int longest = 0;
        for (var line : lines) longest = Math.max(longest, mc.font.width(line));
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(5, y - 4, longest + 16, y + lines.size() * step + 2, ((alpha * 3 / 4) << 24) | 0x08080A);
        for (var line : lines) {
            g.drawString(mc.font, line, 11, y + 1, alpha << 24, false);
            g.drawString(mc.font, line, 10, y, (alpha << 24) | 0xFF2020, false);
            y += step;
        }
        g.pose().popPose();
    }
}
