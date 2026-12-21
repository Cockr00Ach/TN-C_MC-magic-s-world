package com.tnc.tnc.mount.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tnc.tnc.mixin.MountChargeAccessor;
import com.tnc.tnc.mount.LandMount;
import com.tnc.tnc.mount.RiderControls;
import com.tnc.tnc.mount.VoyageInput;
import com.tnc.tnc.mount.VoyageMount;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid="tnc", value=Dist.CLIENT)
public final class VoyageKeys {
    private static final KeyMapping DOWN=new KeyMapping("key.tnc.voyage_down",GLFW.GLFW_KEY_DOWN,"key.categories.tnc_voyage");
    private static final KeyMapping ABILITY=new KeyMapping("key.tnc.voyage_ability",GLFW.GLFW_KEY_UP,"key.categories.tnc_voyage");
    private static int prior=-1;
    private static LandMount vehicle;
    private static float lastYaw, lastPitch, previousTurn, nextTurn, appliedTurn;

    @Mod.EventBusSubscriber(modid="tnc",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Keys {
        @SubscribeEvent public static void register(RegisterKeyMappingsEvent event){
            event.register(DOWN);event.register(ABILITY);
        }
    }

    private static boolean pressed(KeyMapping key, long window) {
        var binding = key.getKey();
        if (binding.getValue() < 0 || !key.getKeyModifier().isActive(key.getKeyConflictContext())) return false;
        if (binding.getType() == InputConstants.Type.KEYSYM)
            return InputConstants.isKeyDown(window, binding.getValue());
        if (binding.getType() == InputConstants.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window,binding.getValue()) == GLFW.GLFW_PRESS;
        return key.isDown();
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        boolean tapped = false;
        while (ABILITY.consumeClick()) tapped = true;
        if (player == null || !player.isAlive() || !(player.getVehicle() instanceof LandMount mount)
                || !mount.isAlive() || mount.getControllingPassenger() != player) {
            vehicle = null;
            return;
        }
        boolean voyage = mount instanceof VoyageMount;
        if (vehicle != mount) {
            vehicle = mount;
            prior = -1;
            previousTurn = nextTurn = appliedTurn = 0;
        }
        if (!voyage && (Object)player instanceof MountChargeAccessor charge
                && RiderControls.holdJump(charge.tnc$getChargeTicks(), player.input.jumping)) {
            // Vanilla reads this same field for the HUD and both sides of the release packet.
            charge.tnc$setCharge(1);
        }
        var o = mc.options;
        boolean active = mc.screen == null && mc.isWindowActive() && mc.getCameraEntity() == player;
        int mask = 0;
        if (active) {
            long window = mc.getWindow().getWindow();
            if (voyage) {
                if (pressed(o.keyUp, window)) mask |= 1;
                if (pressed(o.keyDown, window)) mask |= 2;
                if (pressed(o.keyLeft, window)) mask |= 4;
                if (pressed(o.keyRight, window)) mask |= 8;
                if (pressed(o.keyJump, window)) mask |= 16;
            }
            if (pressed(DOWN, window)) mask |= 32;
            if (pressed(ABILITY, window) || tapped) mask |= 64;
        }
        float yaw = 0, pitch = 0;
        if (mount instanceof VoyageMount journey) {
            previousTurn = nextTurn;
            nextTurn = journey.followTurn();
            if (!active) previousTurn = appliedTurn = nextTurn;
            // Third-person movement mods can rotate the rider independently of the view.
            var camera = mc.gameRenderer.getMainCamera();
            var type = o.getCameraType();
            boolean detached = !type.isFirstPerson() && camera.getEntity() == player;
            boolean mirrored = detached && type.isMirrored();
            float view = detached ? camera.getYRot() + (mirrored ? 180 : 0) : player.getYRot();
            pitch = detached ? camera.getXRot() * (mirrored ? -1 : 1) : player.getXRot();
            pitch = Mth.clamp(pitch, -90, 90);
            yaw = RiderControls.steeringYaw(view, appliedTurn);
        }
        boolean changed = Math.abs(RiderControls.wrap(yaw-lastYaw)) > .2f || Math.abs(pitch-lastPitch) > .2f;
        if (mask != prior || changed || (voyage || mask != 0) && player.tickCount % 3 == 0) {
            prior = mask;
            lastYaw = yaw;
            lastPitch = pitch;
            VoyageInput.send(mount.getId(), mask, yaw, pitch);
        }
    }

    @SubscribeEvent public static void follow(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(vehicle instanceof VoyageMount)
                || !vehicle.species().equals("surf_dolphin")) return;
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.getVehicle() != vehicle || !player.isAlive() || !vehicle.isAlive()
                || mc.isPaused() || mc.screen != null || !mc.isWindowActive() || mc.getCameraEntity() != player) return;
        float angle = Mth.rotLerp(event.renderTickTime, previousTurn, nextTurn);
        float delta = RiderControls.wrap(angle-appliedTurn);
        // Same turn path as mouse input, including independent third-person camera handlers.
        if (Math.abs(delta) > .0001f) player.turn(delta / .15, 0);
        appliedTurn = angle;
    }

    private VoyageKeys(){}
}
