package com.tnc.tnc.skyacademy.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.skyacademy.AcademyNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class HermitPassageScene {
    private static final int STRIKE=20, GRIP=38, TAKEOFF=44;
    private static final MultiBufferSource.BufferSource ACTORS=MultiBufferSource.immediate(new BufferBuilder(262144));
    private static HermitPassageScene scene;
    private static final class FilmHero extends RemotePlayer {
        FilmHero(ClientLevel level,net.minecraft.client.player.LocalPlayer original) {
            super(level,original.getGameProfile());
            for(var slot : EquipmentSlot.values()) setItemSlot(slot,original.getItemBySlot(slot).copy());
            int parts=0;
            for(var part:PlayerModelPart.values())if(original.isModelPartShown(part))parts|=part.getMask();
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION,(byte)parts);
        }
    }
    private final ClientLevel level;
    private final long token;
    private final boolean returning;
    private final int masterId;
    private final Vec3 stage, mentor, forward, right, flightDirection, flightSide;
    private final float heroYaw, flightYaw;
    private final ArmorStand camera;
    private final RemotePlayer hero;
    private final CameraType previousCamera;
    private final boolean previousHidden;
    private final HermitSceneArt.Crane crane;
    private final HermitSceneArt.Master master;
    private int tick, fade=-1, waiting;
    private boolean covered, finished, arrived;

    private HermitPassageScene(Minecraft mc,CompoundTag packet) throws IOException {
        level=mc.level;
        token=packet.getLong("Token");
        returning=packet.getBoolean("Return");
        masterId=packet.getInt("Master");
        stage=point(packet,"Stage");
        mentor=point(packet,"Mentor");
        Vec3 look=Vec3.directionFromRotation(0,mc.player.getYRot());
        var axis=flat(mentor.subtract(stage));
        forward=returning||axis.lengthSqr()<.01?look:axis;
        right=new Vec3(-forward.z,0,forward.x);
        flightDirection=forward.scale(.78).add(right.scale(.62)).normalize();
        flightSide=new Vec3(-flightDirection.z,0,flightDirection.x);
        heroYaw=yaw(forward);
        flightYaw=yaw(flightDirection);
        crane=returning?new HermitSceneArt.Crane():null;
        master=returning?null:new HermitSceneArt.Master();
        hero=new FilmHero(level,mc.player);
        camera=new ArmorStand(level,stage.x,stage.y,stage.z);
        camera.setInvisible(true);
        camera.setNoGravity(true);
        previousCamera=mc.options.getCameraType();
        previousHidden=mc.options.hideGui;
        mc.options.hideGui=false;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setScreen(null);
        mc.setCameraEntity(camera);
        view(0);
    }

    static void start(CompoundTag packet) {
        var mc=Minecraft.getInstance();
        close();
        if (mc.level==null||mc.player==null) return;
        if(mc.getCameraEntity()!=mc.player){
            AcademyNetwork.action(packet.getLong("Token"),"hermit_abort");
            return;
        }
        try { scene=new HermitPassageScene(mc,packet); }
        catch (RuntimeException | IOException error) {
            AcademyNetwork.action(packet.getLong("Token"),"hermit_abort");
            com.mojang.logging.LogUtils.getLogger().error("Failed to open Quartz Summit travel film",error);
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.tnc.crane_whistle.film"),true);
        }
    }
    static void finish(CompoundTag p) {
        if(scene==null||scene.token!=p.getLong("Token"))return;
        scene.finished=true;
        scene.arrived=p.getBoolean("Arrived");
        if(!scene.arrived&&!scene.covered)close();
    }
    public static boolean active() { return scene!=null; }
    private static void close() {
        if(scene==null)return;
        var mc=Minecraft.getInstance();
        if(mc.getCameraEntity()==scene.camera)mc.setCameraEntity(mc.player);
        mc.options.setCameraType(scene.previousCamera);
        mc.options.hideGui=scene.previousHidden;
        scene=null;
    }

    private static Vec3 point(CompoundTag t,String key) { return new Vec3(t.getDouble(key+"X"),t.getDouble(key+"Y"),t.getDouble(key+"Z")); }
    private static Vec3 flat(Vec3 v) { return new Vec3(v.x,0,v.z).normalize(); }
    private static float yaw(Vec3 v) { return (float)Math.toDegrees(Math.atan2(-v.x,v.z)); }
    private static float ease(float p) { p=Mth.clamp(p,0,1);return p*p*(3-2*p); }
    private static float span(float t,float from,float to) { return ease((t-from)/(to-from)); }

    private Vec3 behind() { return stage.subtract(forward.scale(.95)).add(right.scale(.23)); }
    private Vec3 masterAt(float t) {
        if(t<12)return mentor.add(forward.scale(-.10*span(t,3,10)));
        return behind().add(forward.scale(.33*span(t,14,STRIKE)-.17*span(t,23,32)));
    }
    private Vec3 heroBeforeFall(float t) {
        return stage.add(forward.scale(.21*span(t,STRIKE,27))).add(right.scale(.23*span(t,23,32)));
    }

    private void orientCrane(PoseStack stack) {
        stack.mulPose(Axis.YP.rotationDegrees(180-flightYaw));
        stack.scale(1,-1,1);
    }
    private Vec3 craneAt(float t) {
        crane.pose(GRIP);
        var basis=new PoseStack();
        orientCrane(basis);
        var contact=stage.add(0,1.34,0).subtract(crane.grip(basis));
        if(t<=GRIP) {
            float glide=span(t,0,GRIP);
            return contact.subtract(flightDirection.scale(22*(1-glide)))
                    .add(0,8.4*(1-glide),0).add(flightSide.scale(-4*(1-glide)));
        }
        float departure=span(t,TAKEOFF,98);
        return contact.add(flightDirection.scale(26*departure)).add(0,16*departure,0);
    }
    private Vec3 heroReturn(float t, Vec3 bird) {
        if(t<GRIP)return stage;
        crane.pose(t);
        var basis=new PoseStack();
        orientCrane(basis);
        return bird.add(crane.grip(basis)).subtract(0,1.34,0);
    }

    private void view(float t) {
        Vec3 eye,focus;
        if(returning){
            var bird=craneAt(t);
            float widen=span(t,12,35), climb=span(t,48,92);
            var body=heroReturn(t,bird);
            focus=stage.add(0,1.3,0).lerp(bird.add(0,1.0,0),.68*(1-widen))
                    .lerp(body.add(0,1.35,0).lerp(bird,.32),climb);
            eye=stage.add(flightSide.scale(11+climb*4)).subtract(flightDirection.scale(5.4))
                    .add(0,4.3+climb*7,0).add(flightDirection.scale(climb*10));
        }else{
            float turn=span(t,3,15);
            focus=stage.add(0,1.25-.62*span(t,21,34),0).lerp(masterAt(t).add(0,1.25,0),.38);
            eye=stage.add(right.scale(3.35-.42*turn)).add(forward.scale(1.55-2.2*turn))
                    .add(0,1.65-.59*span(t,22,34),0);
        }
        var mc=Minecraft.getInstance();
        var hit=level.clip(new ClipContext(focus,eye,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        if(hit.getType()==HitResult.Type.BLOCK)eye=hit.getLocation().lerp(focus,.10);
        var look=focus.subtract(eye);
        camera.setPos(eye.x,eye.y-camera.getEyeHeight(),eye.z);
        camera.setYRot(yaw(look));
        camera.setXRot((float)-Math.toDegrees(Math.atan2(look.y,look.horizontalDistance())));
        camera.xOld=camera.xo=camera.getX();camera.yOld=camera.yo=camera.getY();camera.zOld=camera.zo=camera.getZ();
        camera.yRotO=camera.getYRot();camera.xRotO=camera.getXRot();
    }

    @SubscribeEvent public static void update(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END||scene==null)return;
        var mc=Minecraft.getInstance();
        var s=scene;
        if(mc.level!=s.level||mc.player==null||!mc.player.isAlive()){close();return;}
        if(mc.isPaused())return;
        if(s.finished){
            // Server has already sent the teleport; keep the cut black until the destination is drawable.
            if(s.fade<0&&(++s.waiting>60||!s.arrived||mc.player.position().distanceToSqr(s.stage)>64
                    && mc.level.hasChunkAt(mc.player.blockPosition()))) {
                mc.setCameraEntity(mc.player);s.fade=0;
            }
            if(s.fade>=0&&++s.fade>=14)close();
            return;
        }
        s.tick++;
        if(s.tick>=220){close();return;}
        if(!s.covered)s.view(s.tick);
        if(!s.returning){
            if(s.tick==11)s.cue(s.mentor,SoundEvents.PLAYER_ATTACK_SWEEP,.55F,.65F,ParticleTypes.CLOUD,10);
            if(s.tick==STRIKE)s.cue(s.stage.add(0,1.35,0),SoundEvents.PLAYER_ATTACK_STRONG,.85F,.58F,ParticleTypes.CRIT,5);
        }else {
            if(s.tick==15)s.cue(s.craneAt(s.tick),SoundEvents.PHANTOM_FLAP,.7F,.82F,ParticleTypes.CLOUD,5);
            if(s.tick==GRIP)s.cue(s.stage.add(0,1,0),SoundEvents.PHANTOM_FLAP,.78F,1.07F,ParticleTypes.CLOUD,9);
            if(s.tick==51||s.tick==65)s.cue(s.craneAt(s.tick),SoundEvents.PHANTOM_FLAP,1.0F,.62F,ParticleTypes.CLOUD,12);
        }
    }

    private void cue(Vec3 at,net.minecraft.sounds.SoundEvent sound,float volume,float pitch,
                     net.minecraft.core.particles.ParticleOptions particle,int count) {
        level.playLocalSound(at.x,at.y,at.z,sound,net.minecraft.sounds.SoundSource.PLAYERS,volume,pitch,false);
        for(int i=0;i<count;i++){
            double x=(level.random.nextDouble()-.5)*.65,z=(level.random.nextDouble()-.5)*.65;
            level.addParticle(particle,at.x+x,at.y+level.random.nextDouble()*.6,at.z+z,x*.13,.015,z*.13);
        }
    }

    @SubscribeEvent public static void renderWorld(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES||scene==null||scene.covered||scene.finished)return;
        var s=scene;
        float t=s.tick+e.getPartialTick();
        var eye=e.getCamera().getPosition();
        PoseStack ps=e.getPoseStack();
        if(s.returning) {
            var bird=s.craneAt(t);
            s.crane.pose(t);
            ps.pushPose();offset(ps,bird.subtract(eye));s.orientCrane(ps);
            s.crane.draw(ps,ACTORS,LevelRenderer.getLightColor(s.level,BlockPos.containing(s.stage)));
            ps.popPose();
            s.renderHero(ps,eye,s.heroReturn(t,bird),s.heroYaw,18*span(t,38,48)+28*span(t,48,68));
        } else {
            var mentor=s.masterAt(t);
            ps.pushPose();offset(ps,mentor.subtract(eye));
            ps.mulPose(Axis.YP.rotationDegrees(180-yaw(s.stage.subtract(mentor))));
            ps.scale(-1,-1,1);ps.translate(0,-1.501,0);
            s.master.draw(t,ps,ACTORS,LevelRenderer.getLightColor(s.level,BlockPos.containing(mentor)));
            ps.popPose();
            s.renderHero(ps,eye,s.heroBeforeFall(t),s.heroYaw+22*span(t,18,24),83*span(t,21,33));
        }
        ACTORS.endBatch();
    }
    private static void offset(PoseStack stack, Vec3 amount) { stack.translate(amount.x,amount.y,amount.z); }
    private void renderHero(PoseStack stack,Vec3 eye,Vec3 feet,float yaw,float roll) {
        hero.setPos(feet);
        hero.setYRot(yaw);hero.yRotO=yaw;hero.setYBodyRot(yaw);hero.yBodyRotO=yaw;hero.setYHeadRot(yaw);hero.yHeadRotO=yaw;
        hero.tickCount=tick;
        stack.pushPose();offset(stack,feet.subtract(eye));
        stack.mulPose(Axis.YP.rotationDegrees(-yaw));
        if(returning){
            stack.translate(0,1.34,0);
            stack.mulPose(Axis.XP.rotationDegrees(-roll));
            stack.translate(0,-1.34,0);
        }else stack.mulPose(Axis.XP.rotationDegrees(roll));
        stack.mulPose(Axis.YP.rotationDegrees(yaw));
        Minecraft.getInstance().getEntityRenderDispatcher().render(hero,0,0,0,yaw,0,stack,ACTORS,
                LevelRenderer.getLightColor(level,BlockPos.containing(stage)));
        stack.popPose();
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void overlay(RenderGuiEvent.Pre e) {
        if(scene==null)return;
        var s=scene;
        float t=s.tick+e.getPartialTick();
        float shade=s.fade<0?span(t,s.returning?94:28,s.returning?104:36):1-span(s.fade,0,14);
        if(!s.covered && shade>=.999f){
            s.covered=true;
            AcademyNetwork.action(s.token,"hermit_dark");
        }
        var gui=e.getGuiGraphics();
        int w=gui.guiWidth(),h=gui.guiHeight();
        e.setCanceled(true);
        gui.fill(0,0,w,Math.round(h*.08f),0xff06090b);
        gui.fill(0,Math.round(h*.92f),w,h,0xff06090b);
        if(shade>0)gui.fill(0,0,w,h,(Math.round(shade*255)<<24)|0x020407);
    }
    @SubscribeEvent public static void hide(RenderLivingEvent.Pre<?,?> e) {
        if(scene==null||scene.covered||scene.finished)return;
        var p=Minecraft.getInstance().player;
        if(e.getEntity()==p||(!scene.returning&&e.getEntity().getId()==scene.masterId))e.setCanceled(true);
    }
    @SubscribeEvent public static void names(RenderNameTagEvent e) { if(scene!=null&&e.getEntity()==scene.hero)e.setResult(Event.Result.DENY); }
    @SubscribeEvent public static void move(MovementInputUpdateEvent e) {
        if(scene==null)return;
        var i=e.getInput();i.forwardImpulse=i.leftImpulse=0;i.jumping=i.shiftKeyDown=false;
    }
    @SubscribeEvent public static void action(InputEvent.InteractionKeyMappingTriggered e) {
        if(scene!=null){e.setCanceled(true);e.setSwingHand(false);}
    }
    @SubscribeEvent public static void hand(RenderHandEvent e) { if(scene!=null)e.setCanceled(true); }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void angles(ViewportEvent.ComputeCameraAngles e) {
        if(scene==null||scene.fade>=0)return;
        e.setYaw(scene.camera.getYRot());e.setPitch(scene.camera.getXRot());
        e.setRoll(scene.returning?0:-7*span(scene.tick,21,34));
    }
}
