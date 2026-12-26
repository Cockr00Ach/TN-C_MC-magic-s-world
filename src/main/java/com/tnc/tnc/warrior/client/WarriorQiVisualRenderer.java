package com.tnc.tnc.warrior.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.TNMod;
import com.tnc.tnc.warrior.*;
import com.tnc.tnc.warrior.client.WarriorQiMesh.Form;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Client-only. Travelling blades follow launch snapshots. Short strokes follow the weapon clip. */
@Mod.EventBusSubscriber(modid=TNMod.MODID, value=Dist.CLIENT)
public final class WarriorQiVisualRenderer {
    private record Burst(Vec3 origin, Vec3 direction, Form form, WarriorWaveStyle.Pattern style, long born, int core, int edge,
                         double scale, int sign, double speed, double duration, Ground floor) {}
    private static final List<Burst> BURSTS=new ArrayList<>();
    private static final Map<Player,WarriorAnimationClient.Active> RELEASED=new WeakHashMap<>();
    private static final MultiBufferSource.BufferSource BUFFERS=MultiBufferSource.immediateWithBuffers(
            Map.of(WarriorTrailRenderType.TYPE,new BufferBuilder(131072),
                   WarriorUltimateRadianceRenderType.TYPE,new BufferBuilder(131072)),new BufferBuilder(4096));
    private static ClientLevel world;
    private WarriorQiVisualRenderer() {}

    private static void changeWorld(ClientLevel level) {
        if(world==level)return;
        BURSTS.clear();
        RELEASED.clear();
        world=level;
    }
    private static void emit(Burst b) {
        if(BURSTS.size()>=96)BURSTS.remove(0);
        BURSTS.add(b);
    }
    private static Form form(WarriorAnimation action) {
        return switch(action) {
            case SLASH_LEFT, SLASH_RIGHT, SWORD_RETREAT, SWORD_SWALLOW, SCYTHE_POUNCE,
                 SCYTHE_HOOK, SCYTHE_EXECUTE -> Form.CUT;
            case SLASH_HORIZONTAL, SPIN_SLASH, SWORD_SPIN, GS_SWEEP, GS_ADVANCE, SPEAR_RETURN,
                 SCYTHE_REAP, SCYTHE_WHIRL, HM_CUT -> Form.SWEEP;
            case OVERHEAD_SMASH, GROUND_QUAKE, GS_SMASH, GS_RIFT, HM_CRUSH,
                 HM_QUAKE, HM_RUIN, HM_DRIVE -> Form.QUAKE;
            case SWORD_BREAKER, SWORD_COUNTER, THRUST_DASH, SPEAR_BREAK, SPEAR_DRAGON,
                 SPEAR_FLOW -> Form.VERTICAL;
            default -> null;
        };
    }

    static boolean launch(ClientLevel level, WarriorWavePacket packet) {
        changeWorld(level);
        var style=WarriorWaveStyle.unpack(packet.edge());
        Form shape=packet.crescent()?Form.CRESCENT:form(packet.animation());
        if(shape==null && style==null)return false;
        if(shape==null)shape=Form.SWEEP;
        Vec3 dir=packet.direction(), start=packet.origin();
        int shell=packet.edge() & 0xffffff;
        if(shape==Form.QUAKE) {
            // Terrain debris stays anchored. Only the front travels with the damage volume.
            if(style==null || style.style()==WarriorWaveStyle.HAMMER || style.style()==WarriorWaveStyle.GREAT)
                quake(start.add(dir.scale(.64)),dir,packet.core(),shell,1);
            if(style==null)return false;
            shape=Form.SWEEP;
        }
        double range=packet.range();
        var hit=clip(start,start.add(dir.scale(range)));
        if(hit.getType()!=HitResult.Type.MISS)range=start.distanceTo(hit.getLocation());
        if(range<.08)return true;
        double scale=shape==Form.CRESCENT ? .82+.16*packet.halfWidth()
                : shape==Form.VERTICAL ? .9+.12*packet.halfWidth()
                : Math.min(1.24,.50+.43*packet.halfWidth());
        if(style!=null)scale=switch(style.style()){
            case GREAT, GUANDAO, HAMMER, SCYTHE -> (.42 + packet.halfWidth()) / 2.36;
            case HALBERD -> (.56 + packet.halfWidth()) / 1.77;
            case SPEAR -> 1;
            default -> scale;
        };
        emit(new Burst(start.add(0,-.31,0),dir,shape,style,level.getGameTime(),packet.core(),shell,
                scale,1,packet.speed(),range/packet.speed(),null));
        return true;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();
        changeWorld(mc.level);
        if(world==null || mc.isPaused())return;
        long now=world.getGameTime();
        BURSTS.removeIf(b->now-b.born>=b.duration);
        var camera=mc.getCameraEntity();
        if(camera==null)return;
        for(var player:world.players()){
            if(!player.isAlive() || player.isInvisible() || player.distanceToSqr(camera)>48*48)continue;
            var active=WarriorAnimationClient.active(player.getId());
            if(active==null || active.hold() || active==RELEASED.get(player))continue;
            var stack=player.getMainHandItem();
            var family=WarriorWeapons.family(stack);
            Form shape=form(active.animation());
            // Combo waves have their own authoritative release, including jumps and delayed lunges.
            if(shape==null || family==null || !family.melee() || active.slot()==1 ||
                    (active.slot()>=0 && active.slot()<7 &&
                     hasLaunch(family,active.slot(),stack))){
                RELEASED.put(player,active);
                continue;
            }
            var clip=WarriorMartialClips.clip(active,stack);
            float contact=clip!=null && clip.moves("bladeWave") ? clip.rotation("bladeWave",0)[0] : .52f;
            float phase=active.poseProgress(player,active.progress(0));
            if(phase<contact)continue;
            RELEASED.put(player,active);
            if(phase>contact+.22f)continue;
            var key=ForgeRegistries.ITEMS.getKey(stack.getItem());
            String element=WarriorDomainLink.activeElementId(player);
            if(element==null)element=stack.hasTag()?stack.getTag().getString(WindInfusion.ELEMENT_KEY):"";
            var appearance=WarriorTrailAppearance.of(key==null?"":key.getPath(),family,element);
            var waveStyle=WarriorWaveStyle.select(key==null?"":key.getPath(),family.name());
            double yaw=Math.toRadians(player.getYRot());
            Vec3 dir=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
            Vec3 origin=player.position().add(dir.scale(1.5));
            if(shape==Form.QUAKE) {
                if(waveStyle.style()==WarriorWaveStyle.HAMMER || waveStyle.style()==WarriorWaveStyle.GREAT)
                    quake(origin,dir,appearance.core(),appearance.shell(),.86);
                shape=Form.SWEEP;
            }
            int sign=(active.animation()==WarriorAnimation.SLASH_RIGHT || active.returnCut())?-1:1;
            if(player.getMainArm()==HumanoidArm.LEFT)sign=-sign;
            boolean basic=active.animation().priority()==0;
            double scale=basic?.78:1;
            emit(new Burst(origin.add(0,1-scale,0),dir,shape,waveStyle,now,appearance.core(),appearance.shell(),scale,
                    sign,0,basic?6:shape.ticks,null));
        }
    }

