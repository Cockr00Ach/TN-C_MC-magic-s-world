package com.tnc.tnc.mixin;

import com.tnc.tnc.warrior.forge.ForgeRangedCraft;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BowItem.class)
abstract class ForgeRangedBowMixin {
    // Forge's customArrow hook can replace the original arrow before the shot leaves the bow.
    @ModifyVariable(method = {"releaseUsing", "m_5551_"}, at = @At("STORE"), ordinal = 0, remap = false)
    private AbstractArrow tncForgeBowShot(AbstractArrow arrow, ItemStack bow) {
        ForgeRangedCraft.record(arrow, bow);
        return arrow;
    }
}
