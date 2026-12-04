package com.tnc.tnc.mixin;

import com.tnc.tnc.warrior.forge.ForgeRangedCraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownTrident.class)
abstract class ForgeRangedTridentMixin {
    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN"), remap = false)
    private void tncForgeThrownTrident(Level level, LivingEntity owner, ItemStack trident, CallbackInfo ci) {
        ForgeRangedCraft.record((ThrownTrident)(Object)this, trident);
    }
}
