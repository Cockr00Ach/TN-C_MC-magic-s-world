package com.tnc.tnc.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tnc.tnc.client.lightning.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.spell_engine.entity.SpellProjectile;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.spell_engine.client.render.SpellProjectileRenderer",remap=false)
public abstract class StormMeteorMixin {
    @Inject(method={"m_7392_","render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
        at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private void tnc$meteor(Entity e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci) {
        if(!(e instanceof SpellProjectile projectile))return;
        var info=projectile.getSpellInfo();
        if(info==null || info.id()==null || !"tnc:cataclysm_thunder_orb".equals(info.id().toString()))return;
        var cam=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(e.getPosition(partial));
        StormWeave.orb(buffers.getBuffer(LightningRenderTypes.BOLT),pose.last().pose(),0,0,0,14.05f,
            LightningTheme.GOLD,1,e.tickCount+partial,cam.x,cam.y,cam.z);
        ci.cancel();
    }
}
