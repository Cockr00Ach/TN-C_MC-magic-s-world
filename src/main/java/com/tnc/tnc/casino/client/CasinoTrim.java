package com.tnc.tnc.casino.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.casino.machine.TNMachineEntity;
import org.joml.Vector3f;
import static com.tnc.tnc.casino.client.CasinoPalette.*;
import static com.tnc.tnc.casino.client.TNCasinoGeometry.box;

/** Inlaid panels, enamel lights and hardware in local furniture coordinates. */
final class CasinoTrim {
    private static final int GOLD = 0xEDBB65, RUBY = 0xB93249, JADE = 0x248970;
    private static final int FULL = 0xF000F0;
    private CasinoTrim() {}

    static int bulb(TNMachineEntity m, float elapsed, int i) {
        if (m.spinning()) return Math.floorMod((int)(elapsed/2)-i, 5) < 2 ? 0xFFF3AB : 0x854328;
        if (m.stake() > 0) return JADE;
        if (m.phase() == TNMachineEntity.Phase.RESULT && m.lastPayout() > 0)
            return ((int)(elapsed/5)+i)%2 == 0 ? 0xFFEB94 : 0xFF8A43;
        return i%2 == 0 ? 0xF9BE65 : 0xB47841;
    }

    static void jewel(PoseStack p, VertexConsumer b, float x, float y, float z, float r, int color, int l) {
        p.pushPose();
        p.translate(x,y,z);
        p.mulPose(Axis.ZP.rotationDegrees(45));
        box(p,b,-r,-r,-.012F,r,r,0,GOLD,l);
        float s = r*.69F;
        box(p,b,-s,-s,-.021F,s,s,-.012F,color,l);
        p.popPose();
    }

    static void cabinet(PoseStack p, VertexConsumer b, TNMachineEntity m, float elapsed, int l) {
        // Stepped crown with an illuminated scalloped marquee.
        box(p,b,.075F,1.91F,.075F,.925F,1.973F,.925F,WOOD_DARK,l);
        box(p,b,.13F,1.973F,.13F,.87F,1.989F,.87F,CARD_BACK,l);
        box(p,b,.17F,1.989F,.17F,.83F,1.998F,.83F,WOOD_TOP,l);
        box(p,b,.08F,1.735F,.012F,.92F,1.817F,.057F,BRASS_DARK,l);
        box(p,b,.097F,1.746F,.006F,.903F,1.806F,.012F,WELL,l);
        for(int i=0;i<11;i++) {
            float x=.15F+i*.07F;
            box(p,b,x-.019F,1.757F,0,x+.019F,1.795F,.006F,bulb(m,elapsed,i),FULL);
        }
        // Side relief and fluted brass pilasters.
        for(int side=0;side<2;side++) {
            p.pushPose();
            p.translate(side==0?.06F:.94F,0,.5F);
            p.mulPose(Axis.YP.rotationDegrees(side==0?90:-90));
            box(p,b,-.35F,.16F,-.013F,.35F,1.18F,0,WOOD_DARK,l);
            box(p,b,-.316F,.19F,-.02F,.316F,1.15F,-.013F,BRASS_DARK,l);
            box(p,b,-.30F,.21F,-.028F,.30F,1.13F,-.02F,CARD_BACK,l);
            for(int i=-2;i<=2;i++) {
                float x=i*.096F, inset=Math.abs(i)*.08F;
                box(p,b,x-.012F,.29F+inset,-.033F,x+.012F,1.05F-inset,-.028F,GOLD,l);
            }
            jewel(p,b,0,.67F,-.034F,.155F,JADE,l);
            p.popPose();
            float x=side==0?.109F:.891F;
            box(p,b,x-.029F,.105F,.029F,x+.029F,1.71F,.059F,BRASS_DARK,l);
            box(p,b,x-.009F,.105F,.023F,x+.009F,1.71F,.029F,GOLD,l);
        }
        // Lower medallion and projecting payout lip.
        jewel(p,b,.5F,.689F,.032F,.126F,JADE,l);
        jewel(p,b,.5F,.689F,.010F,.059F,RUBY,l);
        box(p,b,.24F,.125F,.002F,.76F,.167F,.059F,BRASS_DARK,l);
        box(p,b,.24F,.166F,0,.76F,.185F,.017F,GOLD,l);
        for(float x:new float[]{.24F,.726F}) box(p,b,x,.167F,.01F,x+.034F,.34F,.05F,WOOD_TOP,l);
    }

