package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.forge.ForgeBilletSection;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import com.tnc.tnc.warrior.forge.WarriorForgeEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

final class ForgePressRenderer {
    private static final float SCALE = .90f;
    private static float smooth(float t) {
        t = Math.max(0, Math.min(1,t));
        return t*t*(3-2*t);
    }
    static void draw(WarriorForgeEntity be, PoseStack p, MultiBufferSource b, int light, double time) {
        float age = (float)(time - be.assemblyShowAt);
        boolean presenting = be.work.isEmpty() && !be.assemblyDisplay.isEmpty() && be.assemblyForm != null
                && age >= 0 && age < WarriorForgeEntity.ASSEMBLY_SHOW_TICKS;
        ItemStack grip = be.work;
        if (presenting) {
            grip = switch (be.assemblyForm.pattern) {
                case JIAN -> WarriorForgeContent.SWORD_GRIP.getDefaultInstance();
                case MACE -> WarriorForgeContent.MACE_GRIP.getDefaultInstance();
                default -> WarriorForgeContent.LONG_GRIP.getDefaultInstance();
            };
        }
        if (grip.isEmpty()) return;
        float closure = presenting ? smooth((age - 5)/4) * (1 - smooth((age - 13)/6)) : 0;
        // Sliding iron liners nest inside the wooden jaws.
        float tip = .400f + .023f * closure;
        ForgeGeometry.box(p,b,light,.373f,.797f,.397f,tip-.373f,.10f,.206f,0xff5e6468);
        ForgeGeometry.box(p,b,light,1-tip,.797f,.397f,tip-.373f,.10f,.206f,0xff5e6468);
        if (!presenting || age < 14) {
            p.pushPose();
            // The pommel starts at model Y=0 and sits on the platen at block Y=12/16.
            p.translate(.5, .75 + SCALE/2, .5);
            p.scale(SCALE,SCALE,SCALE);
            Minecraft.getInstance().getItemRenderer().renderStatic(grip,ItemDisplayContext.NONE,light,
                    OverlayTexture.NO_OVERLAY,p,b,be.getLevel(),0);
            p.popPose();
            if (!presenting) return;
            float socketPixels = grip.is(WarriorForgeContent.SWORD_GRIP) ? 13.5f :
                    grip.is(WarriorForgeContent.MACE_GRIP) ? 12.75f : 16;
            var shoulder = ForgeBilletSection.at(be.assemblyForm, .18f).ridge();
            p.pushPose();
            p.translate(.5,.75 + socketPixels*SCALE/16 + .36*(1-smooth(age/8)),.5);
            p.mulPose(Axis.YP.rotationDegrees(90));
            p.mulPose(Axis.ZP.rotationDegrees(90));
            p.translate(-shoulder.x(),-shoulder.y(),-shoulder.z());
            WarriorForgeRenderer.piece(be.assemblyForm,p,b,0,0,light,0);
            p.popPose();
        } else {
            p.pushPose();
            p.translate(.5, 1.38 + .21*smooth((age-14)/8), .5);
            p.mulPose(Axis.YP.rotationDegrees(-12 + 38*smooth((age-14)/28)));
            p.scale(.94f,.94f,.94f);
            var renderer = Minecraft.getInstance().getItemRenderer();
            var model = renderer.getModel(be.assemblyDisplay, be.getLevel(), null, 0);
            // Use the item's authored presentation angle. Keep a world context for mods with flat GUI icons.
            model.getTransforms().getTransform(ItemDisplayContext.GUI).apply(false,p);
            renderer.render(be.assemblyDisplay,ItemDisplayContext.NONE,false,p,b,light,OverlayTexture.NO_OVERLAY,model);
            p.popPose();
        }
    }
}
