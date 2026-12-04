package com.tnc.tnc.sanctum.client;

import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

import static com.tnc.tnc.sanctum.SanctumTimings.*;
import static com.tnc.tnc.sanctum.client.SanctumPose.ease;

/** Both sides of the chest opening use the same aperture in sculpture coordinates. */
final class SanctumRupture {
    private static final float CENTER_Y = 30.6F;
    // Left and right lips have separate torn profiles. The points are shared by the shell cut and lining.
    private static final float[] HEIGHT={-7.7F,-6.8F,-5.9F,-4.2F,-3.3F,-1.8F,-.8F,.4F,1.6F,2.7F,3.35F,4.88F,6.04F,7.3F};
    private static final float[] LEFT={0,.16F,.31F,.52F,.42F,.71F,.87F,.76F,.94F,.64F,.82F,.43F,.23F,0};
    private static final float[] RIGHT={0,.28F,.23F,.49F,.61F,.52F,.82F,.91F,.71F,.84F,.47F,.58F,.29F,0};
    record Lip(float y,float left,float right){}
    static Lip[] profile(float spread,float split){
        var result=new Lip[HEIGHT.length];
        for(int i=0;i<result.length;i++){
            float height=HEIGHT[i];
            float wobble=.09F*height+.24F*(float)Math.sin(height*.82F)+.36F*split;
            result[i]=new Lip(CENTER_Y+height,wobble-LEFT[i]*spread,wobble+RIGHT[i]*spread);
        }
        return result;
    }
    private final Matrix4f inverse;
    private final Lip[] lips;
    private final float spread;

    private SanctumRupture(Matrix4f base,float spread,float split) {
        this.inverse = base.invert(new Matrix4f());
        this.spread=spread;
        this.lips=profile(spread,split);
    }

    SanctumMeshCut cut(String bone, boolean limb, Matrix4f transform) {
        if (!limb && !bone.equals("torso") && !bone.equals("girdle")
                && !bone.equals("skirts") && !bone.equals("pectorale")) return null;
        return SanctumMeshCut.aperture(inverse.mul(transform, new Matrix4f()), lips, spread, limb);
    }

    static void draw(SanctumMesh shell, SanctumMesh demon, MultiBufferSource buffers,
                     Matrix4f base, float t, float age, int light) {
        float frame = t * RUPTURE;
        float strain = ease(frame, 0, FINGERS);
        float split = ease(frame, ARM_OUT, SHELL_SPLIT);
        float opening = .045F + .65F * strain + 5.95F * ease(frame, FINGERS, ARM_OUT) + 1.5F * split;
        var aperture = new SanctumRupture(base, opening, split);
        if (shell != null) shell.draw(base, buffers, new SanctumPose("bleeding", "rupture", t, age, 0, false),
                null, light, null, null, aperture);
        SanctumRelics.rupture(buffers, base, split, opening, aperture.lips);
        if (demon == null || frame < FINGERS) return;

        // Cut only the section still inside the statue, allowing the emerging fingers to open around the rim.
        float emergence = ease(frame, FINGERS, ARM_OUT + 4);
        var arm = new Matrix4f(base).translate(.55F + 1.1F * split, 30.4F + 1.25F * split, .65F + 19.8F * emergence)
                .rotateY(.09F * (1 - emergence) - .24F * split).rotateZ(-.18F * split)
                .scale(.85F + .08F * emergence).translate(13.9F, -33.1F, -18.2F);
        demon.draw(arm, buffers, new SanctumPose("demon", "", t, age, 0, true),
                "forearm_-1", light, null, null, aperture);
    }
}
