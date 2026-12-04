package com.tnc.tnc.dungeon.mirror.client;

import com.tnc.tnc.dungeon.DungeonRealm;
import com.tnc.tnc.dungeon.mirror.MirrorShot;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A participant's local camera. The server's player position and view are left intact. */
@Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT)
public final class MirrorScene {
    private static MirrorShot shot;
    private static ClientLevel level;
    private static ArmorStand camera;
    private static CameraType previous;
    private static int age;

    private MirrorScene() {}

    public static boolean active() { return camera != null; }

    public static void receive(CompoundTag tag) {
        var mc=Minecraft.getInstance();
        if (mc.player==null || mc.level==null || !DungeonRealm.inside(mc.level)
                || !mc.player.isAlive() || mc.player.isSpectator()
                || (mc.getCameraEntity()!=mc.player && mc.getCameraEntity()!=camera)) return;
        close();
        shot=MirrorShot.read(tag);
        age=0;
        level=mc.level;
        var start=shot.frame(0,aspect(mc)).eye();
        camera=new ArmorStand(level,start.x,start.y,start.z);
        camera.setInvisible(true);
        previous=mc.options.getCameraType();
        if (!move(mc,0,true)) {close();return;}
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(camera);
    }

    private static double aspect(Minecraft mc) {
        return (double) mc.getWindow().getWidth()/Math.max(1,mc.getWindow().getHeight());
    }

    private static boolean move(Minecraft mc,double progress,boolean initial) {
        var frame=shot.frame(progress,aspect(mc));
        var focus=frame.focus();
        if (!level.hasChunkAt(BlockPos.containing(focus))) return false;
        var eye=visibleEye(mc,focus,frame.eye());
        if ((eye==null || eye.distanceToSqr(focus)<2.2*2.2) && shot.cue()==MirrorShot.Cue.MAGIC_FALL) {
            var offset=frame.eye().subtract(focus);
            for (float rotation : new float[]{Mth.HALF_PI,-Mth.HALF_PI,Mth.PI}) {
                var alternate=visibleEye(mc,focus,focus.add(offset.yRot(rotation)));
                if (alternate!=null && (eye==null || alternate.distanceToSqr(focus)>eye.distanceToSqr(focus))) eye=alternate;
            }
        }
        if (eye==null || eye.distanceToSqr(focus)<.75*.75) return false;

        var look=focus.subtract(eye);
        float yaw=(float)Math.toDegrees(Math.atan2(-look.x,look.z));
        float pitch=(float)-Math.toDegrees(Math.atan2(look.y,look.horizontalDistance()));
        camera.xo=camera.getX();camera.yo=camera.getY();camera.zo=camera.getZ();
        camera.yRotO=camera.getYRot();camera.xRotO=camera.getXRot();
        camera.setPos(eye.x,eye.y-camera.getEyeHeight(),eye.z);
        camera.setYRot(initial?yaw:camera.yRotO+Mth.wrapDegrees(yaw-camera.yRotO));
        camera.setXRot(pitch);
        if (initial) {
            camera.xo=camera.getX();camera.yo=camera.getY();camera.zo=camera.getZ();
            camera.yRotO=yaw;camera.xRotO=pitch;
        }
        return true;
    }

    private static Vec3 visibleEye(Minecraft mc,Vec3 focus,Vec3 eye) {
        if (!level.hasChunkAt(BlockPos.containing(eye))) return null;
        var clip=level.clip(new ClipContext(focus,eye,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        return clip.getType()==HitResult.Type.MISS ? eye : clip.getLocation().lerp(focus,.09);
    }

    private static void close() {
        if (!active()) return;
        var mc=Minecraft.getInstance();
        if (mc.getCameraEntity()==camera) mc.setCameraEntity(mc.player);
        if (previous!=null) mc.options.setCameraType(previous);
        camera=null;
        level=null;
        previous=null;
        shot=null;
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (!active() || event.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        if (mc.level!=level || mc.player==null || !mc.player.isAlive() || mc.player.isSpectator()
                || mc.getCameraEntity()!=camera || mc.player.distanceToSqr(shot.center())>45*45) {
            close();
            return;
        }
        if (!mc.isPaused() && (++age>=shot.cue().ticks || !move(mc,age/(double)shot.cue().ticks,false))) close();
    }

    @SubscribeEvent public static void input(MovementInputUpdateEvent event) {
        if (!active()) return;
        event.getInput().forwardImpulse=0;
        event.getInput().leftImpulse=0;
        event.getInput().jumping=false;
        event.getInput().shiftKeyDown=false;
    }

    @SubscribeEvent public static void action(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active()) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent public static void player(RenderPlayerEvent.Pre event) {
        if (active() && !(event.getEntity() instanceof EchoPlayer)
                && event.getEntity().distanceToSqr(shot.center())<33*33) event.setCanceled(true);
    }

    @SubscribeEvent public static void hand(RenderHandEvent event) {if (active()) event.setCanceled(true);}
    @SubscribeEvent public static void overlays(RenderGuiOverlayEvent.Pre event) {if (active()) event.setCanceled(true);}
    @SubscribeEvent public static void fov(ViewportEvent.ComputeFov event) {if (active()) event.setFOV(52);}
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {close();}
    @SubscribeEvent public static void clone(ClientPlayerNetworkEvent.Clone event) {close();}

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void angles(ViewportEvent.ComputeCameraAngles event) {
        if (!active() || Minecraft.getInstance().getCameraEntity()!=camera) return;
        float partial=(float)event.getPartialTick();
        event.setYaw(Mth.rotLerp(partial,camera.yRotO,camera.getYRot()));
        event.setPitch(Mth.lerp(partial,camera.xRotO,camera.getXRot()));
        event.setRoll(0);
    }

    @SubscribeEvent public static void matte(RenderGuiEvent.Post event) {
        if (!active()) return;
        var graphics=event.getGuiGraphics();
        int w=graphics.guiWidth(),h=graphics.guiHeight();
        int bar=(int)(h*.055);
        graphics.fill(0,0,w,bar,0xff07090e);
        graphics.fill(0,h-bar,w,h,0xff07090e);
    }
}
