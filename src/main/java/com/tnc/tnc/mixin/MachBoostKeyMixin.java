package com.tnc.tnc.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.tnc.tnc.life.routes.RouteMechItem;
import com.tnc.tnc.life.routes.mech.MechClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="dev.local.elytraflightfx.client.MachBinds",remap=false)
public abstract class MachBoostKeyMixin {
    @Unique private static boolean tnc$boostWasDown;

    @Inject(method="pressed(I)Z",at=@At("HEAD"),cancellable=true,remap=false,require=1)
    private static void tnc$readMechBoost(int slot,CallbackInfoReturnable<Boolean> callback){
        if(slot!=1)return; // ProjecT MACH 1.1.9 uses slot 1 for BOOST.
        var mc=Minecraft.getInstance();
        if(mc.player==null||!(mc.player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RouteMechItem)){
            tnc$boostWasDown=false;
            return;
        }
        var key=MechClient.OVERDRIVE.getKey();
        long window=mc.getWindow().getWindow();
        boolean down=false;
        if(key.getValue()>=0&&mc.isWindowActive()){
            if(key.getType()==InputConstants.Type.KEYSYM)down=InputConstants.isKeyDown(window,key.getValue());
            else if(key.getType()==InputConstants.Type.MOUSE)down=GLFW.glfwGetMouseButton(window,key.getValue())==GLFW.GLFW_PRESS;
            else down=MechClient.OVERDRIVE.isDown();
        }
        boolean pressed=down&&!tnc$boostWasDown&&mc.screen==null;
        tnc$boostWasDown=down;
        callback.setReturnValue(pressed);
    }
}
