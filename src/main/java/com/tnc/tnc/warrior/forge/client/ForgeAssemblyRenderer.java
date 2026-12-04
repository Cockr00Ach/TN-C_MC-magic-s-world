package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.forge.ForgeBilletSection;
import com.tnc.tnc.warrior.forge.ForgePattern;
import com.tnc.tnc.warrior.forge.ForgeSession;
import com.tnc.tnc.warrior.forge.WarriorForgeEntity;
import com.tnc.tnc.warrior.forge.client.ForgeGeometry.Point;
import net.minecraft.client.renderer.MultiBufferSource;

/** Dry-fit hardware on the face of the anvil. Local +X points from the tang to the blade tip. */
final class ForgeAssemblyRenderer {
    static final int SHOULDER_STATION = 2;  // 18% of the work, within the tang third.
    private static final int IRON = 0xff515856, BRONZE = 0xffaf8150, BRASS = 0xffcea563;
    private static final int LEATHER = 0xff503633, RED = 0xffa14437;
    private static final float AXIS_Y = .048f;
    private static final float[] Y = {-1, -.42f, .42f, 1, 1, .42f, -.42f, -1};
    private static final float[] Z = {-.42f, -1, -1, -.42f, .42f, 1, 1, .42f};

    private static float length(ForgePattern pattern) {
        return switch (pattern) {
            case JIAN -> .30f;
            case GUANDAO -> .72f;
            case SPEAR -> .90f;
            case MACE -> .38f;
        };
    }

    static void draw(WarriorForgeEntity be, PoseStack p, MultiBufferSource b, int light, float partial) {
        ForgeSession session = be.session;
        int localHold = ForgeClientClock.held(be);
        float held = localHold > 0 ? localHold + partial : 0;
        if (be.holding) {
            held = Math.max(held, be.holdTicks + ForgeClientClock.offset(be, partial));
        }
        float progress = held / ForgeSession.ASSEMBLY_IDEAL_TICKS;
        float seated = smooth(progress / .78f);
        float collar = smooth((progress - .54f) / .46f);
        ForgeBilletSection root = ForgeBilletSection.at(session, ForgeBilletSection.station(SHOULDER_STATION));
        p.pushPose();
        p.translate(root.ridge().x(), 0, (root.far().z() + root.near().z()) * .5f);
        // Keep the original steel coordinates through the complete aiming region. Only the hidden root
        // becomes a narrow tang. Its exposed end disappears into the grip as the socket closes.
        float tangStart = (float) session.pattern.workStart(session.profileStep()) - root.ridge().x();
        bar(p, b, light, tangStart, .008f, .012f, .014f, .021f, .023f, IRON);
        float aligning = 1 - smooth(progress / .40f);
        p.translate(-.065f * (1 - seated), 0, .050f * aligning);
        p.mulPose(Axis.YP.rotationDegrees(16 * aligning));
        p.scale(.68f, 1, 1);
        float rear = -length(session.pattern);
        float ferrule = -.045f * (1 - collar);
        switch (session.pattern) {
            case JIAN -> {
                bar(p,b,light,rear+.006f,0,.033f,.041f,.038f,.044f,0xff783e32);
                for (int i = 1; i <= 3; i++) band(p,b,light,rear+i*.057f,.014f,.039f,.047f,LEATHER);
                bar(p,b,light,rear,rear+.038f,.042f,.061f,.037f,.047f,BRONZE);
                bar(p,b,light,ferrule-.036f,ferrule+.008f,.038f,.055f,.046f,.105f,BRASS);
            }
            case GUANDAO -> {
                bar(p,b,light,rear+.006f,0,.031f,.031f,.043f,.045f,0xff885634);
                band(p,b,light,rear,.068f,.044f,.041f,IRON);
                bar(p,b,light,ferrule-.153f,ferrule+.007f,.041f,.046f,.047f,.067f,IRON);
                band(p,b,light,ferrule-.128f,.022f,.046f,.055f,BRONZE);
                band(p,b,light,ferrule-.043f,.024f,.048f,.066f,BRASS);
            }
            case SPEAR -> {
                bar(p,b,light,rear+.006f,0,.023f,.024f,.032f,.032f,0xffbe915b);
                band(p,b,light,rear,.042f,.032f,.033f,IRON);
                bar(p,b,light,ferrule-.087f,ferrule+.012f,.035f,.038f,.042f,.049f,IRON);
                band(p,b,light,ferrule-.085f,.032f,.042f,.043f,RED);
                // Two short folds of red binding lie back along the shaft, clear of the blade.
                streamer(p,b,light,ferrule-.078f,-1);
                streamer(p,b,light,ferrule-.078f,1);
            }
            case MACE -> {
                bar(p,b,light,rear+.006f,0,.040f,.048f,.042f,.050f,LEATHER);
                for (int i = 1; i <= 3; i++) band(p,b,light,rear+.041f+i*.056f,.023f,.045f,.055f,IRON);
                bar(p,b,light,rear,rear+.066f,.048f,.073f,.041f,.051f,BRONZE);
                bar(p,b,light,ferrule-.048f,ferrule+.007f,.044f,.060f,.048f,.084f,IRON);
                band(p,b,light,ferrule-.019f,.016f,.048f,.082f,BRASS);
            }
        }
        p.popPose();
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static void streamer(PoseStack p, MultiBufferSource b, int light, float x, int side) {
        float tip = x - (side > 0 ? .155f : .12f);
        ForgeGeometry.face(p,b,light,side > 0 ? RED : 0xff832e2a,
                new Point(x,.056f,side*.028f), new Point(x-.020f,.054f,side*.038f),
                new Point(tip,.012f,side*.067f), new Point(tip+.021f,.017f,side*.049f));
    }

    private static void band(PoseStack p, MultiBufferSource b, int light, float start, float width,
                             float y, float z, int color) {
        bar(p,b,light,start,start+width,y,z,y,z,color);
    }

    /** One flat-shaded eight-sided shaft, collar or pommel, with a flat underside. */
    private static void bar(PoseStack p, MultiBufferSource b, int light, float x, float end,
                            float y1, float z1, float y2, float z2, int color) {
        Point left = new Point(x, AXIS_Y, 0), right = new Point(end, AXIS_Y, 0);
        Point a = new Point(x, AXIS_Y + Y[0]*y1, Z[0]*z1);
        Point c = new Point(end, AXIS_Y + Y[0]*y2, Z[0]*z2);
        for (int i = 1; i <= 8; i++) {
            int j = i % 8;
            Point next = new Point(x, AXIS_Y + Y[j]*y1, Z[j]*z1);
            Point nextEnd = new Point(end, AXIS_Y + Y[j]*y2, Z[j]*z2);
            ForgeGeometry.face(p,b,light,color,a,next,nextEnd,c);
            ForgeGeometry.triangle(p,b,light,color,color,color,left,next,a);
            ForgeGeometry.triangle(p,b,light,color,color,color,right,c,nextEnd);
            a = next;
            c = nextEnd;
        }
    }

    private ForgeAssemblyRenderer() {}
}
