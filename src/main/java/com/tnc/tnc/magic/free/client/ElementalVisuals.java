package com.tnc.tnc.magic.free.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import static com.tnc.tnc.magic.free.ElementalIntent.*;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class ElementalVisuals {
    private record Seen(ElementalNetwork.Visual packet,long received,Vec3 previous,int receivedClientTick,int phaseClientTick){}
    private static final Map<Long,Seen> VIEWS=new LinkedHashMap<>();
    private static final MultiBufferSource.BufferSource THUNDER_BUFFER=thunderBuffer();
    private static MultiBufferSource.BufferSource thunderBuffer(){
        var layers=new java.util.LinkedHashMap<net.minecraft.client.renderer.RenderType,BufferBuilder>();
        layers.put(com.tnc.tnc.client.lightning.LightningRenderTypes.DARK,new BufferBuilder(131072));
        layers.put(com.tnc.tnc.client.lightning.LightningRenderTypes.BOLT,new BufferBuilder(262144));
        return MultiBufferSource.immediateWithBuffers(layers,new BufferBuilder(65536));
    }
    private static final MultiBufferSource.BufferSource BUFFER=MultiBufferSource.immediate(new BufferBuilder(262144));
    private static final RenderType GLOW=WaterEffectPass.create(ResourceLocation.fromNamespaceAndPath("tnc","textures/entity/eclipse/white.png"));
    private static net.minecraft.client.multiplayer.ClientLevel world;
    private static long rendered;
    static Map<String,Object> auditSnapshot(){return Map.of("rendered",rendered,"forms",VIEWS.values().stream().filter(v->v.packet.phase()==ElementalNetwork.FORM).count(),"active",VIEWS.values().stream().filter(v->v.packet.phase()!=ElementalNetwork.FORM).count());}
    public static void accept(ElementalNetwork.Visual packet){
        var mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().equals(packet.dimension())||packet.ability()<0||packet.ability()>=Ability.values().length)return;
        if (packet.phase() == ElementalNetwork.END) {
            Seen ended = VIEWS.remove(packet.id());
            long tick = mc.level.getGameTime();
            if (ended != null && ended.packet.phase() == ElementalNetwork.BURN
                    && Ability.values()[packet.ability()] == Ability.VIOLET_FIRE
                    && ended.packet.started() + ended.packet.duration() > tick + 9) {
                var residue = new ElementalNetwork.Visual(packet.dimension(), packet.owner(), packet.id(),
                        FireCastVisuals.VIOLET_OUT, packet.ability(), packet.flags(), packet.power(),
                        packet.at(), Vec3.ZERO, tick, 8, packet.target());
                VIEWS.put(-packet.id(), new Seen(residue, tick, null, mc.gui.getGuiTicks(),mc.gui.getGuiTicks()));
            }
            return;
        }
        // Impact is transient and does not replace the parent area's regular position.
        long key=packet.phase()==ElementalNetwork.IMPACT?-packet.id():packet.id();
        long tick = mc.level.getGameTime();
        Seen last = VIEWS.get(key);
        Vec3 previous = last != null && movingEffect(packet) && movingEffect(last.packet)
                ? flightPosition(last, tick) : null;
        int receipt=mc.gui.getGuiTicks();
        int phaseStart=last!=null && last.packet.phase()==packet.phase() && last.packet.started()==packet.started()
                ?last.phaseClientTick:receipt;
        VIEWS.put(key,new Seen(packet,tick,previous,receipt,phaseStart));while(VIEWS.size()>192)VIEWS.remove(VIEWS.keySet().iterator().next());
    }
    private static final it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap CURSES=new it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap();
    static int curseMask(int entityId){return CURSES.get(entityId);}

    private static final java.util.ArrayList<ElementalNetwork.Visual> CURSE_LABELS=new java.util.ArrayList<>();
    private static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap CURSE_ROWS=new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
    private static final it.unimi.dsi.fastutil.longs.LongOpenHashSet SECONDARY_DIES=new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
    private static final java.util.Comparator<ElementalNetwork.Visual> CURSE_ORDER=java.util.Comparator
            .comparingInt(ElementalNetwork.Visual::target).thenComparingInt(ElementalNetwork.Visual::ability)
            .thenComparing(ElementalNetwork.Visual::owner);
    static int curseRow(long id){return CURSE_ROWS.get(id);}
    static boolean primaryDie(long id){return !SECONDARY_DIES.contains(id);}
    private static void collectCurses(){
        CURSES.clear();CURSE_LABELS.clear();CURSE_ROWS.clear();SECONDARY_DIES.clear();
        for(Seen view:VIEWS.values()){
            var p=view.packet;
            if(p.phase()!=ElementalNetwork.STATUS || p.target()<0)continue;
            int slot=DarkCurseArt.index(Ability.values()[p.ability()]);
            if(slot>=0){
                CURSES.put(p.target(),CURSES.get(p.target())|(1<<slot));
                CURSE_LABELS.add(p);
            }
        }
        CURSE_LABELS.sort(CURSE_ORDER);
        int previousTarget=-1,previousAbility=-1,row=0;
        for(var p:CURSE_LABELS){
            if(p.target()!=previousTarget){row=0;previousAbility=-1;}
            if(p.ability()==previousAbility)SECONDARY_DIES.add(p.id());
            CURSE_ROWS.put(p.id(),row++);
            previousTarget=p.target();previousAbility=p.ability();
        }
    }

    static double wraithStrikeAge(ElementalNetwork.Visual spirit,double clock){
        double newest=Double.POSITIVE_INFINITY;
        for(Seen seen:VIEWS.values()){
            var cue=seen.packet;
            if(cue.phase()==ElementalNetwork.ARC && cue.power()==2 && cue.ability()==spirit.ability()
                    && cue.owner().equals(spirit.owner()) && cue.target()==(int)(spirit.id()&0x7fffffff))
                newest=Math.min(newest, clock-seen.receivedClientTick);
        }
        return Double.isFinite(newest)?newest:-1;
    }

    static Vec3 guardSpan(ElementalNetwork.Visual packet, float partialTick){
        var level=Minecraft.getInstance().level;
        if(level==null || packet.velocity().lengthSqr()<.001)return packet.velocity();
        var source=level.getEntity(packet.target());
        if(source==null)return packet.velocity();
        for(var seen:VIEWS.values()){
            var other=seen.packet;
            if(other.ability()!=packet.ability() || other.phase()!=ElementalNetwork.STATUS
                    || !other.owner().equals(packet.owner()) || other.target()==packet.target())continue;
            var partner=level.getEntity(other.target());
            if(partner!=null)return partner.getPosition(partialTick).add(0,partner.getBbHeight()*.5,0)
                    .subtract(source.getPosition(partialTick).add(0,source.getBbHeight()*.5,0));
        }
        return packet.velocity();
    }
    public static boolean maintaining(UUID owner){return VIEWS.values().stream().anyMatch(v->v.packet.owner().equals(owner)&&v.packet.phase()==ElementalNetwork.ACTIVE&&Ability.values()[v.packet.ability()].channel());}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();if(mc.level!=world){VIEWS.clear();world=mc.level;}if(world==null)return;long now=world.getGameTime();VIEWS.values().removeIf(v->(localClock(Ability.values()[v.packet.ability()])?mc.gui.getGuiTicks()-v.receivedClientTick:now-v.received)>((v.packet.phase()==ElementalNetwork.IMPACT||v.packet.phase()==ElementalNetwork.ARC)?16:Math.max(30,v.packet.duration())));}
    @Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Reload {
        @SubscribeEvent public static void register(RegisterClientReloadListenersEvent event){event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)resources->Minecraft.getInstance().execute(()->{ElementalMeshes.clear();LightAssembly.clear();}));}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_WEATHER)return;var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        Vec3 camera=event.getCamera().getPosition();double now=mc.level.getGameTime()+event.getPartialTick();var pose=new PoseStack();
        var fire = new FireCastVisuals(pose, BUFFER, now);
        rendered++;
        collectCurses();
        for(var seen:VIEWS.values()){
            var p=seen.packet;var ability=Ability.values()[p.ability()];var intent=new Intent(ability,p.flags(),0,p.power());
            Vec3 at=p.at();double age=Math.max(0,now-p.started());var anchor=p.target()<0?null:mc.level.getEntity(p.target());
            if(ability==Ability.SHADOW_HIDE && p.phase()==ElementalNetwork.STATUS && !p.owner().equals(mc.player.getUUID())){
                var caster=mc.level.getPlayerByUUID(p.owner());
                if(caster==null || !mc.player.isAlliedTo(caster))continue;
            }
            boolean isFire = ability.element() == Element.FIRE;
            boolean groundAnchor=p.phase()==ElementalNetwork.STATUS
                    && (ability==Ability.SHADOW_SWAP||ability==Ability.THUNDER_RETURN);
            if (anchor != null && !groundAnchor && ((ability.element()==Element.DARK && p.phase()==ElementalNetwork.FORM && ability.target==Target.ENEMY)
                    || (isFire && p.phase() != ElementalNetwork.IMPACT)
                    || (!isFire && p.phase() != ElementalNetwork.FORM
                    && (p.phase() == ElementalNetwork.STATUS || (p.phase()==ElementalNetwork.ACTIVE && ability!=Ability.SOUL_DRAIN && ElementalArt.anchors(ability)))))) {
                at = anchor.getPosition(event.getPartialTick()).add(0, anchor.getBbHeight() * .5, 0);
            } else if (movingEffect(p)) {
                at = flightPosition(seen, now);

            }
            if(at.distanceToSqr(camera)>100*100)continue;
            if (ability == Ability.VIOLET_FIRE && p.phase() == ElementalNetwork.FORM) {
                var caster = mc.level.getPlayerByUUID(p.owner());
                if (caster != null) fire.violetCalling(camera, caster.getEyePosition(event.getPartialTick()),
                        caster.getLookAngle(), at, age, p.duration());
            }
            pose.pushPose();pose.translate(at.x-camera.x,at.y-camera.y,at.z-camera.z);
            if(at.distanceToSqr(camera)<48*48)
                StoneResonance.show(pose,BUFFER,p,intent,age);
            if (isFire) fire.draw(p, intent, age, Math.max(0, now - seen.received));
            else
                if(localClock(ability)){
                    double clientTick=mc.gui.getGuiTicks()+event.getPartialTick();
                    double phaseAge=Math.max(0,clientTick-seen.phaseClientTick);
                    ElementalArt.draw(pose,ability.element()==Element.LIGHTNING?THUNDER_BUFFER:BUFFER,p,intent,phaseAge,clientTick,Math.max(0,clientTick-seen.receivedClientTick));
                }else ElementalArt.draw(pose,BUFFER,p,intent,age,now,now-seen.received);
            pose.popPose();
        }
        BUFFER.endBatch();
        THUNDER_BUFFER.endBatch();
    }
    private static boolean localClock(Ability a){return a.element()==Element.LIGHTNING || a.element()==Element.LIGHT || a.element()==Element.DARK;}
    private static boolean movingEffect(ElementalNetwork.Visual packet) {
        Ability ability = Ability.values()[packet.ability()];
        return packet.phase() == ElementalNetwork.ACTIVE
                && (packet.target() == -2 || (packet.target() == -1 && ability.target == Target.PROJECTILE)
                    || ability == Ability.SUMMON_WRAITH || ability == Ability.SPIRIT_SWARM);
    }

    private static Vec3 flightPosition(Seen seen, double now) {
        double elapsed = Math.min(3, Math.max(0, now - seen.received));
        Vec3 at = seen.packet.at().add(seen.packet.velocity().scale(elapsed));
        if (seen.previous != null && elapsed < 2) {
            at = at.add(seen.previous.subtract(seen.packet.at()).scale(1 - elapsed / 2));
        }
        return at;
    }
    static void line(PoseStack pose,Vec3 from,Vec3 to,double width,float r,float g,float b,double alpha){Vec3 right=StoneResonance.side(pose,to.subtract(from),width);if(right.lengthSqr()<1e-8)right=new Vec3(width,0,0);quad(pose,BUFFER.getBuffer(GLOW),from.subtract(right),from.add(right),to.add(right),to.subtract(right),r,g,b,(float)alpha,0,1);}
    private static void quad(PoseStack pose,VertexConsumer out,Vec3 a,Vec3 b,Vec3 c,Vec3 d,float r,float g,float blue,float alpha,float bottom,float top){Vec3[] points={a,b,c,d};for(int n=0;n<4;n++){Vec3 v=points[n];out.vertex(pose.last().pose(),(float)v.x,(float)v.y,(float)v.z).color(r,g,blue,Math.max(0,Math.min(1,alpha))).uv(n==0||n==3?0:1,n<2?bottom:top).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(),0,0,1).endVertex();}}
    private ElementalVisuals(){}
}
