package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.WarriorLineMotifs;
import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import com.tnc.tnc.warrior.WarriorWeaponFamily;
import com.tnc.tnc.warrior.WarriorWeapons;
import com.tnc.tnc.warrior.WarriorChampionMotifs;
import com.tnc.tnc.warrior.WeaponChampionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** World-space contour figures follow the existing server-broadcast combo animation. */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT)
public final class WarriorLineMotifRenderer {
    private record Cue(int entityId, WarriorAnimationClient.Active animation, Motif motif,
                       WarriorWeaponFamily family, String weapon, Vec3 origin, Vec3 forward, Vec3 side) {}
    private record Frame(Motif motif, Vec3 origin, Vec3 forward, Vec3 side,
                         double progress, double motion, double scale, float alpha, double age, boolean arrow) {}
    private static final Map<UUID, Cue> CUES = new LinkedHashMap<>();
    private static final RenderType BODY = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/beam_white.png"));
    private static final MultiBufferSource.BufferSource INK_BUFFER = MultiBufferSource.immediate(new BufferBuilder(512));
    private static final RenderType GUAN_INK = RenderType.entityTranslucentEmissive(
            ResourceLocation.fromNamespaceAndPath("tnc", "textures/entity/guan_yu_ink.png"));
    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediateWithBuffers(
            Map.of(BODY, new BufferBuilder(393216)), new BufferBuilder(16384));
    private static ClientLevel world;
    // Both world renderers read the same client-tick snapshot. Never keep an old world alive.
    private static final ArrayList<net.minecraft.world.entity.Entity> flights = new ArrayList<>();
    private static final ArrayList<WeaponChampionEntity> champions = new ArrayList<>();
    static java.util.List<WeaponChampionEntity> champions(ClientLevel level) {
        return level == world ? champions : java.util.List.of();
    }
    private static final int MAX_CUES = 6;
    private static final int MAX_DRAWN = 4;
    private record Return(Vec3 start,int owner,int tint,long tick) {}
    private static final java.util.ArrayDeque<Return> returns=new java.util.ArrayDeque<>();
    static void recall(Vec3 start,int owner,int tint) {
        syncWorld();
        if(world==null)return;
        long now=world.getGameTime();
        for(var r:returns)if(r.owner==owner && now-r.tick<5)return;
        if(returns.size()>=4)returns.removeFirst();
        returns.addLast(new Return(start,owner,tint,now));
    }
    private static void trails(VertexConsumer out,Vec3 camera,float partial) {
        for(var r:returns){
            var wielder=world.getEntity(r.owner);
            if(wielder==null || camera.distanceToSqr(r.start)>900)continue;
            double age=(world.getGameTime()+partial-r.tick)/13.;
            var dir=wielder.getLookAngle();
            var side=new Vec3(dir.z,0,-dir.x).normalize();
            double hand=wielder instanceof net.minecraft.world.entity.LivingEntity l &&
                l.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT?-.36:.36;
            var end=wielder.getEyePosition(partial).add(dir.scale(.82)).add(side.scale(-hand)).add(0,-.34,0);
            Vec3 prev=null;
            for(int i=0;i<=8;i++){
                double t=WarriorLineMotifs.smooth(age-i*.038);
                double lift=Math.sin(Math.PI*t);
                var at=r.start.lerp(end,t).add(0,.95*lift,0).add(side.scale(.65*lift*Math.sin(t*6))).subtract(camera);
                if(prev!=null && at.distanceToSqr(prev)>1e-7) {
                    strip(out,prev,at,.056*(1-i/10.),r.tint,.34f);
                    strip(out,prev,at,.016*(1-i/10.),0xfff9db,.6f);
                }
                prev=at;
            }
        }
    }

    private WarriorLineMotifRenderer() {}

