package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.WarriorWavePacket;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Solid, tapered crescent ribbons: no dust, smoke, sprites or particle settings dependency. */
@Mod.EventBusSubscriber(modid = TNMod.MODID, value = Dist.CLIENT)
public final class WarriorWaveRenderer {
    private record Visible(WarriorWavePacket packet,long receivedAt) {}
    private static final List<Visible> WAVES = new ArrayList<>();
    private static ClientLevel world;
    private static final net.minecraft.client.renderer.MultiBufferSource.BufferSource BUFFERS =
            net.minecraft.client.renderer.MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.BufferBuilder(65536));
    private WarriorWaveRenderer() {}
    public static void accept(WarriorWavePacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (world != level) { WAVES.clear(); world = level; }
        // The moving attack has one visual owner. Retain the low travelling front on a ground slam.
        if (packet.animation()!=null && WarriorQiVisualRenderer.launch(level, packet)) return;
        if (WAVES.size() >= 128) WAVES.remove(0);
        WAVES.add(new Visible(packet,level.getGameTime()));
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var level = Minecraft.getInstance().level;
        if (world != level) { WAVES.clear(); world = level; }
        if(level==null || Minecraft.getInstance().isPaused())return;
        WAVES.removeIf(w -> level.getGameTime() - w.receivedAt() > w.packet().range() / w.packet().speed() + 1);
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
            double d2=center.distanceToSqr(camera);
            if(d2>96*96)continue;
            boolean near=d2<32*32;
            double phase=distance/Math.max(.01,wave.range());
            double bloom=1-Math.pow(1-Math.min(1,age/1.6),3);
            double width=wave.halfWidth()*(.74+.37*bloom+.09*phase);
            Vec3 span=WarriorWaveVisual.span(side,up,width,wave.ground());
            if(!wave.ground()){
                center=center.add(up.scale(.65));
                span=span.add(up.scale(width*(.22-.44*phase)));
            }
            int steps=near?36:16;
            int white=com.tnc.tnc.warrior.WarriorTrailAppearance.mix(wave.core(),0xffffff,.82);
            double wake=Math.min(distance*.78,wave.speed()*(wave.ground()?2.3:1.7));
            // Share the cross section between adjacent panels. The thin lip stays
            // bright while the body dissolves into a transparent, swept-back wake.
            Vec3[] last=new Vec3[6], next=new Vec3[6];
            float previous=0;
            for(int i=0;i<=steps;i++){
                double t=2.0*i/steps-1, k=1-t*t;
                float alpha=fade*(float)Math.sqrt(k);
                Vec3 tip=WarriorWaveVisual.point(center,wave.direction(),span,t,0,wave.ground());
                Vec3 back=wave.ground()?wave.direction().scale(-.86).add(up.scale(.48))
                        :up.scale(-.78).add(wave.direction().scale(-.58));
                double thickness=k*(.83+.17*bloom);
                next[0]=tip.add(back.scale(-.09*thickness));
                next[1]=tip;
                next[2]=tip.add(back.scale(.046*thickness));
                next[3]=tip.add(back.scale(.18*thickness));
                next[4]=tip.add(back.scale(.43*thickness));
                double ripple=.72+.18*Math.sin(t*13-age*1.4)+.10*Math.cos(t*23+age);
                next[5]=next[4].subtract(wave.direction().scale(wake*k*ripple))
                        .add(up.scale((wave.ground()?.17:-.16)*k*ripple));
                if(i>0){
                    panel(vertices,matrix,last,next,0,wave.edge(),white,0,.94f,previous,alpha);
                    panel(vertices,matrix,last,next,1,white,white,.94f,1,previous,alpha);
                    panel(vertices,matrix,last,next,2,white,wave.core(),1,.72f,previous,alpha);
                    panel(vertices,matrix,last,next,3,wave.core(),wave.edge(),.72f,.29f,previous,alpha);
                    panel(vertices,matrix,last,next,4,wave.edge(),wave.edge(),.29f,0,previous,alpha);
                    if(near && Math.abs(t)<.91){
                        double lag=.15+.32*(1-k);
                        Vec3 tail=wave.direction().scale(-wake*lag);
                        Vec3 a=last[3].add(tail),b=next[3].add(tail);
                        Vec3 line=back.scale(.035*k);
                        vertex(vertices,matrix,a,wave.core(),previous*.42f);
                        vertex(vertices,matrix,b,wave.core(),alpha*.42f);
                        vertex(vertices,matrix,b.add(line),wave.edge(),0);
                        vertex(vertices,matrix,a.add(line),wave.edge(),0);
                    }
                }
                Vec3[] tmp=last;last=next;next=tmp;
                previous=alpha;
            }
        }
        buffers.endBatch(WarriorTrailRenderType.TYPE);
    }
    private static void panel(VertexConsumer out,Matrix4f matrix,Vec3[] a,Vec3[] b,int j,
                              int front,int rear,float bright,float dim,float prev,float alpha){
        vertex(out,matrix,a[j],front,prev*bright);
        vertex(out,matrix,b[j],front,alpha*bright);
        vertex(out,matrix,b[j+1],rear,alpha*dim);
        vertex(out,matrix,a[j+1],rear,prev*dim);
    }
    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 point, int color, float alpha) {
        out.vertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .color(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f,
                        (color & 255) / 255f, Mth.clamp(alpha, 0, 1)).endVertex();
    }
}
