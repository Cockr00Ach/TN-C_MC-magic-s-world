package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;

/** The free spells reuse the original wind stone's ground sigil and flight rig. */
public final class FreeWindStoneShapes {
    public static void seal(PoseStack pose, MultiBufferSource buffers, double radius, double age, float alpha) {
        WindSolidModels.seal(radius, age, alpha, pose, buffers);
    }

    public static void flight(PoseStack pose, MultiBufferSource buffers, double age, float envelope) {
        if (envelope > .005f) WindSolidModels.flight(3, age, envelope, pose, buffers);
    }

    private FreeWindStoneShapes() {}
}
