package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.forge.ForgeResultBurst;
import com.tnc.tnc.warrior.forge.WarriorForgeEntity;
import java.util.LinkedHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class ForgeResultBurstRenderer {
    private record Burst(ForgeResultBurst message, long started, int lifetime) {}
    private static final LinkedHashMap<BlockPos,Burst> ACTIVE = new LinkedHashMap<>();
    private static ClientLevel world;
    private static Burst personal;

    private ForgeResultBurstRenderer() {}

    @SubscribeEvent
    public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTIVE.clear();
        world = null;
        personal = null;
    }

    public static void show(ForgeResultBurst message) {
        var level = Minecraft.getInstance().level;
        if (level != world) { ACTIVE.clear(); personal = null; }
        world = level;
        if (level == null) return;
        long now = level.getGameTime();
        ACTIVE.values().removeIf(b -> now - b.started >= b.lifetime);
        if (ACTIVE.size() >= 24) ACTIVE.remove(ACTIVE.keySet().iterator().next());
        int lifetime = message.kind() == ForgeResultBurst.Kind.QUENCH ? 65 : 45;
        Burst burst = new Burst(message,now,message.kind() == ForgeResultBurst.Kind.HAMMER ? 24 : lifetime);
        var player = Minecraft.getInstance().player;
        if (player != null && player.getId() == message.smithId()) personal = burst;
        else ACTIVE.put(message.pos(),burst);
    }

    @SubscribeEvent
    public static void scoreOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.CROSSHAIR.id()) || personal == null) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != world || mc.screen != null || mc.options.hideGui) return;
        float age = mc.level.getGameTime() - personal.started + event.getPartialTick();
        if (age >= personal.lifetime || age < 0) { personal = null; return; }
        var g = event.getGuiGraphics();
        var pose = g.pose();
        float attack = 1 + .25f * (float)Math.sin(Math.PI*Math.min(1,age/6));
        float scale = Math.min(1.65f, g.guiWidth()/220f)*attack;
        int opacity = (int)(255 * Mth.clamp((personal.lifetime-age)/7,0,1));
        if (opacity < 5) return;
        pose.pushPose();
        pose.translate(g.guiWidth()*.5, g.guiHeight()*.40 - 5*Math.min(1,age/7), 0);
        pose.scale(scale,scale,1);
        var lines = personal.message.lines();
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            if (i == 0 && personal.message.kind() == ForgeResultBurst.Kind.CROWNED_STRIKE)
                line = iridescent(line.getString(),age);
            g.drawString(mc.font,line,-mc.font.width(line)/2,(i-lines.size()+1)*11,(opacity<<24)|0xffffff,true);
        }
        pose.popPose();
    }

    static void render(WarriorForgeEntity station, float partial, PoseStack pose, MultiBufferSource buffers) {
        if (world == null || world != station.getLevel()) return;
        var burst = ACTIVE.get(station.getBlockPos());
        if (burst == null) return;
        float age = (world.getGameTime() - burst.started) + partial;
        if (age >= burst.lifetime || age < 0) {
            ACTIVE.remove(station.getBlockPos());
            return;
        }
        var mc = Minecraft.getInstance();
        var kind = burst.message.kind();
        boolean numeric = kind == ForgeResultBurst.Kind.STRIKE || kind == ForgeResultBurst.Kind.CROWNED_STRIKE;
        boolean rainbow = kind == ForgeResultBurst.Kind.CROWNED_STRIKE || kind == ForgeResultBurst.Kind.DIVINE;
        int alpha = (int)(255 * Mth.clamp((burst.lifetime-age)/10,0,1));
        if (alpha < 5) return;
        float hit = 1 + .40f * (float)Math.sin(Math.min(1,age/9)*Math.PI);
        float size = (numeric ? .042f : kind == ForgeResultBurst.Kind.QUENCH ? .022f : .032f) * hit;
        float rise = .20f * (1 - (float)Math.exp(-age/5)) + .12f * age/burst.lifetime;
        pose.pushPose();
        pose.translate(.5, (numeric ? 1.15 : kind == ForgeResultBurst.Kind.QUENCH ? 1.0 : 1.32) + rise, .5);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-size,-size,size);
        var lines = burst.message.lines();
        for (int i=0;i<lines.size();i++) {
            var line = lines.get(i);
            if (rainbow && i == 0) line = iridescent(line.getString(),age);
            float y = (i-lines.size()+1)*11;
            mc.font.drawInBatch(line,-mc.font.width(line)/2f,y,(alpha<<24)|0xffffff,true,pose.last().pose(),
                    buffers,Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static Component iridescent(String text, float age) {
        var colored = Component.empty();
        int[] glyphs = text.codePoints().toArray();
        for (int i=0;i<glyphs.length;i++) {
            int rgb = Mth.hsvToRgb((age*.023f+i*.17f)%1,.63f,1);
            colored.append(Component.literal(Character.toString(glyphs[i])).withStyle(Style.EMPTY.withBold(true).withColor(rgb)));
        }
        return colored;
    }
}
