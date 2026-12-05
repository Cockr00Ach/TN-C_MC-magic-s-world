package com.tnc.tnc.mixin;

import com.tnc.tnc.warrior.forge.ForgeRangedCraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CrossbowItem.class)
abstract class ForgeRangedCrossbowMixin {
    @ModifyVariable(method = {"shootProjectile", "m_40894_"}, at = @At("STORE"), ordinal = 0, remap = false)
    private static Projectile tncForgeCrossbowShot(Projectile shot, Level level, LivingEntity user,
                                                   InteractionHand hand, ItemStack crossbow) {
        ForgeRangedCraft.record(shot, crossbow);
        return shot;
    }
}
