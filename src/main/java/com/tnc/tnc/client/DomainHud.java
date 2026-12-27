package com.tnc.tnc.client;

import com.tnc.tnc.magic.TNEffects;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.domain.DomainSpells;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A compact reminder for the currently active domain, with an actual duration bar. */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class DomainHud {
    private DomainHud() {}

    @SubscribeEvent
    public static void draw(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) return;
        var domain = DomainSpells.active(mc.player);
        if (domain == null) return;
        var effect = mc.player.getEffect(TNEffects.domainEffect(domain.element()));
        if (effect == null) return;

        var gui = event.getGuiGraphics();
        int x = 10;
        int y = 10;
        int width = 154;
        int height = 27;
        int colour = 0xFF000000 | domain.colour();
        int remaining = Math.max(0, effect.getDuration());
        int filled = Math.min(width - 24, Math.round((width - 24) * remaining / (float) DomainSpells.DURATION));

        gui.pose().pushPose();
        gui.pose().translate(0, 0, 250);
        gui.fill(x, y, x + width, y + height, 0xB9141420);
        gui.fill(x, y, x + 3, y + height, colour);
        drawGlyph(gui, x + 8, y + 5, domain.element(), colour);
        gui.drawString(mc.font, domain.name(), x + 31, y + 4, 0xFFF5E9D4, false);
        String seconds = (remaining + 19) / 20 + "s";
        gui.drawString(mc.font, seconds, x + width - 9 - mc.font.width(seconds), y + 4, 0xFFD6C9B8, false);
        gui.fill(x + 9, y + 17, x + width - 9, y + 20, 0xFF302C37);
        if (filled > 0) gui.fill(x + 9, y + 17, x + 9 + filled, y + 20, colour);
        gui.pose().popPose();
    }

    private static void drawGlyph(net.minecraft.client.gui.GuiGraphics gui, int x, int y,
                                  Element element, int colour) {
        gui.fill(x, y, x + 16, y + 16, 0xFF1D1B25);
        gui.fill(x, y, x + 2, y + 16, colour);
        switch (element) {
            case LIGHTNING -> {
                gui.fill(x + 8, y + 2, x + 11, y + 7, 0xFFF5EEFF);
                gui.fill(x + 6, y + 6, x + 10, y + 11, 0xFFF5EEFF);
                gui.fill(x + 4, y + 10, x + 8, y + 14, 0xFFF5EEFF);
            }
            case FIRE -> {
                gui.fill(x + 7, y + 3, x + 10, y + 13, 0xFFFFD178);
                gui.fill(x + 5, y + 8, x + 12, y + 13, 0xFFFFD178);
                gui.fill(x + 8, y + 1, x + 9, y + 5, 0xFFFFF0B0);
            }
            case WATER -> {
                gui.fill(x + 5, y + 6, x + 12, y + 11, 0xFFB9F5FF);
                gui.fill(x + 7, y + 3, x + 10, y + 14, 0xFFB9F5FF);
            }
            case WIND -> {
                gui.fill(x + 4, y + 5, x + 13, y + 7, 0xFFE0FFF3);
                gui.fill(x + 6, y + 9, x + 12, y + 11, 0xFFE0FFF3);
                gui.fill(x + 11, y + 3, x + 13, y + 13, 0xFFE0FFF3);
            }
            case EARTH -> {
                gui.fill(x + 4, y + 5, x + 12, y + 12, 0xFFFFD590);
                gui.fill(x + 6, y + 3, x + 10, y + 14, 0xFFFFD590);
            }
            case LIGHT -> {
                gui.fill(x + 7, y + 2, x + 9, y + 14, 0xFFFFF8D1);
                gui.fill(x + 3, y + 7, x + 13, y + 9, 0xFFFFF8D1);
            }
            case DARK -> {
                gui.fill(x + 5, y + 4, x + 12, y + 12, 0xFFB98BEA);
                gui.fill(x + 8, y + 2, x + 12, y + 6, 0xFF1D1B25);
            }
        }
    }
}
