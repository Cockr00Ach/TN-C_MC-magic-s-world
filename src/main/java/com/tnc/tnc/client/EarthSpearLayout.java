package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

/** Places the positive-Z tip of the baked spear on the impact point. */
final class EarthSpearLayout {
    private EarthSpearLayout() {}

    static void applyStonelancer(PoseStack pose, float width, float length) {
        apply(pose, width, length, 0, 32);
    }

    static void apply(PoseStack pose, float width, float length) {
        apply(pose, width * .45F, length, -.05F, 15.45F);
    }

    private static void apply(PoseStack pose, float width, float length, float base, float tip) {
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.scale(width, width, length * 16 / (tip - base));
        pose.translate(-.5, -.5, -tip / 16);
    }
}
