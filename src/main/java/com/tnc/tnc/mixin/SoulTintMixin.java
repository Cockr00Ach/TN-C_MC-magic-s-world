package com.tnc.tnc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(EntityRenderDispatcher.class)
public abstract class SoulTintMixin {
    @ModifyVariable(method={"render","m_114384_"},at=@At("HEAD"),argsOnly=true,ordinal=0,remap=false,require=1)
    private MultiBufferSource tnc$shadow(MultiBufferSource original,Entity entity,double x,double y,double z,
            float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        return entity instanceof LivingEntity living && com.tnc.tnc.dark.SoulPact.black(living)
            ?com.tnc.tnc.dark.client.SoulVisual.ink(original):original;
    }
}