    // One enamel emblem per pair of drum facets. The two halves meet at the symbol's centre.
    private static final int[][] SYMBOLS = {
        {4,14,31,14,4}, {10,31,31,14,4}, {17,21,31,31,14},
        {14,14,31,4,14}, {4,31,14,31,17}, {31,1,2,4,4}
    };

    static void drum(PoseStack p, VertexConsumer b, float degrees, float radius, int l) {
        for(int index=0;index<6;index++) {
            float angle = index*60+15-degrees;
            if (Math.cos(Math.toRadians(angle)) < -.35) continue;
            p.pushPose();
            p.mulPose(Axis.YP.rotationDegrees(angle));
            p.translate(0,0,-radius-.012F);
            p.mulPose(Axis.ZP.rotationDegrees(-90));
            for(int row=0;row<5;row++) {
                int mask=SYMBOLS[index][row];
                for(int col=0;col<5;) {
                    if ((mask & (1<<col))==0) { col++; continue; }
                    int start=col++;
                    while(col<5 && (mask & (1<<col))!=0) col++;
                    float y=(2-row)*.019F;
                    box(p,b,(start-2.5F)*.019F,y-.0095F,-.003F,(col-2.5F)*.019F,y+.0095F,0,
                            index==5?0x541927:CARD_FACE,l);
                }
            }
            p.popPose();
        }
    }

    static void wheel(PoseStack p, VertexConsumer b, TNMachineEntity m, float elapsed, int l) {
        for(float x:new float[]{.43F,2.57F}) {
            box(p,b,x-.24F,.19F,.53F,x+.24F,.29F,1.18F,WOOD,l);
            box(p,b,x-.2F,.29F,.57F,x+.2F,.33F,1.14F,GOLD,l);
            box(p,b,x-.13F,.33F,.79F,x+.13F,1.48F,1.07F,CARD_BACK,l);
            box(p,b,x-.04F,.33F,.765F,x+.04F,1.48F,.79F,BRASS,l);
        }
        box(p,b,.98F,.185F,.19F,2.02F,.25F,.62F,WOOD_DARK,l);
        p.pushPose();
        p.translate(1.5F,2.03F,.64F);
        for(int i=0;i<24;i++) {
            p.pushPose();
            p.mulPose(Axis.ZP.rotationDegrees(i*15));
            box(p,b,-.047F,1.335F,-.088F,.047F,1.426F,-.072F,BRASS_DARK,l);
            box(p,b,-.032F,1.35F,-.11F,.032F,1.414F,-.088F,bulb(m,elapsed,i),FULL);
            p.popPose();
        }
        jewel(p,b,0,0,-.176F,.098F,JADE,l);
        p.popPose();
    }

    static void dice(PoseStack p, VertexConsumer b, int l) {
        // Recessed throwing area with raised bumpers and two leather cups.
        box(p,b,2.04F,.81F,1.235F,5.48F,.815F,3.085F,0x103A35,l);
        for(float x:new float[]{1.94F,5.48F}) {
            box(p,b,x,.81F,1.19F,x+.10F,.91F,3.085F,WOOD_TOP,l);
            box(p,b,x+.02F,.91F,1.19F,x+.08F,.924F,3.085F,BRASS,l);
        }
        box(p,b,2.04F,.81F,1.19F,5.48F,.91F,1.235F,CARD_BACK,l);
        for(float x:new float[]{1.09F,6.53F}) {
            var c = new Vector3f(x,1.04F,2.1F);
            TNCasinoGeometry.cylinder(p,b,c,.245F,.46F,.055F,16,0,CARD_BACK,l,null);
            for(float y:new float[]{.85F,1.24F})
                TNCasinoGeometry.cylinder(p,b,new Vector3f(x,y,2.1F),.25F,.056F,.075F,16,0,GOLD,l,null);
            TNCasinoGeometry.cylinder(p,b,new Vector3f(x,1.043F,2.1F),.253F,.105F,.06F,16,0,WOOD_DARK,l,null);
            CasinoFurniture.oval(p,b,x,2.1F,.22F,.22F,.812F,.82F,WELL,l);
        }
    }
}
