package com.tnc.tnc.mount.client;

import com.tnc.tnc.mount.LandMount;
import com.tnc.tnc.mount.MountMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class SnowWolfStaminaOverlay {
    private static final int FULL_DISPLAY_TICKS = 20;
    private static LandMount displayedWolf;
    private static int lastStamina;
    private static int stamina;
    private static int linger;

    private SnowWolfStaminaOverlay() {}

    private static LandMount riddenWolf() {
        var rider = Minecraft.getInstance().player;
        return rider != null && rider.isAlive() && rider.getVehicle() instanceof LandMount wolf
                && wolf.snow() && wolf.getControllingPassenger() == rider ? wolf : null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LandMount wolf = riddenWolf();
        if (wolf == null) {
            displayedWolf = null;
            linger = 0;
            return;
        }
        int current = wolf.swimStamina();
        lastStamina = displayedWolf == wolf ? stamina : current;
        stamina = current;
        displayedWolf = wolf;
        if (wolf.isSurfaceSwimming() || stamina < MountMotion.SWIM_CAPACITY) linger = FULL_DISPLAY_TICKS;
        else if (linger > 0) --linger;
    }

    public static void render(Minecraft minecraft, GuiGraphics graphics, float partialTick, int x, int y, int baseWidth) {
        int width = com.tnc.tnc.mount.RiderControls.barWidth(baseWidth, graphics.guiWidth() - x - 5);
        if(minecraft.player!=null && minecraft.player.getVehicle() instanceof com.tnc.tnc.mount.VoyageMount journey
                && journey.isAlive() && journey.getControllingPassenger()==minecraft.player){
            int value=journey.reserve(), limit=journey.capacity();
            int streak=journey.streak();
            if(value==limit && streak==0 && !journey.mode() && journey.abilityCooldown()==0)return;
            int tint=journey.critical()?0xFFFF795E:journey.flyer()?0xFFFFBE68:0xFF75E1EE;
            graphics.fill(x,y+1,x+width,y+12,0xEC162733);
            int end=x+width-3;
            for(int j=0;j<3;j++){
                int left=x+2+3*j;
                graphics.fill(left,y+5-j,left+2,y+10-j,j<streak||journey.flyer()||journey.mode()?tint:0xFF456779);
            }
            graphics.drawManaged(()->com.tnc.tnc.client.Ironwork.meter(graphics,x+11,y+6,width-12,6,
                    8,value/(float)limit,tint,journey.flyer()?0xFF99521F:0xFF27739B,0xFF202535));
            var title = Component.translatable("hud.tnc.voyage." + journey.meterName(), Mth.ceil(100f*value/limit));
            if (journey.abilityCooldown() > 0 && !journey.species().equals("surf_dolphin"))
                title.append(Component.translatable("hud.tnc.voyage.wait", journey.abilityCooldown()));
            graphics.pose().pushPose();
            graphics.pose().translate((x+11+end)/2f,y+2,0);
            float scale=Math.min(.5f,(width-14)/(float)Math.max(1,minecraft.font.width(title)));
            graphics.pose().scale(scale,scale,1);
            graphics.drawCenteredString(minecraft.font,title,0,0,0xFFEAF9FF);
            graphics.pose().popPose();
            return;
        }
        if (minecraft.player != null && minecraft.player.getVehicle() instanceof LandMount mount
                && mount.isAlive() && mount.getControllingPassenger() == minecraft.player
                && mount.trailTicks() > 0 && (!mount.snow() || !mount.isSurfaceSwimming() && linger == 0)) {
            var trail = mount.trail();
            int left = mount.trailTicks();
            boolean active = trail.active(left);
            int color = !active ? 0xFF92AEC4 : switch (trail) {
                case RAINBOW -> 0xFFF693D3;
                case CRAG -> 0xFFFFBD57;
                case FROST -> 0xFF62DBF1;
            };
            graphics.fill(x,y+1,x+width,y+12,0xEC162733);
            graphics.drawManaged(() -> com.tnc.tnc.client.Ironwork.meter(graphics,x+2,y+6,width-4,6,
                    8,trail.meter(left),color,0xFF38596F,0xFF202535));
            Component title = Component.translatable(active ? "hud.tnc.trail." + trail.species : "hud.tnc.trail.cooldown",
                    active ? left - trail.cooldown + trail.duration : left);
            graphics.pose().pushPose();
            graphics.pose().translate(x+width/2f,y+2,0);
            float scale = Math.min(.5f,(width-6)/(float)Math.max(1,minecraft.font.width(title)));
            graphics.pose().scale(scale,scale,1);
            graphics.drawCenteredString(minecraft.font,title,0,0,0xFFEAF9FF);
            graphics.pose().popPose();
            return;
        }
        if (linger <= 0 || displayedWolf == null || displayedWolf != riddenWolf()) return;
        final int ice = 0xFF7DE5F5;
        final int amber = 0xFFF4C958;
        final int exhausted = 0xFFF58666;
        int accent = stamina <= MountMotion.SWIM_WARNING_THRESHOLD ? exhausted
                : stamina <= MountMotion.SWIM_SLOW_THRESHOLD ? amber : ice;
        int end = x + width;

        graphics.fill(x, y + 2, end, y + 11, 0xF3131B26);
        graphics.fill(x + 2, y + 1, end - 2, y + 12, 0xF3131B26);
        graphics.fill(x + 2, y + 1, end - 2, y + 2, 0xFF4A6576);
        graphics.fill(x + 2, y + 11, end - 2, y + 12, 0xFF273C4D);
        graphics.fill(x + 2, y + 2, x + 5, y + 3, accent);
        graphics.fill(end - 5, y + 2, end - 2, y + 3, accent);

        // Three stepped rows form the ice crystal on the left end.
        graphics.fill(x + 6, y + 3, x + 7, y + 10, accent);
        graphics.fill(x + 4, y + 5, x + 9, y + 8, accent);
        graphics.fill(x + 5, y + 6, x + 8, y + 7, 0xFFF1FDFF);

        int track = x + 12;
        int trackEnd = end - 3;
        float fraction = Mth.lerp(partialTick, lastStamina, stamina) / MountMotion.SWIM_CAPACITY;
        graphics.drawManaged(() -> com.tnc.tnc.client.Ironwork.meter(graphics,track-2,y+6,trackEnd-track+4,6,
                8,fraction,accent,accent==ice?0xFF367DA5:accent==amber?0xFFBB7424:0xFFB53628,0xFF202535));
        Component label = stamina == 0 ? Component.translatable("hud.tnc.snow_wolf.swim_exhausted")
                : Component.translatable("hud.tnc.snow_wolf.swim_stamina",
                        Mth.ceil(100f * stamina / MountMotion.SWIM_CAPACITY));
        graphics.pose().pushPose();
        graphics.pose().translate((track + trackEnd) / 2f, y + 2, 0);
        float textScale = Math.min(.5f, (trackEnd - track) / (float) Math.max(1, minecraft.font.width(label)));
        graphics.pose().scale(textScale, textScale, 1);
        graphics.drawCenteredString(minecraft.font, label, 0, 0, 0xFFEAF9FF);
        graphics.pose().popPose();
    }
}
