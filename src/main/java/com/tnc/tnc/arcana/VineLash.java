// Adapted from Better Whips 3.2.2 (c) 2026 bhsyx, MIT. See META-INF/BetterWhips-LICENSE.txt.
package com.tnc.tnc.arcana;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;

/** Better Whips leather precision stroke, shared by the server and the renderer.
 * Only input is intent. No client-supplied contact, target, or damage. */
public class VineLash {
    public static final int PERIOD=12, REST=26;
    public final Vec3[] points=new Vec3[57], prev=new Vec3[57];
    private final Vec3[] previous=new Vec3[57];
    private final Vec3[][] trace=new Vec3[25][57];
    private int steps;
    private final double[] lengthLambda=new double[56],bendLambda=new double[55];
    private final TrainerStylePrecisionGuide.State trainerStylePrecision = new TrainerStylePrecisionGuide.State(57);
    private double substepSeconds=.00625,substepSecondsSqr=substepSeconds*substepSeconds;
    private double substepVelocityRetention,surfaceTangentRetention,precisionSwingSign;
    private Vec3 attackDirection, driveOffset, syncedHandleAxis;
    private boolean carry;
    public int age;
    public boolean red;
    final Set<UUID> hit=new HashSet<>();
    public void start(boolean rage){
        age=0;red=rage;hit.clear();
    }
    public void advance(Player player){
        var level=player.level();
        var arm=player.getMainArm();
        if(player.isUsingItem()&&player.getUsedItemHand()==net.minecraft.world.InteractionHand.OFF_HAND)arm=arm.getOpposite();
        var root=restHandAnchor(player,arm);
        if(points[0]==null || points[0].distanceToSqr(root)>9){
            initialize(root,player);
            attackDirection=aimDirection(player);
            driveOffset=Vec3.ZERO;
        }
        if(age==0){
            attackDirection=aimDirection(player);
            var momentum=WhipMomentumContinuity.analyze(points,previous,substepSeconds,attackDirection,arm);
            carry=momentum.active();
            precisionSwingSign=momentum.swingSign();
            driveOffset=points[0].subtract(precisionHandAnchor(player,arm,attackDirection,0,precisionSwingSign));
        }
        System.arraycopy(points,0,prev,0,57);
        System.arraycopy(points,0,trace[0],0,57);
        if(age>0&&age<7)attackDirection=attackDirection.lerp(aimDirection(player),.42).normalize();
        boolean driven=age<7,stroke=age>=3&&driven;
        double from=progress(age),to=progress(age+1);
        syncedHandleAxis=player.getLookAngle().add(0,age<3?.7:-.25,0).normalize();
        var cache=new WhipBlockCollision.TickCache();
        depenetrateFromBlocks(level,points,previous,cache);
        steps=chooseAdaptiveSubsteps(false,false,driven);
        configureAdaptiveTimestep(steps);
        for(int k=1;k<=steps;k++){
            double alpha=(double)k/steps, phase=Mth.lerp(alpha,from,to);
            Vec3 anchor=driven?precisionHandAnchor(player,arm,attackDirection,phase,precisionSwingSign).add(driveOffset):prev[0].lerp(root,alpha);
            predict(anchor);
            if(stroke)applyPrecisionGuidance(player,anchor,phase,carry);
            var env=WhipBlockCollision.buildBroadphase(level,trace[k-1],points,SEGMENT_COLLIDER_RADIUS,1,cache);
            Arrays.fill(lengthLambda,0);Arrays.fill(bendLambda,0);
            for(int pass=0;pass<5;pass++){
                points[0]=anchor;
                for(int i=0;i<56;i++)solveDistance(i,i+1,REST_LENGTHS[i],3e-8,lengthLambda,i,false);
                if(!stroke){enforceHandleAxis(anchor);enforceHandleBendZone();enforceHandleContinuity();}
                enforceAntiFold();
                enforceMaximumStretch();
                if(pass==1)solveBlockCapsuleContacts(env,trace[k-1],1,false);
            }
            points[0]=anchor;
            solveSelfCollision();
            solveBlockCapsuleContacts(env,trace[k-1],1,true);
            System.arraycopy(points,0,trace[k],0,57);
        }
        age++;
    }
    private static double progress(int tick){return tick<=3?tick*.1:Math.min(1,.3+.7*(tick-3)/4);}
    public Vec3 sample(int i,float partial){
        double t=Mth.clamp(partial,0,1)*steps;
        int k=Math.min(steps-1,(int)t);
        Vec3 point=trace[k][i].lerp(trace[k+1][i],t-k);
        // Only retract once all damage frames have finished.
        double fold=smoothstep((age-1+partial-17)/8.);
        return fold==0?point:point.lerp(trace[k][0],fold);
    }
    boolean contacts(AABB box,int i){
        for(int k=1;k<=steps;k++){
            Vec3 a=trace[k][i-1],b=trace[k][i],c=trace[k-1][i];
            if(b.distanceToSqr(c)<.000001)continue;
            if(box.contains(b)||box.clip(a,b).isPresent()||box.clip(c,b).isPresent())return true;
        }
        return false;
    }
    private static final double HANDLE_ROOT_MAX_ANGLE = Math.toRadians(11.0);
    private static final double[] SEGMENT_COLLIDER_RADIUS = new double[]{0.05913, 0.05831, 0.0575, 0.05668, 0.05587, 0.05505, 0.05424, 0.05342, 0.05261, 0.05179, 0.05098, 0.05016, 0.04935, 0.04853, 0.04772, 0.0469, 0.04609, 0.04527, 0.04446, 0.04364, 0.04283, 0.04201, 0.0412, 0.04038, 0.03957, 0.03875, 0.03794, 0.03713, 0.03631, 0.0355, 0.03468, 0.03387, 0.03305, 0.03224, 0.03142, 0.03061, 0.02979, 0.02898, 0.02816, 0.02735, 0.02653, 0.02572, 0.0249, 0.02409, 0.02327, 0.02246, 0.02164, 0.02083, 0.02001, 0.0192, 0.01838, 0.018, 0.018, 0.018, 0.018, 0.03884};
    private static final double[] AUTHORED_PIVOT_Z = new double[]{0.0, -3.0266, -6.0279, -9.0037, -11.9541, -14.8792, -17.7788, -20.6531, -23.5019, -26.3254, -29.1234, -31.8961, -34.6434, -37.3652, -40.0617, -42.7328, -45.3784, -47.9987, -50.5936, -53.1631, -55.7072, -58.2258, -60.7191, -63.187, -65.6295, -68.0466, -70.4383, -72.8046, -75.1455, -77.4611, -79.7512, -82.0159, -84.2552, -86.4691, -88.6577, -90.8208, -92.9585, -95.0709, -97.1578, -99.2193, -101.2555, -103.2662, -105.2516, -107.2115, -109.1461, -111.0552, -112.939, -114.7974, -116.6303, -118.4379, -120.2201, -121.9769, -123.7082, -125.4142, -127.0948, -128.75, -135.77};
    private static final double[] REST_LENGTHS = VineLash.buildRestLengths();