    private static void syncWorld() {
        var level = Minecraft.getInstance().level;
        if (world != level) {
            CUES.clear();
            returns.clear();
            flights.clear();
            champions.clear();
            world = level;
        }
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        syncWorld();
        if (world == null) return;
        returns.removeIf(r->world.getGameTime()-r.tick>=17);
        flights.clear();
        champions.clear();
        for (var entity : world.entitiesForRendering()) {
            if (entity instanceof WeaponChampionEntity boss) champions.add(boss);
            else if (entity instanceof com.tnc.tnc.warrior.WarriorSpiritEntity
                    || entity instanceof com.tnc.tnc.warrior.WarriorArrowEntity shot && shot.spirit()!=null)
                flights.add(entity);
        }
        CUES.values().removeIf(cue -> !live(cue));
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var selected = new HashSet<UUID>();
        for (var player : world.players().stream()
                .sorted(Comparator.comparingDouble(player -> player.distanceToSqr(mc.player))).toList()) {
            var active = WarriorAnimationClient.active(player.getId());
            if (active == null || !player.isAlive() || player.isSpectator() || player.distanceToSqr(mc.player) > 48 * 48
                    || WarriorAnimationClient.clock() - active.startTick() >= active.durationTicks()
                    || WarriorChargeVisual.scale(player.getId(), 0) > 0) continue;
            var key = ForgeRegistries.ITEMS.getKey(player.getMainHandItem().getItem());
            if (key == null) continue;
            var family = WarriorWeapons.family(player.getMainHandItem());
            var motif = WarriorLineMotifs.select(key.toString(), family, active.animation(), active.hold());
            // Animal apparitions require a server flight. A clip alone must not bypass cooldown.
            if (motif != Motif.GUAN_YU || com.tnc.tnc.warrior.forge.ForgeSpirit.weapon(player.getMainHandItem())!=null) continue;
            if (selected.size() >= MAX_CUES) break;
            selected.add(player.getUUID());
            var previous = CUES.get(player.getUUID());
            if (previous != null && previous.animation() == active) continue;
            Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 side = new Vec3(forward.z, 0, -forward.x);
            Vec3 origin = player.position();
            if (motif == Motif.DRAGON) {
                var ground = world.clip(new ClipContext(origin.add(0, .4, 0), origin.add(0, -3, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (ground.getType() == HitResult.Type.BLOCK) origin = ground.getLocation().add(0, .025, 0);
            }
            CUES.put(player.getUUID(), new Cue(player.getId(), active, motif, family, key.toString(),
                    origin, forward, side));
        }
        CUES.keySet().retainAll(selected);
    }

    private static boolean live(Cue cue) {
        var entity = world.getEntity(cue.entityId());
        if (entity == null || !entity.isAlive() || WarriorAnimationClient.active(cue.entityId()) != cue.animation()) return false;
        var key = ForgeRegistries.ITEMS.getKey(entity instanceof net.minecraft.world.entity.LivingEntity living
                ? living.getMainHandItem().getItem() : net.minecraft.world.item.Items.AIR);
        return key != null && cue.weapon().equals(key.toString())
                && WarriorAnimationClient.clock() - cue.animation().startTick() < cue.animation().durationTicks();
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        syncWorld();
        if (world == null) return;
        var player=Minecraft.getInstance().player;
        boolean sentinel=player!=null && !Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && !player.isInvisible() && player.isAlive() && TemperingClient.points()>=10000
                && WarriorAnimationClient.active(player.getId())==null && flights.isEmpty()
                && com.tnc.tnc.warrior.WarriorWeaponRanks.rank(player.getMainHandItem())>=3
                && com.tnc.tnc.warrior.WarriorWeaponRanks.branch(player.getMainHandItem())!=null;
        if (!sentinel && returns.isEmpty() && flights.isEmpty() && champions.isEmpty() && CUES.isEmpty()) return;
        Vec3 camera = event.getCamera().getPosition();
        var mc = Minecraft.getInstance();
        VertexConsumer body = new WarriorEffectVertexConsumer(BUFFER.getBuffer(BODY));
        trails(body,camera,event.getPartialTick());
        int drawn = 0;
        if(sentinel) {
            var stack=player.getMainHandItem();
            var id=net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
            var pearl=com.tnc.tnc.warrior.forge.ForgeSpirit.weapon(stack);
            var m=pearl!=null?pearl.motif:WarriorLineMotifs.appearance(
                    com.tnc.tnc.warrior.WarriorWeaponRanks.branch(stack),id==null?"":id.getPath());
            if(m==Motif.GUAN_YU)m=Motif.DRAGON;
            if(m!=null){
                double clock=(player.tickCount+event.getPartialTick())*.068;
                var f=Vec3.directionFromRotation(0,player.yBodyRot);
                var right=new Vec3(f.z,0,-f.x);
                var at=player.getPosition(event.getPartialTick()).subtract(f.scale(.66))
                        .add(right.scale(.86+.19*Math.sin(clock))).add(0,1.6+.2*Math.cos(clock),0);
                draw(body,new Frame(m,at,f,right,1,0,.69,.27f,clock*3,true),camera,27);
                drawn++;
            }
        }
        for (var entity : flights) {
            if (drawn >= MAX_DRAWN) break;
            Motif kind;
            boolean arrow = entity instanceof com.tnc.tnc.warrior.WarriorArrowEntity;
            if (entity instanceof com.tnc.tnc.warrior.WarriorArrowEntity shot) kind = shot.spirit();
            else if (entity instanceof com.tnc.tnc.warrior.WarriorSpiritEntity flight) kind = flight.motif();
            else continue;
            if (kind == null || entity.isRemoved()) continue;
            var pos = entity.getPosition(event.getPartialTick());
            double distance = pos.distanceTo(camera);
            if (distance >= 48) continue;
            Vec3 velocity = arrow ? entity.getDeltaMovement() : entity.position().subtract(entity.xo,entity.yo,entity.zo);
            if (velocity.lengthSqr() < .00001) continue;
            Vec3 forward = velocity.normalize();
            Vec3 side = new Vec3(forward.z,0,-forward.x).normalize();
            if (side.lengthSqr() < .01) side = new Vec3(1,0,0);
            double age = entity.tickCount + event.getPartialTick();
            age = arrow ? age*.73 : com.tnc.tnc.warrior.WarriorSpiritFlight.poseTime(age);
            double peak = arrow ? ((com.tnc.tnc.warrior.WarriorArrowEntity)entity).spiritSize()
                    : ((com.tnc.tnc.warrior.WarriorSpiritEntity)entity).spiritSize();
            double unfold = WarriorLineMotifs.smooth(arrow ? age/4 : (age-11)/5);
            double gather=WarriorLineMotifs.smooth(age/(arrow?3:7));
            double scale = (.45+1.2*gather)*(1-unfold)+peak*unfold;
            double fade = arrow ? 1 : WarriorLineMotifs.smooth((26-age)/4);
            double proximity = WarriorLineMotifs.smooth(distance/(2.5*scale));
            // The body breathes before the lunge, making the apparition feel alive.
            double heartbeat = .92 + .08 * Math.sin(age * .31 + kind.ordinal() * .7);
            float alpha = (float) ((.16+.42*proximity)*Math.min(1,(48-distance)/12)*fade*(.25+.75*gather)*heartbeat);

            draw(body,new Frame(kind,pos,forward,side,1,0,scale,alpha,age,arrow),camera,distance);
            drawn++;
        }
        for (var source : CUES.values().stream().sorted(Comparator.comparingDouble(
                cue -> mc.player != null && cue.entityId() == mc.player.getId() ? -1 : cue.origin().distanceToSqr(camera))).toList()) {
            if (!live(source)) continue;
            var cue = attached(source, event.getPartialTick());
            double distance = cue.origin().distanceTo(camera);
            if (distance >= 48) continue;
            if (drawn >= MAX_DRAWN) break;
            double progress = (WarriorAnimationClient.clock() - cue.animation().startTick() + event.getPartialTick())
                    / cue.animation().durationTicks();
            float alpha = WarriorLineMotifs.opacity(progress) * (float) Math.min(1, (48 - distance) / 12);
            if (alpha <= 0) continue;
            drawn++;
            double motion = WarriorHeavyMotion.progress(cue.animation().animation(), cue.family(), false, (float) progress);
            var offset = WarriorLineMotifs.offset(cue.motif());
            Vec3 at = cue.origin().add(cue.forward().scale(offset.z)).add(cue.side().scale(offset.x)).add(0, offset.y, 0);
            double scale = cue.motif() == Motif.DRAGON ? .75 + .4 * WarriorLineMotifs.smooth(progress / .6) : 1;
            if (cue.motif() == Motif.CRANE) at = at.add(0, .45 * WarriorLineMotifs.smooth(progress), 0);
            draw(body, new Frame(cue.motif(), at, cue.forward(), cue.side(), progress, motion, scale, alpha,-1,false), camera, distance);
        }
        champions.sort(Comparator.comparingDouble(boss -> boss.distanceToSqr(camera)));
        double now = world.getGameTime() + event.getPartialTick();
        for (var boss : champions) {
            if (drawn >= MAX_DRAWN) break;
            if (!boss.isAlive() || boss.distanceToSqr(camera)>=48*48) continue;
            var impact = boss.impactCue();
            boolean hit = WarriorChampionMotifs.visible(impact, now, boss.isAlive(), boss.weaponPose())
                    && WarriorChampionMotifs.select(boss.champion(), impact) != null;
            var cue = hit ? impact : boss.warning();
            if (!WarriorChampionMotifs.visible(cue, now, boss.isAlive(), boss.weaponPose())) continue;
            var motif = WarriorChampionMotifs.select(boss.champion(), cue);
            if (motif == null) continue;
            double distance = boss.position().distanceTo(camera);
            double progress = cue.progress(now);
            float alpha = WarriorChampionMotifs.opacity(progress, hit) * (float) Math.min(1, (48 - distance) / 12);
            if (alpha <= 0) continue;
            // Bows lock their target tile in cue.origin(). The spirit belongs behind the archer.
            var forward = cue.forward().multiply(1, 0, 1).normalize();
            var side = new Vec3(forward.z, 0, -forward.x);
            var at = boss.getPosition(event.getPartialTick()).add(forward.scale(-1.35))
                    .add(0, motif == Motif.FALCON ? .8 : .25, 0);
            double scale = Math.min(1.2, .75 + boss.getBbHeight() * .12);
            draw(body, new Frame(motif, at, forward, side, hit ? 1 : progress,
                    WarriorChampionMotifs.motion(progress, hit), scale, alpha,-1,false), camera, distance);
            drawn++;
        }
        BUFFER.endBatch(BODY);
    }

    static void bound(VertexConsumer out,Motif kind,Vec3 center,Vec3 front,Vec3 side,double size,float alpha,double age){
        draw(out,new Frame(kind,center,front,side,1,0,size,alpha,age,true),Vec3.ZERO,33);
    }

    // Keep the traced portrait rigid. Its weapon and the grasping hand share the
    // same image, so the swing moves the entire seal around the player's axis.
    private static void inkPortrait(Frame frame, Vec3 camera) {
        double beat = Math.sin(Math.PI * Math.max(0, Math.min(1, frame.motion())));
        double height = 4.2 * frame.scale();
        Vec3 center = frame.origin().subtract(camera).add(frame.forward().scale(.18 * beat))
                .add(0, .09 * beat, 0);
        Vec3 half = frame.side().scale(height * .375);
        Vec3 left = center.subtract(half), right = center.add(half);
        var buffer = INK_BUFFER;
        var out = buffer.getBuffer(GUAN_INK);
        float alpha = Math.min(1f, frame.alpha() * 1.15f);
        inkVertex(out,left.add(0,height,0),0,0,alpha);
        inkVertex(out,left,0,1,alpha);
        inkVertex(out,right,1,1,alpha);
        inkVertex(out,right.add(0,height,0),1,0,alpha);
        buffer.endBatch(GUAN_INK);
    }

    private static void inkVertex(VertexConsumer out, Vec3 at, float u, float v, float alpha) {
        out.vertex(at.x,at.y,at.z).color(1f-.51f*v,.94f+.04f*v,.72f+.15f*v,alpha)
                .uv(u,v).overlayCoords(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .uv2(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).normal(0,1,0).endVertex();
    }

    private static void draw(VertexConsumer body, Frame frame, Vec3 camera, double distance) {
        if (frame.motif()==Motif.GUAN_YU) {
            inkPortrait(frame,camera);
            return;
        }
        boolean guardian=frame.motif()==Motif.GUAN_YU;
        boolean spirit=frame.age()>=0 || guardian;
        boolean compact=spirit && (frame.scale()<.44 || distance>26);
        int tint=com.tnc.tnc.warrior.SpiritMotion.light(frame.motif());
        var model = spirit ? WarriorLineMotifs.flightModel(frame.motif()) : WarriorLineMotifs.model(frame.motif());
        int stride = distance>32?3:compact || distance>16?2:1;
        Vec3 origin=frame.origin().subtract(camera);
        Vec3 vertical=frame.forward().cross(frame.side());
        if (spirit && !guardian && !compact && distance < 22)
            wisps(body, frame, origin, vertical, tint);
        double reveal = WarriorLineMotifs.reveal(frame.progress());
        if(!spirit || guardian)for (var plate : model.plates()) {
            var points = plate.points();
            Vec3 a = transform(frame, plate.group(), points.get(0), origin, vertical);
            Vec3 b = transform(frame, plate.group(), points.get(1), origin, vertical);
            Vec3 c = transform(frame, plate.group(), points.get(2), origin, vertical);
            Vec3 d = points.size() == 3 ? c : transform(frame, plate.group(), points.get(3), origin, vertical);
            Vec3 normal = b.subtract(a).cross(c.subtract(a)).normalize();
            float shade = (float) (.78 + .22 * Math.abs(normal.x * .48 + normal.y * .80 - normal.z * .34));
            float alpha = plate.opacity() * frame.alpha() * (float) reveal;
            // Only one facing is submitted, so thin feather and cloth panels never blend twice.
            if (normal.dot(a) > 0) quad(body, d, c, b, a, plate.color(), alpha, shade);
            else quad(body, a, b, c, d, plate.color(), alpha, shade);
        }
        for (var stroke : model.strokes()) {
            double revealed = reveal * (stroke.points().size() - 1);
            // Keep incised lines dark. Only the broad, light-coloured accents get an emissive core.
            int color = stroke.color();
            if(guardian)tint=color==0xfff6dd?0xffbe57:color;
            boolean lit = spirit ? color==0xfff6dd : stroke.width() >= .020 && ((color >> 16 & 255) + (color >> 8 & 255) + (color & 255)) >= 490;
            int coreRed = (color >> 16 & 255) * 4 / 5 + 51;
            int coreGreen = (color >> 8 & 255) * 4 / 5 + 51;
            int coreBlue = (color & 255) * 4 / 5 + 51;
            int coreColor = coreRed << 16 | coreGreen << 8 | coreBlue;
            if(compact && stroke.width()<.022)continue;
            Vec3 previous=null,edge=null;
            for (int i = 0; i < stroke.points().size() - 1 && i < revealed; i += stride) {
                int end = Math.min(i + stride, stroke.points().size() - 1);
                Vec3 a = stroke.points().get(i), b = stroke.points().get(end);
                if (end > revealed) b = a.lerp(b, Math.max(0, (revealed - i) / (end - i)));
                Vec3 near = previous!=null ? previous : transform(frame, stroke.group(), a, origin, vertical);
                Vec3 far = transform(frame, stroke.group(), b, origin, vertical);
                previous=far;
                double radius=stroke.width()*frame.scale();
                if(spirit){
                    double u=(i+end)*.5/(stroke.points().size()-1);
                    double taper=Math.sin(Math.PI*u);
                    double wave=Math.cos((guardian?frame.motion()*9:frame.age()*.52)-a.z*3.2+stroke.group()*.67);
                    double w=radius*(compact?.86:guardian && !lit?.43:.64)*(.11+.89*taper);
                    if(!compact && distance<14 && !guardian && a.z<-.65){
                        double drift=WarriorLineMotifs.smooth((-a.z-.65)/2.3);
                        double vapor=frame.age()*.32+stroke.group()*.81-a.z*2;
                        Vec3 driftAxis=vertical.scale(Math.sin(vapor)).add(frame.side().scale(Math.cos(vapor)));
                        Vec3 plume=driftAxis.scale(drift*frame.scale()*.085);
                        strip(body,near.add(plume),far.add(plume),w*1.7,tint,
                                (float)(frame.alpha()*.22*drift*taper));
                    }
                    float energy=(float)(frame.alpha()*(.72+.19*wave)*(.22+.78*taper));
                    // Carry the last cross-section into the next segment so curves stay unbroken.
                    Vec3 normal=near.cross(far).normalize();
                    if(edge!=null && edge.dot(normal)<0)normal=normal.scale(-1);
                    double endTaper=Math.sin(Math.PI*end/(stroke.points().size()-1));
                    Vec3 next=normal.scale(radius*(compact?1.5:guardian && !lit?1.82:2.65)*endTaper);
                    if(edge==null)edge=Vec3.ZERO;
                    mist(body,near,far,edge,next,tint,energy*(compact?.88f:guardian && !lit?.41f:.56f));
                    edge=next;
                    if(guardian && !lit)strip(body,near,far,w*.56,color,energy*.71f);
                    else if(!compact || lit)strip(body,near,far,w*.42,lit?0xfff9e6:coreColor,energy*.98f);
                    continue;
                }
                // Thin lines and emissive cores need only one camera-facing quad.
                if (distance>12 || radius<.024)
                    strip(body,near,far,radius,stroke.color(),frame.alpha()*.82f);
                else tube(body,near,far,radius,stroke.color(),frame.alpha()*.82f);
                if (lit) strip(body,near,far,radius*.24,coreColor,frame.alpha()*.65f);
            }
        }
    }

    private static Cue attached(Cue cue, float partial) {
        if (cue.motif() == Motif.DRAGON) return cue;
        var entity = world.getEntity(cue.entityId());
        if (entity == null) return cue;
        float yaw = net.minecraft.util.Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
        var forward = Vec3.directionFromRotation(0, yaw);
        return new Cue(cue.entityId(), cue.animation(), cue.motif(), cue.family(), cue.weapon(),
                entity.getPosition(partial), forward, new Vec3(forward.z, 0, -forward.x));
    }

    private static Vec3 transform(Frame frame, int group, Vec3 point, Vec3 origin, Vec3 vertical) {
        var local = (frame.age()>=0
                ? WarriorLineMotifs.flightPose(frame.motif(),group,point,frame.age(),frame.arrow())
                : WarriorLineMotifs.pose(frame.motif(), group, point, frame.motion())).scale(frame.scale());
        var u=frame.side();
        var w=frame.forward();
        return origin.add(u.x*local.x+vertical.x*local.y+w.x*local.z,
                u.y*local.x+vertical.y*local.y+w.y*local.z,
                u.z*local.x+vertical.z*local.y+w.z*local.z);
    }

    private static void mist(VertexConsumer out,Vec3 a,Vec3 b,Vec3 start,Vec3 end,int color,float alpha){
        // Two halves share a bright spine. Interpolation fades to zero at both margins.
        vertex(out,a.add(start),color,0,1);
        vertex(out,b.add(end),color,0,1);
        vertex(out,b,color,alpha,1);
        vertex(out,a,color,alpha,1);
        vertex(out,a,color,alpha,1);
        vertex(out,b,color,alpha,1);
        vertex(out,b.subtract(end),color,0,1);
        vertex(out,a.subtract(start),color,0,1);
    }

    // Broken streams peel off the shoulders. Only two short strips, no duplicate meshes.
    private static void wisps(VertexConsumer out, Frame frame, Vec3 origin, Vec3 up, int tint) {
        double age=frame.age(), size=frame.scale();
        double flare=frame.arrow()?.48:1-WarriorLineMotifs.smooth(Math.abs(age-13)/5);
        for(int sign=-1;sign<=1;sign+=2) {
            Vec3 last=null;
            for(int i=0;i<=12;i++) {
                double t=i/12., phase=age*.32-t*4.6+sign*.6;
                double spread=.24+.32*t+.17*flare;
                Vec3 next=origin.add(frame.forward().scale(size*(.12-1.95*t)))
                        .add(frame.side().scale(sign*size*spread*(1+.28*Math.cos(phase))))
                        .add(up.scale(size*(.14+.32*Math.sin(phase)+.16*t*t)));
                if(last!=null){
                    double pulse=.5+.5*Math.cos(phase*2.1);
                    double taper=Math.sin(Math.PI*(t-1./24));
                    double width=size*.014*taper*(.6+pulse+flare);
                    strip(out,last,next,width*2.6,tint,frame.alpha()*.13f);
                    strip(out,last,next,width,pulse>.85?0xfff4dc:tint,
                            (float)(frame.alpha()*(.22+.47*pulse)*taper));
                    if (i > 1 && i < 11 && (i + sign) % 3 == 0) {
                        Vec3 spark = next.add(up.scale(Math.sin(phase*1.7)*size*.055));
                        strip(out,next,spark,width*.72,0xfff6d0,(float)(frame.alpha()*.28*pulse));
                    }
                }
                last=next;
            }
        }
    }

    static void strip(VertexConsumer out, Vec3 a, Vec3 b, double radius, int color, float alpha) {
        Vec3 n=a.cross(b);
        double length=n.lengthSqr();
        if (length<1e-14) return;
        Vec3 offset=n.scale(radius/Math.sqrt(length));
        quad(out,a.add(offset),b.add(offset),b.subtract(offset),a.subtract(offset),color,alpha,.86f);
    }

    private static void tube(VertexConsumer out, Vec3 a, Vec3 b, double radius, int color, float alpha) {
        var direction = b.subtract(a);
        if (direction.lengthSqr() < 1e-10) return;
        var unit = direction.normalize();
        var axis = Math.abs(unit.y) > .93 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        var u = direction.cross(axis).normalize().scale(radius);
        var v = unit.cross(u);
        Vec3 a0 = a.add(u), a1 = a.add(v), a2 = a.subtract(u), a3 = a.subtract(v);
        Vec3 b0 = b.add(u), b1 = b.add(v), b2 = b.subtract(u), b3 = b.subtract(v);
        quad(out, a0, b0, b1, a1, color, alpha, 1);
        quad(out, a1, b1, b2, a2, color, alpha, .8f);
        quad(out, a2, b2, b3, a3, color, alpha, .5f);
        quad(out, a3, b3, b0, a0, color, alpha, .68f);
        quad(out, a3, a2, a1, a0, color, alpha, .82f);
        quad(out, b0, b1, b2, b3, color, alpha, .92f);
    }

    private static void quad(VertexConsumer out, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha, float shade) {
        vertex(out, a, color, alpha, shade);
        vertex(out, b, color, alpha, shade);
        vertex(out, c, color, alpha, shade);
        vertex(out, d, color, alpha, shade);
    }

    private static void vertex(VertexConsumer out, Vec3 at, int color, float alpha, float shade) {
        out.vertex(at.x, at.y, at.z)
                .color(((color >> 16) & 255) / 255f * shade, ((color >> 8) & 255) / 255f * shade,
                        (color & 255) / 255f * shade, alpha).endVertex();
    }
}
