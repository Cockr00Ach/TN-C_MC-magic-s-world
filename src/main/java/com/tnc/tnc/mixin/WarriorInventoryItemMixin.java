package com.tnc.tnc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.warrior.client.WarriorInventoryIcons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
abstract class WarriorInventoryItemMixin {
    @ModifyVariable(method = {
        "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V",
        "m_115143_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 1, allow = 1)
    private BakedModel tncArsenalIcons$forGuiRenderer(BakedModel original, ItemStack stack,
            ItemDisplayContext context, boolean leftHanded, PoseStack poses, MultiBufferSource buffers,
            int light, int overlay, BakedModel input) {
        if (context != ItemDisplayContext.GUI) return original;
        Minecraft client = Minecraft.getInstance();
        return WarriorInventoryIcons.forStack(original, stack, client.level, client.player, 0, true);
    }
}