    private static double particleMass(int n) {
        if (n <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        double d = ((double)n - 1.0) / Math.max(1.0, 55.0);
        double d2 = 1.0 - Mth.clamp(d, (double)0.0, (double)1.0);
        return 0.065 + 0.935 * d2 * d2;
    }

    private static double inverseMass(int n) {
        return n <= 0 ? 0.0 : 1.0 / VineLash.particleMass(n);
    }

    private static double maximumVerletStep(int n, double d) {
        double d2 = (double)n / 56.0;
        double d3 = 82.0 + 108.0 * Math.pow(d2, 1.65);
        return d3 * d;
    }

    private static double[] buildRestLengths() {
        double[] dArray = new double[56];
        for (int i = 0; i < 56; ++i) {
            dArray[i] = Math.abs(AUTHORED_PIVOT_Z[i + 1] - AUTHORED_PIVOT_Z[i]) / 16.0;
        }
        return dArray;
    }

    private static Vec3 basisForward(Player player) {
        Vec3 vec3 = player.getViewVector(1.0f);
        vec3 = new Vec3(vec3.x, 0.0, vec3.z);
        if (vec3.lengthSqr() < 1.0E-10) {
            vec3 = Vec3.directionFromRotation((float)0.0f, (float)player.yBodyRot);
        }
        return new Vec3(vec3.x, 0.0, vec3.z).normalize();
    }

    private static Vec3 aimDirection(Player player) {
        Vec3 vec3 = player.getViewVector(1.0f);
        if (vec3.lengthSqr() < 1.0E-10) {
            vec3 = Vec3.directionFromRotation((float)player.getXRot(), (float)player.getYRot());
        }
        return vec3.normalize();
    }

    private static double smoothstep(double d) {
        double d2 = Mth.clamp(d, (double)0.0, (double)1.0);
        return d2 * d2 * (3.0 - 2.0 * d2);
    }
    private static Vec3 handBase(Player player, HumanoidArm humanoidArm, Vec3 vec3) {
        Vec3 vec32 = new Vec3(vec3.x, 0.0, vec3.z);
        vec32 = vec32.lengthSqr() < 1.0E-10 ? VineLash.basisForward(player) : vec32.normalize();
        Vec3 vec33 = new Vec3(-vec32.z, 0.0, vec32.x);
        double d = humanoidArm == HumanoidArm.RIGHT ? 1.0 : -1.0;
        return player.position().add(0.0, (double)player.getEyeHeight() - 0.58, 0.0).add(vec33.scale(d * 0.34)).add(vec32.scale(0.1));
    }

    private static Vec3 restHandAnchor(Player player, HumanoidArm humanoidArm) {
        return VineLash.handBase(player, humanoidArm, VineLash.basisForward(player));
    }
    private static Vec3 precisionHandAnchor(Player player, HumanoidArm humanoidArm, Vec3 vec3, double d, double d2) {
        double d3;
        double d4;
        double d5;
        Vec3 vec32 = vec3.lengthSqr() < 1.0E-10 ? VineLash.aimDirection(player) : vec3.normalize();
        Vec3 vec33 = new Vec3(vec32.x, 0.0, vec32.z);
        vec33 = vec33.lengthSqr() < 1.0E-10 ? VineLash.basisForward(player) : vec33.normalize();
        Vec3 vec34 = new Vec3(-vec33.z, 0.0, vec33.x);
        double d6 = humanoidArm == HumanoidArm.RIGHT ? 1.0 : -1.0;
        double d7 = d2 >= 0.0 ? 1.0 : -1.0;
        Vec3 vec35 = VineLash.handBase(player, humanoidArm, vec32);
        double d8 = Mth.clamp(d, (double)0.0, (double)1.0);
        if (d8 < 0.3) {
            double d9 = VineLash.smoothstep(d8 / 0.3);
            d5 = Mth.lerp(d9, (double)0.0, (double)0.08);
            d4 = Mth.lerp(d9, (double)0.0, (double)0.68);
            d3 = Mth.lerp(d9, (double)0.0, (double)(d6 * d7 * 0.16));
        } else if (d8 < 0.72) {
            double d10 = (d8 - 0.3) / 0.42;
            double d11 = Math.pow(Mth.clamp(d10, (double)0.0, (double)1.0), 1.55);
            d5 = Mth.lerp(d11, (double)0.08, (double)0.86);
            d4 = Mth.lerp(d11, (double)0.68, (double)-0.08);
            d3 = Mth.lerp(d11, (double)(d6 * d7 * 0.16), (double)(-d6 * d7 * 0.1));
        } else {
            double d12 = VineLash.smoothstep((d8 - 0.72) / 0.28);
            d5 = Mth.lerp(d12, (double)0.86, (double)0.2);
            d4 = Mth.lerp(d12, (double)-0.08, (double)0.0);
            d3 = Mth.lerp(d12, (double)(-d6 * d7 * 0.1), (double)0.0);
        }
        return vec35.add(vec32.scale(d5)).add(0.0, d4, 0.0).add(vec34.scale(d3));
    }
    private static void depenetrateFromBlocks(Level serverLevel, Vec3[] vec3Array, Vec3[] vec3Array2, WhipBlockCollision.TickCache tickCache) {
        for (int i = 1; i < 57; ++i) {
            Vec3 vec3;
            for (int j = 0; j < 8 && (vec3 = VineLash.nearestDepenetration(serverLevel, vec3Array[i], 0.025, tickCache)) != null && !(vec3.lengthSqr() < 1.0E-14); ++j) {
                Vec3 vec32;
                Vec3 vec33 = vec3Array[i];
                Vec3 vec34 = vec33.add(vec3);
                Vec3 vec35 = vec33.subtract(vec3Array2[i]);
                double d = vec35.dot(vec32 = vec3.normalize());
                if (d < 0.0) {
                    vec35 = vec35.subtract(vec32.scale(d));
                }
                vec3Array[i] = vec34;
                vec3Array2[i] = vec34.subtract(vec35);
            }
        }
    }

    private static Vec3 nearestDepenetration(Level serverLevel, Vec3 vec3, double d, WhipBlockCollision.TickCache tickCache) {
        Vec3 object2;
        int n = Mth.floor((double)(vec3.x - d));
        int n2 = Mth.floor((double)(vec3.y - d));
        int n3 = Mth.floor((double)(vec3.z - d));
        int n4 = Mth.floor((double)(vec3.x + d));
        int n5 = Mth.floor((double)(vec3.y + d));
        int n6 = Mth.floor((double)(vec3.z + d));
        ArrayList<AABB> arrayList = new ArrayList<AABB>();
        for (BlockPos pos : BlockPos.betweenClosed((int)n, (int)n2, (int)n3, (int)n4, (int)n5, (int)n6)) {
            for (AABB aABB : tickCache.collisionBoxes((Level)serverLevel, pos)) {
                arrayList.add(aABB.inflate(d));
            }
        }
        ArrayList<Vec3> arrayList2 = new ArrayList<>();
        for (AABB aABB : arrayList) {
            if (!aABB.contains(vec3)) continue;
            arrayList2.add(new Vec3(aABB.minX - vec3.x - 1.0E-4, 0.0, 0.0));
            arrayList2.add(new Vec3(aABB.maxX - vec3.x + 1.0E-4, 0.0, 0.0));
            arrayList2.add(new Vec3(0.0, aABB.minY - vec3.y - 1.0E-4, 0.0));
            arrayList2.add(new Vec3(0.0, aABB.maxY - vec3.y + 1.0E-4, 0.0));
            arrayList2.add(new Vec3(0.0, 0.0, aABB.minZ - vec3.z - 1.0E-4));
            arrayList2.add(new Vec3(0.0, 0.0, aABB.maxZ - vec3.z + 1.0E-4));
        }
        if (arrayList2.isEmpty()) {
            return null;
        }
        object2 = null;
        int n7 = Integer.MAX_VALUE;
        double d2 = Double.MAX_VALUE;
        Iterator<Vec3> iterator = arrayList2.iterator();
        while (iterator.hasNext()) {
            Vec3 vec32 = (Vec3)iterator.next();
            Vec3 vec33 = vec3.add(vec32);
            int n8 = 0;
            for (AABB aABB : arrayList) {
                if (!aABB.contains(vec33)) continue;
                ++n8;
            }
            double d3 = vec32.lengthSqr();
            if (n8 >= n7 && (n8 != n7 || !(d3 < d2))) continue;
            n7 = n8;
            d2 = d3;
            object2 = vec32;
        }
        return object2;
    }

    private int chooseAdaptiveSubsteps(boolean bl, boolean bl2, boolean bl3) {
        int n;
        double d = 0.0;
        double d2 = Math.max(1.0E-6, this.substepSeconds);
        for (n = 1; n < 57; ++n) {
            d = Math.max(d, this.points[n].subtract(this.previous[n]).length() / d2);
        }
        n = d < 28.0 ? 6 : (d < 58.0 ? 8 : (d < 105.0 ? 12 : (d < 165.0 ? 18 : 24)));
        if (bl2) {
            n = Math.max(n, 18);
        } else if (bl || bl3) {
            n = Math.max(n, 12);
        }
        return Mth.clamp((int)n, (int)7, (int)24);
    }

    private void configureAdaptiveTimestep(int n) {
        double d = 0.05 / n;
        if (Math.abs(d - this.substepSeconds) > 1.0E-12) {
            double d2 = d / this.substepSeconds;
            for (int i = 1; i < 57; ++i) {
                Vec3 vec3 = this.points[i].subtract(this.previous[i]).scale(d2);
                this.previous[i] = this.points[i].subtract(vec3);
            }
        }
        this.substepSeconds = d;
        this.substepSecondsSqr = d * d;
        this.substepVelocityRetention = Math.pow(0.989, 1.0 / n);
        this.surfaceTangentRetention = Math.pow(0.955, 1.0 / n);
    }

    private WhipBlockCollision.SegmentContact solveBlockCapsuleContacts(WhipBlockCollision.SegmentEnvironment[] segmentEnvironmentArray, Vec3[] vec3Array, double d, boolean bl) {
        WhipBlockCollision.SegmentContact segmentContact = null;
        for (int i = 0; i < 56; ++i) {
            double d2;
            double d3 = SEGMENT_COLLIDER_RADIUS[i] * (i == 55 ? Math.max(1.0, d) : 1.0);
            WhipBlockCollision.SegmentContact segmentContact2 = WhipBlockCollision.findContact(segmentEnvironmentArray[i], vec3Array[i], vec3Array[i + 1], this.points[i], this.points[i + 1], d3, bl ? this.surfaceTangentRetention : 1.0);
            if (segmentContact2 == null || segmentContact2.correction().lengthSqr() < 1.0E-16) continue;
            double d4 = Mth.clamp((double)segmentContact2.sample(), (double)0.0, (double)1.0);
            double d5 = 1.0 - d4;
            double d6 = d4;
            double d7 = VineLash.inverseMass(i);
            double d8 = d5 * d5 * d7 + d6 * d6 * (d2 = VineLash.inverseMass(i + 1));
            if (d8 <= 1.0E-12) continue;
            if (d7 > 0.0) {
                this.points[i] = this.points[i].add(segmentContact2.correction().scale(d5 * d7 / d8));
            }
            if (d2 > 0.0) {
                this.points[i + 1] = this.points[i + 1].add(segmentContact2.correction().scale(d6 * d2 / d8));
            }
            if (bl) {
                this.dampInwardVelocity(i, segmentContact2.normal());
                this.dampInwardVelocity(i + 1, segmentContact2.normal());
            }
            if (i != 55 || segmentContact != null && !(segmentContact2.toi() < segmentContact.toi())) continue;
            segmentContact = segmentContact2;
        }
        return segmentContact;
    }

    private void dampInwardVelocity(int n, Vec3 vec3) {
        if (n <= 0) {
            return;
        }
        Vec3 vec32 = this.points[n].subtract(this.previous[n]);
        double d = vec32.dot(vec3);
        if (d < 0.0) {
            vec32 = vec32.subtract(vec3.scale(d));
        }
        vec32 = vec32.scale(this.surfaceTangentRetention);
        this.previous[n] = this.points[n].subtract(vec32);
    }

    // The model is stored coiled. Starting with an extended line would put the
    // tip behind nearby walls before the first collision step.
    private void initialize(Vec3 root, Player player) {
        Vec3 front=basisForward(player),side=new Vec3(-front.z,0,front.x);
        points[0]=previous[0]=root;
        double theta=0;
        for(int i=0;i<56;i++){
            double length=REST_LENGTHS[i], radius=.34-.0015*i;
            theta+=length/radius;
            Vec3 tangent=front.scale(Math.cos(theta)).add(0,-Math.sin(theta),0).add(side.scale(.047)).normalize();
            points[i+1]=previous[i+1]=points[i].add(tangent.scale(length));
        }
    }

    private void predict(Vec3 vec3) {
        this.points[0] = vec3;
        this.previous[0] = vec3;
        for (int i = 1; i < 57; ++i) {
            double d;
            Vec3 vec32 = this.points[i];
            Vec3 vec33 = vec32.subtract(this.previous[i]).scale(this.substepVelocityRetention);
            double d2 = vec33.length();
            if (d2 > (d = VineLash.maximumVerletStep(i, this.substepSeconds))) {
                vec33 = vec33.scale(d / d2);
            }
            this.previous[i] = vec32;
            this.points[i] = vec32.add(vec33).add(0.0, -21.5 * this.substepSecondsSqr, 0.0);
        }
    }

    private void applyPrecisionGuidance(Player player, Vec3 vec3, double d, boolean bl) {
        TrainerStylePrecisionGuide.apply(this.trainerStylePrecision, player, this.points, this.previous, this.attackDirection, d, this.precisionSwingSign, bl, this.substepSeconds, this.substepSecondsSqr, REST_LENGTHS, 1.0);
    }

    private void solveDistance(int n, int n2, double d, double d2, double[] dArray, int n3, boolean bl) {
        Vec3 vec3 = this.points[n2].subtract(this.points[n]);
        double d3 = vec3.length();
        if (d3 < 1.0E-9 || bl && d3 >= d) {
            if (bl) {
                dArray[n3] = 0.0;
            }
            return;
        }
        double d4 = VineLash.inverseMass(n);
        double d5 = VineLash.inverseMass(n2);
        double d6 = d2 / this.substepSecondsSqr;
        double d7 = d3 - d;
        double d8 = (-d7 - d6 * dArray[n3]) / (d4 + d5 + d6);
        int n4 = n3;
        dArray[n4] = dArray[n4] + d8;
        Vec3 vec32 = vec3.scale(1.0 / d3);
        if (d4 > 0.0) {
            this.points[n] = this.points[n].add(vec32.scale(-d4 * d8));
        }
        if (d5 > 0.0) {
            this.points[n2] = this.points[n2].add(vec32.scale(d5 * d8));
        }
    }

    private void enforceHandleAxis(Vec3 vec3) {
        double d;
        if (this.syncedHandleAxis.lengthSqr() < 1.0E-10) {
            return;
        }
        Vec3 vec32 = this.points[1].subtract(vec3);
        double d2 = vec32.length();
        if (d2 < 1.0E-9) {
            return;
        }
        Vec3 vec33 = this.syncedHandleAxis.normalize();
        Vec3 vec34 = vec32.scale(1.0 / d2);
        double d3 = Mth.clamp((double)vec34.dot(vec33), (double)-1.0, (double)1.0);
        if (d3 >= (d = Math.cos(HANDLE_ROOT_MAX_ANGLE))) {
            return;
        }
        Vec3 vec35 = vec34.subtract(vec33.scale(d3));
        if (vec35.lengthSqr() < 1.0E-10) {
            vec35 = Math.abs(vec33.y) < 0.95 ? vec33.cross(new Vec3(0.0, 1.0, 0.0)) : vec33.cross(new Vec3(1.0, 0.0, 0.0));
        }
        vec35 = vec35.normalize();
        Vec3 vec36 = vec33.scale(d).add(vec35.scale(Math.sin(HANDLE_ROOT_MAX_ANGLE))).normalize();
        this.points[1] = vec3.add(vec36.scale(d2));
    }

    private void enforceAntiFold() {
        for (int i = 1; i < 56; ++i) {
            double d = REST_LENGTHS[i - 1] + REST_LENGTHS[i];
            double d2 = ((double)i - 1.0) / Math.max(1.0, 54.0);
            double d3 = 0.28 + 0.62 * Math.pow(1.0 - d2, 1.55);
            this.solveDistance(i - 1, i + 1, d * d3, 1.6E-7, this.bendLambda, i - 1, true);
        }
    }

    private void enforceHandleBendZone() {
        int n = Math.min(20, 55);
        for (int i = 1; i <= n; ++i) {
            double d = REST_LENGTHS[i - 1] + REST_LENGTHS[i];
            double d2 = ((double)i - 1.0) / Math.max(1.0, (double)n - 1.0);
            double d3 = Mth.lerp(d2, (double)0.97, (double)0.78);
            double d4 = 1.0 - (1.0 - d3) / 3.4;
            this.enforceMinimumSpan(i - 1, i + 1, d * d4);
        }
    }

    private void enforceHandleContinuity() {
        int[] nArray = new int[]{3, 4, 6, 8, 12, 16};
        double[] dArray = new double[]{0.7, 0.58, 0.5, 0.42, 0.36, 0.32};
        double d = 0.0;
        int n = 0;
        for (int i = 0; i < Math.min(20, 56); ++i) {
            d += REST_LENGTHS[i];
            int n2 = i + 1;
            if (n >= nArray.length || n2 != nArray[n]) continue;
            this.enforceMinimumSpan(0, n2, d * dArray[n]);
            ++n;
        }
    }

    private void enforceMinimumSpan(int n, int n2, double d) {
        Vec3 vec3;
        Vec3 vec32 = this.points[n2].subtract(this.points[n]);
        double d2 = vec32.length();
        if (d2 >= d) {
            return;
        }
        if (d2 < 1.0E-8) {
            Vec3 vec33 = vec3 = n2 > 1 ? this.points[n2 - 1].subtract(this.points[n]) : new Vec3(0.0, -1.0, 0.0);
            if (vec3.lengthSqr() < 1.0E-10) {
                vec3 = new Vec3(0.0, -1.0, 0.0);
            }
            vec3 = vec3.normalize();
        } else {
            vec3 = vec32.scale(1.0 / d2);
        }
        double d3 = VineLash.inverseMass(n);
        double d4 = VineLash.inverseMass(n2);
        double d5 = d3 + d4;
        if (d5 <= 0.0) {
            return;
        }
        Vec3 vec34 = vec3.scale(d - d2);
        if (d3 > 0.0) {
            this.points[n] = this.points[n].add(vec34.scale(-d3 / d5));
        }
        if (d4 > 0.0) {
            this.points[n2] = this.points[n2].add(vec34.scale(d4 / d5));
        }
    }

    private void enforceMaximumStretch() {
        for (int i = 0; i < 56; ++i) {
            double d;
            Vec3 vec3 = this.points[i + 1].subtract(this.points[i]);
            double d2 = vec3.length();
            if (d2 <= (d = REST_LENGTHS[i] * 1.003) || d2 < 1.0E-9) continue;
            double d3 = VineLash.inverseMass(i);
            double d4 = VineLash.inverseMass(i + 1);
            double d5 = d3 + d4;
            Vec3 vec32 = vec3.scale((d2 - d) / d2);
            if (d3 > 0.0) {
                this.points[i] = this.points[i].add(vec32.scale(d3 / d5));
            }
            if (!(d4 > 0.0)) continue;
            this.points[i + 1] = this.points[i + 1].subtract(vec32.scale(d4 / d5));
        }
    }

    private void solveSelfCollision() {
        double d = 0.055;
        double d2 = d * d;
        for (int i = 1; i < 57; ++i) {
            Vec3 vec3 = this.points[i];
            for (int j = i + 3; j < 57; ++j) {
                double d3;
                double d4;
                double d5;
                double d6;
                Vec3 vec32 = this.points[j];
                double d7 = vec32.x - vec3.x;
                if (Math.abs(d7) >= d || Math.abs(d6 = vec32.y - vec3.y) >= d || Math.abs(d5 = vec32.z - vec3.z) >= d || (d4 = d7 * d7 + d6 * d6 + d5 * d5) >= d2 || d4 < 1.0E-12) continue;
                double d8 = Math.sqrt(d4);
                double d9 = VineLash.inverseMass(i);
                double d10 = d9 + (d3 = VineLash.inverseMass(j));
                if (d10 <= 0.0) continue;
                double d11 = (d - d8) / d8;
                Vec3 vec33 = new Vec3(d7 * d11, d6 * d11, d5 * d11);
                this.points[i] = this.points[i].add(vec33.scale(-d9 / d10));
                this.points[j] = this.points[j].add(vec33.scale(d3 / d10));
                vec3 = this.points[i];
            }
        }
    }
}
