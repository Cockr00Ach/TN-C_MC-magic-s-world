package com.tnc.tnc.mixin;

import com.tnc.tnc.life.routes.RouteMechItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="dev.local.elytraflightfx.item.MachDriveItem",remap=false)
public abstract class MachDriveCompatibilityMixin {
    @Inject(method="wornStack",at=@At("HEAD"),cancellable=true,remap=false,require=1)
    private static void tnc$recognizeMechChest(Player player,CallbackInfoReturnable<ItemStack> callback){
        if(player==null)return;
        var chest=player.getItemBySlot(EquipmentSlot.CHEST);
        if(chest.getItem() instanceof RouteMechItem)callback.setReturnValue(chest);
    }
}
