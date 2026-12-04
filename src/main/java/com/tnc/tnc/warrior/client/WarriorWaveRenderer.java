package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.WarriorWavePacket;
import com.tnc.tnc.warrior.WarriorAnimation;
import com.tnc.tnc.warrior.WarriorCombos;
import com.tnc.tnc.warrior.WarriorMove;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

/** Solid, tapered crescent ribbons: no dust, smoke, sprites or particle settings dependency. */
@Mod.EventBusSubscriber(modid = TNMod.MODID, value = Dist.CLIENT)
public final class WarriorWaveRenderer {
    private record Visible(WarriorWavePacket packet,long receivedAt) {}
    private static final WeakHashMap<Player,WarriorAnimationClient.Active> RELEASED=new WeakHashMap<>();
    private static long horizontalInput = -1000;
    private static final List<Visible> WAVES = new ArrayList<>();
    private static ClientLevel world;
    private static final net.minecraft.client.renderer.MultiBufferSource.BufferSource BUFFERS =
            net.minecraft.client.renderer.MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.BufferBuilder(65536));
    private WarriorWaveRenderer() {}
    public static void accept(WarriorWavePacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (world != level) { WAVES.clear(); world = level; }
        if (WAVES.size() >= 128) WAVES.remove(0);
        WAVES.add(new Visible(packet,level.getGameTime()));
    }
    // Keyboard Z and attack clicks have the same network action. Only the independent Z
    // binding can safely add a particle; native / Better Combat clicks own their sweep.
    @SubscribeEvent public static void key(InputEvent.Key e) {
        var mc=Minecraft.getInstance();
        if(mc.screen!=null || mc.level==null || e.getAction()!=GLFW.GLFW_PRESS)return;
        if(mc.options.keyAttack.matches(e.getKey(),e.getScanCode()))horizontalInput=-1000;
        else if(WarriorComboKeys.BOW_HORIZONTAL.matches(e.getKey(),e.getScanCode()))
            horizontalInput=WarriorAnimationClient.clock();
    }
    @SubscribeEvent public static void mouse(InputEvent.MouseButton.Pre e) {
        var mc=Minecraft.getInstance();
        if(mc.screen!=null || mc.level==null || e.getAction()!=GLFW.GLFW_PRESS)return;
        if(e.getButton()==GLFW.GLFW_MOUSE_BUTTON_LEFT || mc.options.keyAttack.matchesMouse(e.getButton()))horizontalInput=-1000;
        else if(WarriorComboKeys.BOW_HORIZONTAL.matchesMouse(e.getButton()))
            horizontalInput=WarriorAnimationClient.clock();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var level = Minecraft.getInstance().level;
        if (world != level) { WAVES.clear(); RELEASED.clear(); horizontalInput=-1000; world = level; }
        if(level==null || Minecraft.getInstance().isPaused())return;
        WAVES.removeIf(w -> level.getGameTime() - w.receivedAt() > w.packet().range() / w.packet().speed() + 1);
        var eye=Minecraft.getInstance().getCameraEntity();
        if(eye==null)return;
        for(var p:level.players()){
            if(!p.isAlive() || p.isInvisible() || p.distanceToSqr(eye)>48*48)continue;
            var active=WarriorAnimationClient.active(p.getId());
            if(active==null || active.hold() || RELEASED.get(p)==active)continue;
            var clip=WarriorMartialClips.clip(active,p.getMainHandItem());
            if(clip==null || !clip.moves("bladeWave")){RELEASED.put(p,active);continue;}
            float[] beat=clip.rotation("bladeWave",0);
            var family=WarriorWeapons.family(p.getMainHandItem());
            float t=WarriorHeavyMotion.progress(active.animation(),family,false,active.progress(0));
            if(t<beat[0])continue;
            RELEASED.put(p,active);
            if(t>beat[0]+.24f || beat[2]>1.5f || !independentCut(p,active,family))continue;
            // Same position and zero velocity as Player.sweepAttack's vanilla particle packet.
            float yaw=p.getYRot()*Mth.DEG_TO_RAD;
            level.addParticle(ParticleTypes.SWEEP_ATTACK,p.getX()-Mth.sin(yaw),
                    p.getY(.5),p.getZ()+Mth.cos(yaw),0,0,0);
        }
    }
    private static boolean independentCut(Player player,WarriorAnimationClient.Active active,WarriorWeaponFamily family){
        WarriorAnimation action=active.animation();
        if(action==WarriorAnimation.SLASH_LEFT || action==WarriorAnimation.SLASH_RIGHT)return true;
        long delay=active.startTick()-horizontalInput;
        boolean standaloneZ=player==Minecraft.getInstance().player && delay>=0 && delay<=10;
        if(action==WarriorAnimation.SLASH_HORIZONTAL)return standaloneZ;
        // Several skill IDs share an animation. If any matching sequence ends in a native
        // attack, defer to it unless this client observed a separate horizontal binding.
        boolean found=false;
        for(var skill:WarriorCombos.forFamily(family)){
            if(skill.animation()!=action)continue;
            found=true;
            var steps=skill.sequence();
            if(steps.get(steps.size()-1)==WarriorMove.HORIZONTAL)return standaloneZ;
        }
        return found || standaloneZ;
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || WAVES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != world) return;
        Vec3 camera = event.getCamera().getPosition();
        // View rotation is already in the model-view stack at AFTER_WEATHER.
        // Own immediate buffer also works with Oculus segmented buffers (shaders on or off).
        var buffers = BUFFERS;
        var vertices = WarriorTrailRenderType.buffer(buffers);
        Matrix4f matrix = new Matrix4f().translation((float)-camera.x, (float)-camera.y, (float)-camera.z);
        for (var visible : WAVES) {
            var wave=visible.packet();
            double age = WarriorWaveVisual.age(mc.level.getGameTime(),visible.receivedAt(),event.getPartialTick());
            double distance = age * wave.speed();
            if (distance > wave.range()) continue;
            float fade = (float) Math.min(1, (wave.range() - distance) / Math.max(.5, wave.speed()));
            Vec3 center = wave.origin().add(wave.direction().scale(distance));
            Vec3 side = new Vec3(-wave.direction().z, 0, wave.direction().x);
            if (side.lengthSqr() < 1e-6) side = new Vec3(1,0,0);
            side = side.normalize();
            Vec3 up = side.cross(wave.direction()).normalize();
            // Ground waves lie across the ground; air blades are upright, with sharp pointed ends.
            Vec3 span = WarriorWaveVisual.span(side,up,wave.halfWidth(),wave.ground());
            if (!wave.ground()) center = center.add(up.scale(.65));
            for (int echo = 2; echo >= 0; echo--) {
                Vec3 at = center.subtract(wave.direction().scale(echo * .32));
                float alpha = fade * (echo == 0 ? 1 : .10f / echo);
                strip(vertices, matrix, wave, at, span, .48,
                        com.tnc.tnc.warrior.WarriorTrailAppearance.mix(wave.edge(),0x07101B,.78),alpha*.75f);
                strip(vertices, matrix, wave, at, span, .32, wave.edge(), alpha * .85f);
                strip(vertices, matrix, wave, at, span, .16, wave.core(), alpha * .95f);
                strip(vertices, matrix, wave, at, span, .045, 0xF4FDFF, alpha * .95f);
            }
            // A perpendicular narrow spine gives the blade volume when viewed edge-on.
            strip(vertices, matrix, wave, center, wave.ground() ? up.scale(.13) : side.scale(.10),
                    .28, wave.core(), fade * .45f);
        }
        buffers.endBatch(WarriorTrailRenderType.TYPE);
    }
    private static void strip(VertexConsumer out, Matrix4f matrix, WarriorWavePacket wave,
            Vec3 center, Vec3 span, double width, int color, float alpha) {
        for (int i = 0; i < 48; i++) {
            double a = -1 + i / 24.0, b = -1 + (i + 1) / 24.0;
            Vec3 outerA = point(wave, center, span, a, 0);
            Vec3 outerB = point(wave, center, span, b, 0);
            Vec3 innerA = point(wave, center, span, a, width);
            Vec3 innerB = point(wave, center, span, b, width);
            float aa = alpha * (float) Math.pow(Math.max(0, 1 - a * a), .35);
            float ab = alpha * (float) Math.pow(Math.max(0, 1 - b * b), .35);
            vertex(out, matrix, outerA, color, aa); vertex(out, matrix, outerB, color, ab);
            vertex(out, matrix, innerB, color, ab); vertex(out, matrix, innerA, color, aa);
        }
    }
    private static Vec3 point(WarriorWavePacket wave, Vec3 center, Vec3 span, double t, double width) {
        return WarriorWaveVisual.point(center,wave.direction(),span,t,width,wave.ground());
    }
    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 point, int color, float alpha) {
        out.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f,
                        (color & 255) / 255f, Mth.clamp(alpha, 0, 1)).endVertex();
    }
}
