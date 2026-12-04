package com.tnc.tnc.mixin;

import com.tnc.tnc.warrior.client.WarriorInventoryIcons;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphics.class)
abstract class WarriorInventoryGuiMixin {
    @ModifyVariable(method = {
        "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
        "m_280405_(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V"
    }, at = @At("STORE"), ordinal = 0, remap = false, require = 1, allow = 1)
    private BakedModel tncArsenalIcons$forSlot(BakedModel original, LivingEntity entity, Level level,
            ItemStack stack, int x, int y, int seed, int offset) {
        return WarriorInventoryIcons.forStack(original, stack, level, entity, seed, false);
    }
}
