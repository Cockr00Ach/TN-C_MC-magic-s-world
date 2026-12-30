package com.tnc.tnc.library.mentor;

import com.tnc.tnc.library.AstralHall;
import com.tnc.tnc.library.LibraryCatalog;
import com.tnc.tnc.library.client.LibraryArchmageRenderer;
import com.tnc.tnc.magic.free.*;
import com.tnc.tnc.magic.free.client.ElementalVisuals;
import com.tnc.tnc.magic.free.client.FreeMagicClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.List;

@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class MentorClient {
    static MentorNetwork.Scene active, shot, impact;
    private static MentorNetwork.Scene pendingShot;
    private static String written = "";
    private static ClientLevel world;
    private static int notePlayed;
    static void receive(MentorNetwork.Scene s) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !mc.level.dimension().equals(AstralHall.KEY)) return;
        if (world != mc.level) reset(mc.level);
        switch(s.cue()) {
            case "welcome", "menu", "retryMenu" -> {
                if (!s.cue().equals("retryMenu")) { active = null; written = ""; }
                if (mc.screen == null || mc.screen instanceof MentorScreen) mc.setScreen(new MentorScreen(s,false));
                else if (s.cue().equals("welcome")) mc.player.displayClientMessage(Component.literal("星穹大法师向你招手。右键和他交谈。"), true);
            }
            case "shoot" -> pendingShot = s;
            case "hit" -> { impact = s; sound(s.point(), SoundEvents.AMETHYST_CLUSTER_HIT, 1.5f); }
            case "clear" -> {
                if (active == null || active.token() == s.token()) reset(mc.level);
                if (mc.screen instanceof MentorScreen) mc.setScreen(null);
            }
            default -> { active = s; written = ""; notePlayed = -1; }
        }
    }
    public static com.tnc.tnc.magic.Element speechElement(net.minecraft.world.entity.player.Player player) {
        if (active != null && active.cue().equals("practice") && player.level() == world)
            return com.tnc.tnc.magic.Element.byId(active.element());
        return ElementalRuntime.context(player);
    }
    static void arm(MentorNetwork.Scene scene, String words) {
        written = words;
        Minecraft.getInstance().player.displayClientMessage(Component.literal("咒札已就绪。瞄准星盘，右键施放。"),true);
    }
    private static void reset(ClientLevel next) {
        active = shot = impact = pendingShot = null; written = ""; world = next;
    }
    @SubscribeEvent public static void use(InputEvent.InteractionKeyMappingTriggered e) {
        var mc = Minecraft.getInstance();
        if (active == null || !active.cue().equals("practice") || !e.isUseItem() || e.getHand() != InteractionHand.MAIN_HAND
                || mc.screen != null || mc.player == null) return;
        if (!written.isEmpty()) {
            MentorNetwork.answer(active,"write",written); written = "";
        } else if (mc.player.isShiftKeyDown()) {
            mc.setScreen(new MentorScreen(active,true));
        } else return;
        e.setCanceled(true); e.setSwingHand(false);
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (active == null || mc.screen != null || mc.options.hideGui || mc.level == null || mc.player == null) return;
        String line = switch(active.cue()) {
            case "practice" -> written.isEmpty() ? "瞄准星盘　"+MentorScreen.key()+"「"+MentorScreen.words(active)+"」　潜行＋右键写咒" : "咒札已就绪　瞄准星盘后右键施放";
            case "charge" -> "维持准星　等术式飞出";
            case "demo" -> "星穹大法师　「" + MentorScreen.words(active) + "」";
            case "return" -> "归途法阵　站在环内";
            default -> "";
        };
        if (line.isEmpty()) return;
        var g = e.getGuiGraphics();
        int cx = g.guiWidth()/2, y = g.guiHeight()-89, half = mc.font.width(line)/2 + 6;
        g.fillGradient(cx-half,y-3,cx+half,y+11,0xb51c2429,0x99282a29);
        g.drawCenteredString(mc.font,line,cx,y,0xfff0dcac);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.level != world) { reset(mc.level); return; }
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        if (active != null && active.cue().equals("return")) {
            int age = (int)(now-active.start());
            if (age != notePlayed && (age==24 || age==44 || age==54 || age==70 || age==78)) {
                notePlayed = age;
                sound(active.point(),age==70?SoundEvents.BEACON_ACTIVATE:SoundEvents.AMETHYST_BLOCK_CHIME,.64f+age*.011f);
            }
        }
        if (shot != null) {
            int age = (int)(now - shot.start()), duration = flight(shot);
            if (age >= duration) {
                actual(shot, 1, duration);
                impact = new MentorNetwork.Scene("hit",shot.actor(),shot.token(),shot.element(),shot.stage(),now,MentorLessons.STAR);
                sound(MentorLessons.STAR, SoundEvents.AMETHYST_CLUSTER_HIT, 1.18f);
                shot = null;
            } else if (age > 0 && age % 2 == 0 && !shot.element().equals("water")) {
                actual(shot, 0, age);
            }
        }
        if (impact != null && now-impact.start()>19) impact=null;
    }
    // Network callbacks precede entity rendering. Latch the release point after GeckoLib has posed the mage
    // for this frame, then retain that point for the complete flight, including position corrections.
    static void releaseFrame() {
        var s = pendingShot;
        if (s == null) return;
        pendingShot = null;
        var level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(s.actor()) instanceof LibraryArchmage mage)) return;
        Vec3 origin = visibleSocket(mage, clip(s.stage()), releaseTick(s.stage()), "staff_tip");
        shot = new MentorNetwork.Scene(s.cue(), s.actor(), s.token(), s.element(), s.stage(), level.getGameTime(), origin);
        actual(shot, 0, 0);
        sound(origin, SoundEvents.AMETHYST_BLOCK_CHIME, 1.1f);
    }
    static Vec3 visibleSocket(LibraryArchmage mage, String clip, int tick, String bone) {
        Vec3 observed = LibraryArchmageRenderer.socket(mage, bone);
        return observed != null ? observed : mage.socketAt(clip, tick, bone);
    }
    static String clip(int stage) {
        return switch(stage){case 1,2 -> "modifier"; case 3 -> "chant"; default -> "basic_bolt";};
    }
    static int releaseTick(int stage) { return switch(stage){case 1,2 -> 32; case 3 -> 38; default -> 24;}; }
    static int flight(MentorNetwork.Scene s) { return s.stage()==2 ? 14 : 11; }
    private static void sound(Vec3 v, SoundEvent sound, float pitch) {
        var level = Minecraft.getInstance().level;
        if(level!=null) level.playLocalSound(v.x,v.y,v.z,sound,SoundSource.PLAYERS,.65f,pitch,false);
    }
    // Use the corresponding free-magic mesh and impact renderer for the demonstration. The NPC's
    // rehearsal is visual only so no spectator gets hit by the instructor.
    private static void actual(MentorNetwork.Scene s, int ending, int elapsed) {
        var mc = Minecraft.getInstance();
        var actor = mc.level.getEntity(s.actor());
        if (actor == null) return;
        var entry = LibraryCatalog.entries("tutorial",s.element()).get(0);
        var cast = MentorPracticeCast.read(s.element(),MentorScreen.words(s),entry.spell());
        if (cast == null) return;
        for(int ray=0;ray<cast.rays();ray++){
        long id = Long.MIN_VALUE / 2 + s.token()*16+s.stage()*4+ray;
        var start=s.point().add(com.tnc.tnc.magic.free.WaterCastGeometry.right(MentorLessons.STAR.subtract(s.point())).scale((ray-cast.rays()/2)*1.1));
        var dim = mc.level.dimension().location();
        var at = ending == 0 ? start.lerp(MentorLessons.STAR, (double)elapsed/flight(s)) : MentorLessons.STAR;
        var velocity = MentorLessons.STAR.subtract(start).scale(1.0/flight(s));
        int phase = ending == 0 ? ElementalNetwork.ACTIVE : ElementalNetwork.END;
        if (cast.water() != null) {
            int kind = ending == 0 ? FreeMagicNetwork.SHOT : FreeMagicNetwork.HIT;
            for (int k : ending == 0 ? new int[]{kind} : new int[]{kind,FreeMagicNetwork.IMPACT})
                FreeMagicClient.accept(new FreeMagicNetwork.Event(dim,k,actor.getUUID(),id,"",cast.water().shape().ordinal(),0,1,at,velocity,
                        mc.level.getGameTime(),ending==0?flight(s):12,-1,List.of(),cast.flags(),cast.power()));
        } else {
            for (int k : ending == 0 ? new int[]{phase} : new int[]{phase,ElementalNetwork.IMPACT})
                ElementalVisuals.accept(new ElementalNetwork.Visual(dim,actor.getUUID(),id,k,cast.other().ability().ordinal(),
                        cast.flags(),cast.power(),at,velocity,ending==0?s.start():mc.level.getGameTime(),ending==0?flight(s):14,-1));
        }
    }
    }
    private MentorClient() {}
}