    private static boolean hasLaunch(WarriorWeaponFamily family,int slot,net.minecraft.world.item.ItemStack stack){
        var skill=WarriorCombos.bySlot(family,slot);
        return skill!=null && WarriorWaves.specFor(WarriorPerformance.forWeapon(skill,stack))!=null;
    }

    private static HitResult clip(Vec3 a,Vec3 b) {
        return world.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,null));
    }
    private static void quake(Vec3 origin,Vec3 dir,int core,int edge,double scale){
        var hit=clip(origin.add(0,.55,0),origin.add(0,-1.55,0));
        if(hit.getType()==HitResult.Type.MISS)return;
        var base=hit.getLocation();
        emit(new Burst(base,dir,Form.QUAKE,null,world.getGameTime(),core,edge,scale,1,0,
                Form.QUAKE.ticks,new Ground(base,dir,scale)));
    }

    /** Sample collision surfaces once per half block, including negative results over ledges. */
    private static final class Ground implements WarriorQiMesh.Floor {
        final Vec3 base,dir;
        final double scale;
        final double[] cache=new double[19*19];
        Ground(Vec3 base,Vec3 dir,double scale){
            this.base=base;this.dir=dir;this.scale=scale;
            Arrays.fill(cache,Double.POSITIVE_INFINITY);
        }
        public double height(double x,double z){
            double dx=(z*dir.x-x*dir.z)*scale, dz=(z*dir.z+x*dir.x)*scale;
            int ix=(int)Math.floor((base.x+dx)*2)-(int)Math.floor(base.x*2);
            int iz=(int)Math.floor((base.z+dz)*2)-(int)Math.floor(base.z*2);
            if(Math.abs(ix)>9||Math.abs(iz)>9)return Double.NaN;
            int i=(ix+9)*19+iz+9;
            if(cache[i]==Double.POSITIVE_INFINITY){
                Vec3 p=base.add(dx,0,dz);
                var hit=clip(p.add(0,.68,0),p.add(0,-.78,0));
                cache[i]=hit.getType()==HitResult.Type.MISS?Double.NaN:(hit.getLocation().y-base.y)/scale;
            }
            return cache[i];
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event){
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_WEATHER || BURSTS.isEmpty()
                || world==null || world!=Minecraft.getInstance().level)return;
        Vec3 cam=event.getCamera().getPosition();
        var body=WarriorTrailRenderType.buffer(BUFFERS);
        var light=WarriorUltimateRadianceRenderType.buffer(BUFFERS);
        int detailed=0;
        for(int i=BURSTS.size()-1;i>=0;i--){
            var b=BURSTS.get(i);
            double age=WarriorWaveVisual.age(world.getGameTime(),b.born,event.getPartialTick());
            if(age>=b.duration)continue;
            double flight=b.speed>0 ? age*b.speed : .38*WarriorQiMesh.ease(age/4);
            Vec3 dir=b.direction;
            Vec3 center=b.origin.subtract(cam).add(dir.scale(b.floor==null?flight:0));
            if(center.lengthSqr()>96*96)continue;
            boolean near=center.lengthSqr()<30*30 && detailed++<10;
            double fade=WarriorQiMesh.clamp((b.duration-age)/(b.speed>0?1.35:b.duration*.72));
            if(b.speed==0 && b.floor==null)fade*=.82;
            // A blade just outside the first-person near plane should not white out the reticle.
            if(b.floor==null && center.lengthSqr()<4)fade*=.28+.72*center.lengthSqr()/4;
            WarriorQiMesh.Output sink=(glow,p,color,alpha)->{
                VertexConsumer out=glow?light:body;
                out.vertex(center.x+(p.z()*dir.x-p.x()*dir.z)*b.scale,center.y+p.y()*b.scale,
                        center.z+(p.z()*dir.z+p.x()*dir.x)*b.scale)
                        .color((color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f,(float)alpha).endVertex();
            };
            new WarriorQiMesh(sink,b.floor,near,age,fade,b.core,b.edge).draw(b.form,b.sign,b.style);
        }
        BUFFERS.endBatch(WarriorTrailRenderType.TYPE);
        BUFFERS.endBatch(WarriorUltimateRadianceRenderType.TYPE);
    }
}
