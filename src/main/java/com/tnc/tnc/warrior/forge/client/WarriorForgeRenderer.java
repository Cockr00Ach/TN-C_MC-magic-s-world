package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tnc.tnc.warrior.forge.ForgeBathMotion;
import com.tnc.tnc.warrior.forge.ForgeBilletSection;
import com.tnc.tnc.warrior.forge.ForgeMaterial;
import com.tnc.tnc.warrior.forge.ForgePattern;
import com.tnc.tnc.warrior.forge.ForgeSession;
import com.tnc.tnc.warrior.forge.WarriorForgeBlock;
import com.tnc.tnc.warrior.forge.WarriorForgeEntity;
import com.tnc.tnc.warrior.forge.client.ForgeGeometry.Point;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

import static com.tnc.tnc.warrior.forge.client.ForgeGeometry.face;
import static com.tnc.tnc.warrior.forge.client.ForgeGeometry.mix;
import static com.tnc.tnc.warrior.forge.client.ForgeGeometry.shade;

public final class WarriorForgeRenderer implements BlockEntityRenderer<WarriorForgeEntity> {
    private static final float ANVIL_TOP = ForgeBilletSection.ANVIL_TOP;
    private static final Point[] TAG_FRONT = tagRim(-.022f);
    private static final Point[] TAG_BACK = tagRim(0);
    private static final int TAG_SETTLE_TICKS = 14;
    private final WeakHashMap<WarriorForgeEntity, TagMotion> tags = new WeakHashMap<>();

    public WarriorForgeRenderer(BlockEntityRendererProvider.Context context) {}

    private static float clamp(float x) { return Math.max(0, Math.min(1, x)); }
    private static float lerp(float a, float b, float p) { return a + (b - a) * p; }
    private static float smooth(float p) { p = clamp(p); return p * p * (3 - 2 * p); }
    private static int glowing(int light, int blockLight) {
        return (light & ~0xf0) | Math.max(light & 0xf0, Math.min(15, blockLight) << 4);
    }

    @Override
    public void render(WarriorForgeEntity be, float partial, PoseStack p, MultiBufferSource b, int light, int overlay) {
        if (be.getLevel() == null) return;
        ForgeResultBurstRenderer.render(be, partial, p, b);
        double time = be.getLevel().getGameTime() + (double) partial;
        p.pushPose();
        p.translate(.5, 0, .5);
        p.mulPose(Axis.YP.rotationDegrees(-WarriorForgeBlock.clockwiseAngle(be.getBlockState())));
        p.translate(-.5, 0, -.5);
        ForgeSession s = be.session;
        if (be.kind() == WarriorForgeBlock.Kind.HEARTH) coals(p, b, time, light, s == null ? 0 : s.heat);
        if (be.kind() == WarriorForgeBlock.Kind.ANVIL) collectionTag(be, p, b, light, time);
        if (be.kind() == WarriorForgeBlock.Kind.BELLOWS) {
            float t = clamp((float)(time-be.lastImpact)/9);
            float squash = (float)Math.sin(Math.PI*t);
            float top = .67f-.22f*squash;
            // Alternating hide folds narrow towards the iron nozzle.
            for (int i=0;i<4;i++) {
                float inset=(i%2)*.035f;
                ForgeGeometry.box(p,b,light,.17f+inset,.19f+i*(top-.19f)/4,.2f+inset,
                        .66f-2*inset,(top-.19f)/4+.01f,.6f-2*inset,i%2==0?0xff664331:0xff50372b);
            }
            ForgeGeometry.box(p,b,light,.12f,top,.14f,.76f,.07f,.72f,0xff9e724c);
            ForgeGeometry.box(p,b,light,.41f,top+.055f,.06f,.18f,.07f,.64f,0xff674a32);
        }
        if (be.kind() == WarriorForgeBlock.Kind.PRESS) ForgePressRenderer.draw(be, p, b, light, time);
        if (be.kind() != WarriorForgeBlock.Kind.PRESS && s != null && !be.work.isEmpty()) {
            if (s.stage == ForgeSession.Stage.READY) {
                p.pushPose();
                p.translate(.5, ANVIL_TOP + .045, .5);
                p.mulPose(Axis.XP.rotationDegrees(90));
                p.scale(.8f, .8f, .8f);
                Minecraft.getInstance().getItemRenderer().renderStatic(be.work, ItemDisplayContext.FIXED, light,
                        OverlayTexture.NO_OVERLAY, p, b, be.getLevel(), 0);
                p.popPose();
            } else if (be.kind() == WarriorForgeBlock.Kind.BATH) {
                quenching(be, p, b, time, partial, light);
            } else {
                boolean anvil = be.kind() == WarriorForgeBlock.Kind.ANVIL;
                float bottom = anvil ? ANVIL_TOP : .748f;
                float heat = s.quenched ? 0 : clamp(s.heat / 1000f);
                p.pushPose();
                p.translate(0, bottom, 0);
                boolean assembling = anvil && s.stage == ForgeSession.Stage.ASSEMBLY;
                float age = (float) (time - be.lastImpact);
                if (anvil && !assembling && age >= 0 && age < 4) {
                    p.scale(1, ForgeBilletSection.impactScale(be.impactHeavy,age), 1);
                }
                boolean displaying = anvil && s.handForged && s.strokes == s.limit();
                if (displaying) {
                    float rise = smooth(age / 12);
                    float pivot = ForgeBilletSection.at(s,0).ridge().x();
                    p.translate(lerp(pivot,.5f,rise),0,.5);
                    p.mulPose(Axis.YP.rotationDegrees(72*rise));
                    p.mulPose(Axis.ZP.rotationDegrees(83*rise));
                    p.translate(-pivot,0,-.5);
                }
                piece(s, p, b, heat, 0, light, assembling ? ForgeAssemblyRenderer.SHOULDER_STATION : 0);
                if (assembling) {
                    ForgeAssemblyRenderer.draw(be, p, b, light, partial);
                } else if (anvil && !displaying) {
                    clamps(s, p, b, light);
                    if (s.stage == ForgeSession.Stage.SHAPING && !s.handForged && s.strokes < 12) target(s, p, b, light);
                }
                p.popPose();
            }
        }
        // Queue the water after the opaque billet, so submerged steel remains visible through the sheet.
        if (be.kind() == WarriorForgeBlock.Kind.BATH && be.water > 0) water(be, p, b, time, partial, light);
        p.popPose();
        divine(be, p, b, time);
    }

    private static Point[] tagRim(float z) {
        return new Point[]{
                new Point(-.084f,-.114f,z), new Point(-.056f,-.084f,z), new Point(.056f,-.084f,z),
                new Point(.084f,-.114f,z), new Point(.084f,-.222f,z), new Point(.060f,-.242f,z),
                new Point(-.060f,-.242f,z), new Point(-.084f,-.222f,z)
        };
    }

    private static final class TagMotion {
        int count;
        int direction;
        double lastSeen;
        double started = Double.NEGATIVE_INFINITY;
        float initialSwing;
        float initialFold;

        TagMotion(int count, double time) {
            this.count = count;
            lastSeen = time;
        }

        float swing(double age) {
            if (age >= TAG_SETTLE_TICKS) return 0;
            float remaining = 1 - clamp((float) age / TAG_SETTLE_TICKS);
            return remaining * remaining * (initialSwing
                    + direction * 14 * (float) Math.sin(age * Math.PI / 4));
        }

        float fold(double age) {
            float target = count == 0 ? 1 : 0;
            return lerp(initialFold, target, smooth((float) age / 9));
        }
    }

    private void collectionTag(WarriorForgeEntity be, PoseStack p, MultiBufferSource b, int light, double time) {
        int count = be.storedWorkCount();
        TagMotion motion = tags.get(be);
        if (motion == null || time < motion.lastSeen || time - motion.lastSeen >= TAG_SETTLE_TICKS) {
            // A newly seen or reloaded anvil starts in its current resting pose.
            motion = new TagMotion(count, time);
            tags.put(be, motion);
        } else if (count != motion.count) {
            double tick = Math.floor(time);
            motion.initialSwing = motion.swing(tick - motion.started);
            motion.initialFold = motion.fold(tick - motion.started);
            motion.direction = Integer.compare(count, motion.count);
            motion.started = tick;
            motion.count = count;
        }
        motion.lastSeen = time;
        double age = time - motion.started;
        float fold = motion.fold(age);
        if (count == 0 && fold >= 1) return;
        p.pushPose();
        // The front hoop of the timber stump has an existing rivet at this point.
        p.translate(.25f, .24892f, .056f);
        p.mulPose(Axis.XP.rotationDegrees(8 - 104 * fold));
        p.mulPose(Axis.ZP.rotationDegrees(-4 + motion.swing(age)));
        ForgeGeometry.box(p,b,light,-.017f,-.104f,-.011f,.034f,.110f,.022f,0xff935c3c);
        Point[] f = TAG_FRONT, r = TAG_BACK;
        face(p,b,light,0xff879091,0xff686e70,f[0],f[1],f[2],f[3]);
        face(p,b,light,0xff686e70,0xff4a5256,f[0],f[3],f[4],f[7]);
        face(p,b,light,0xff4a5256,f[7],f[4],f[5],f[6]);
        face(p,b,light,0xff494d4b,r[3],r[2],r[1],r[0]);
        face(p,b,light,0xff494d4b,r[7],r[4],r[3],r[0]);
        face(p,b,light,0xff494d4b,r[6],r[5],r[4],r[7]);
        for (int i = 0; i < f.length; i++) {
            int j = (i + 1) % f.length;
            face(p,b,light,i < 3 ? 0xffa0a39b : 0xff40484b,f[i],r[i],r[j],f[j]);
        }
        // Brass eyelet below the leather tab and a stamped 工 on the iron face.
        ForgeGeometry.box(p,b,light,-.019f,-.111f,-.027f,.038f,.020f,.006f,0xffbc955d);
        ForgeGeometry.box(p,b,light,-.039f,-.151f,-.026f,.078f,.011f,.005f,0xffc4b493);
        ForgeGeometry.box(p,b,light,-.006f,-.190f,-.026f,.012f,.039f,.005f,0xffc4b493);
        ForgeGeometry.box(p,b,light,-.048f,-.202f,-.026f,.096f,.012f,.005f,0xffc4b493);
        p.popPose();
    }

    private static void divine(WarriorForgeEntity be, PoseStack p, MultiBufferSource b, double time) {
        double age = time - be.divineAt;
        if (be.divineAt < 0 || age < 0 || age >= 240) return;
        float fade = (float) Math.min(Math.min(age / 25, (240 - age) / 35), 1);
        int color = ((int) (fade * 150) << 24) | 0xf3d89c;
        ForgeGeometry.ring(p, b, .5f, 16, .5f, 12 + 2 * (float) Math.sin(age * .015), .12f, color, age * .004);
        ForgeGeometry.ring(p, b, .5f, 18, .5f, 18, .18f, color, -age * .002);
        ForgeGeometry.ring(p, b, .5f, 1.15f, .5f, 2 + (float) age * .012f, .03f, color, 0);
        if (age > 70 && age < 150) {
            float y = 21 - (float) (age - 70) * .075f;
            ForgeGeometry.box(p,b,LightTexture.FULL_BRIGHT,-1.5f,y,-.2f,4,.7f,1.4f,color);
            ForgeGeometry.box(p,b,LightTexture.FULL_BRIGHT,.3f,y+.7f,.3f,.4f,3,.4f,color);
        }
    }

    private static void coals(PoseStack p, MultiBufferSource b, double time, int light, int heat) {
        float hot = smooth(heat / 750f);
        float overheat = smooth((heat - 850f) / 150f);
        int rim = mix(0xff54291f, 0xffcf4921, hot);
        int core = mix(mix(0xff984222, 0xffffbc59, hot), 0xffffefbc, overheat);
        int fireLight = glowing(light, 6 + Math.round(9 * hot));
        for (int i = 0; i < 9; i++) {
            float x = .10f + (i % 3) * .22f + ((i & 1) == 0 ? .018f : -.03f);
            float z = .22f + (i / 3) * .14f;
            float pulse = .5f + .5f * (float) Math.sin(time * .045 + i * 2.4);
            float reach = .57f + .32f * hot + .11f * pulse;
            face(p, b, fireLight, rim, mix(rim, core, .72f + .28f * pulse),
                    new Point(x,.729f,z), new Point(x+.024f,.728f,z+.027f),
                    new Point(x+.118f*reach,.724f,z+.049f), new Point(x+.074f*reach,.726f,z+.018f));
        }
    }

    private static void quenching(WarriorForgeEntity be, PoseStack p, MultiBufferSource b, double time,
                                  float partial, int light) {
        ForgeSession s = be.session;
        int ticks = ForgeClientClock.held(be);
        float held = ticks > 0 ? ticks + partial : 0;
        float liftAge = (float) (time - be.lastLift);
        boolean lifting = held == 0 && liftAge >= 0 && liftAge < ForgeBathMotion.LIFT_DURATION && s.quenched;
        // Continue from the actual release frame, including early releases and the mace's roll.
        float lift = lifting ? ForgeBathMotion.liftProgress(liftAge) : 0;
        float enter = ForgeBathMotion.immersion(lifting ? be.liftTicks : held) * (1 - lift);
        int pose = lifting ? s.pose : be.pose;
        float tilt = ForgeBathMotion.tiltDegrees(pose);
        float roll = ForgeBathMotion.rollDegrees(pose, lifting ? be.liftTicks : held) * (1 - lift);
        float center = ForgeBathMotion.centerY(s.pattern, pose, s.profileStep(), be.water, enter);
        float halfDrop = (float) (s.pattern.workLength(s.profileStep()) * .5 * Math.sin(Math.toRadians(tilt)));
        float depth = ForgeBathMotion.surfaceY(be.water) - (center - halfDrop);
        float wet = held > 0 ? smooth(depth / .065f) * clamp(held / (80 - s.quenchToleranceTicks())) : 0;
        float heat = s.quenched ? 0 : clamp(s.heat / 1000f);
        p.pushPose();
        p.translate(.5, center, .5);
        p.mulPose(Axis.ZP.rotationDegrees(-tilt));
        p.mulPose(Axis.XP.rotationDegrees(roll));
        p.translate(-.5, -height(s.pattern, clamp(s.profileStep() / 12f)) * .5, -.5);
        piece(s, p, b, heat, wet, light, 0);
        clamps(s, p, b, light);
        p.popPose();
    }

    private static void water(WarriorForgeEntity be, PoseStack p, MultiBufferSource b, double time,
                              float partial, int light) {
        float y = ForgeBathMotion.surfaceY(be.water);
        face(p, b, light, 0xac30575f, 0xa94e7778, new Point(-.205f,y,.24f), new Point(-.205f,y,.76f),
                new Point(1.205f,y,.76f), new Point(1.205f,y,.24f));
        // A slim reflected strip at the far wall leaves the centre clear for the actual silhouette.
        face(p, b, light, 0x6da9c1b5, new Point(-.12f,y+.001f,.72f), new Point(-.07f,y+.001f,.735f),
                new Point(.66f,y+.001f,.735f), new Point(.61f,y+.001f,.724f));
        ForgeSession s = be.session;
        if (s == null) return;
        int ticks = ForgeClientClock.held(be);
        float held = ticks > 0 ? ticks + partial : 0;
        float liftAge = (float) (time - be.lastLift);
        boolean lifting = held == 0 && liftAge >= 0 && liftAge < 16 && s.quenched;
        int pose = lifting ? s.pose : be.pose;
        float contactTicks = lifting ? be.liftTicks : held;
        if (!ForgeBathMotion.touchesWater(s.pattern, pose, s.profileStep(), be.water, contactTicks)) return;
        float contact = ForgeBathMotion.contactX(s.pattern, pose, s.profileStep(), be.water, contactTicks);
        float width = Math.min(.36f, Math.min(contact + .195f, 1.195f - contact));
        boolean ready = !lifting && s.quenchReady(ticks);
        for (int i = 0; i < 3; i++) {
            float phase = (float) ((time * .041 + i / 3.) % 1);
            float travel = ready ? 1 - phase : phase;
            float scale = .13f + .87f * travel;
            float envelope = Math.min(1, phase * 8) * (1 - phase) * (lifting ? 1 - liftAge / 16 : 1);
            int alpha = (int) ((ready ? 215 : 153) * envelope);
            int color = alpha << 24 | (ready ? 0xffe3a0 : 0xb0d6d1);
            if (alpha < 5) continue;
            ForgeGeometry.ripple(p, b, glowing(light, ready ? 12 : 5), contact, y+.004f, .5f,
                    width * scale, .205f * scale, Math.min(.32f,.048f / scale), color, 0, 16);
        }
    }

    private static float height(ForgePattern type, float phase) {
        return ForgeBilletSection.height(type,phase);
    }

    private record Slice(Point far, Point back, Point ridge, Point belly, Point near,
                         Point underNear, Point underFar, int steel, int edge, int inlay, int lamp) {}

    private static Slice slice(ForgeSession s, float u, float heat, float cooled, int light) {
        float phase = clamp(s.profileStep() / 12f);
        ForgeBilletSection section=ForgeBilletSection.at(s,u);
        int cold = switch (s.material) {
            case SPIRIT -> 0xff52798c;
            case RADIANT -> 0xff454653;
            default -> 0xff7a8687;
        };
        if (s.burned) cold = mix(cold, 0xff3c3536, .45f);
        // Tip quenches first. A narrow purple temper band separates freshly cooled steel from the orange core.
        float polish = s.quenched ? (float) (.20 + .60 * s.quenchScore / 100) : phase * .12f;
        float wet = cooled <= 0 ? 0 : smooth((cooled * 1.24f + u - 1) / .24f);
        float temp = heat * (1 - wet) * (.94f + .06f * (float) Math.sin(Math.PI*u));
        int steel = tempered(cold, temp);
        int edge = tempered(mix(cold, 0xffd9ded2, .31f + .45f * polish), temp + .05f * smooth(temp/.62f));
        if (wet > 0 && wet < 1) steel = mix(steel,0xff665c79,.52f * (1 - Math.abs(2*wet-1)));
        int inlay = switch (s.material) {
            case SPIRIT -> mix(0xffb5e0e0,0xfff7c483,smooth(temp/.8f));
            case RADIANT -> mix(0xffd0aa57,0xffffce79,smooth(temp/.8f));
            default -> steel;
        };
        int lamp = glowing(light, (int)(15 * smooth((temp-.38f)/.55f)));
        return new Slice(point(section.far()),point(section.back()),point(section.ridge()),point(section.belly()),
                point(section.near()),point(section.underNear()),point(section.underFar()),steel,edge,inlay,lamp);
    }

    private static Point point(ForgeBilletSection.Point point) { return new Point(point.x(),point.y(),point.z()); }

    private static int tempered(int cold, float heat) {
        if (heat <= .48f) return mix(cold, 0xff73504c, smooth((heat-.30f)/.18f));
        if (heat <= .67f) return mix(0xff73504c,0xffc56637,smooth((heat-.48f)/.19f));
        if (heat <= .86f) return mix(0xffc56637,0xffffa346,smooth((heat-.67f)/.19f));
        return mix(0xffffa346,0xffffdfa1,smooth((heat-.86f)/.14f));
    }

    static void piece(ForgeSession s, PoseStack p, MultiBufferSource b, float heat, float cooled,
                              int light, int firstStation) {
        Slice a = slice(s, ForgeBilletSection.station(firstStation), heat, cooled, light);
        cap(p,b,a,false);
        for (int i = firstStation + 1; i < ForgeBilletSection.stationCount(); i++) {
            Slice c = slice(s, ForgeBilletSection.station(i), heat, cooled, light);
            int lamp = glowing(light, Math.max((a.lamp >> 4) & 15,(c.lamp >> 4) & 15));
            boolean doubleEdge = s.pattern == ForgePattern.JIAN || s.pattern == ForgePattern.SPEAR;
            face(p,b,lamp,doubleEdge ? a.edge : shade(a.steel,.86f),doubleEdge ? c.edge : shade(c.steel,.86f),a.far,a.back,c.back,c.far);
            face(p,b,lamp,a.steel,c.steel,a.back,a.ridge,c.ridge,c.back);
            shoulder(s,p,b,lamp,a,c,i);
            face(p,b,lamp,a.edge,c.edge,a.belly,a.near,c.near,c.belly);
            face(p,b,lamp,shade(a.steel,.64f),shade(c.steel,.64f),a.near,a.underNear,c.underNear,c.near);
            face(p,b,lamp,shade(a.steel,.65f),shade(c.steel,.65f),a.underNear,a.underFar,c.underFar,c.underNear);
            face(p,b,lamp,shade(a.steel,.70f),shade(c.steel,.70f),a.underFar,a.far,c.far,c.underFar);
            a = c;
        }
        cap(p,b,a,true);
    }

    private record SurfaceUV(float along, float across) {
        SurfaceUV towards(SurfaceUV next,float t) { return new SurfaceUV(lerp(along,next.along,t),lerp(across,next.across,t)); }
    }
    private record ShoulderBand(float start,float end,float width,boolean crack) {
        float lower(SurfaceUV p) { return lerp(start,end,p.along); }
        boolean contains(SurfaceUV p) { float t=p.across-lower(p);return t>=-1.e-6f&&t<=width+1.e-6f; }
    }
    private record ShoulderTriangle(SurfaceUV a,SurfaceUV b,SurfaceUV c,boolean first,int material) {}
    // Topology depends only on these finite three indices; heat, deformation and geometry remain live.
    private static final List<ShoulderTriangle>[][][] SHOULDER_PATCHES=shoulderPatches();

    /** Replace, rather than overlay, the steel under each weld. Every piece stays on its original triangle. */
    private static void shoulder(ForgeSession s,PoseStack p,MultiBufferSource b,int light,Slice a,Slice c,int station) {
        List<ShoulderTriangle> triangles=SHOULDER_PATCHES[s.material.ordinal()][s.cracked?1:0][station];
        if(triangles.isEmpty()) {
            face(p,b,light,shade(a.steel,.87f),shade(c.steel,.87f),a.ridge,a.belly,c.belly,c.ridge);
            return;
        }
        for(int i=0;i<triangles.size();i++) {
            ShoulderTriangle t=triangles.get(i);
            ForgeGeometry.triangle(p,b,light,shoulderColor(a,c,t.a,t.material),shoulderColor(a,c,t.b,t.material),shoulderColor(a,c,t.c,t.material),
                    shoulderPoint(a,c,t.a,t.first),shoulderPoint(a,c,t.b,t.first),shoulderPoint(a,c,t.c,t.first));
        }
    }

    @SuppressWarnings("unchecked")
    private static List<ShoulderTriangle>[][][] shoulderPatches() {
        List<ShoulderTriangle>[][][] cache=(List<ShoulderTriangle>[][][])new List<?>[ForgeMaterial.values().length][2][ForgeBilletSection.stationCount()];
        for(ForgeMaterial material:ForgeMaterial.values())for(int cracked=0;cracked<2;cracked++)for(int station=0;station<ForgeBilletSection.stationCount();station++)
            cache[material.ordinal()][cracked][station]=buildShoulder(material,cracked!=0,station);
        return cache;
    }

    private static List<ShoulderTriangle> buildShoulder(ForgeMaterial material,boolean cracked,int station) {
        List<ShoulderBand> bands=new ArrayList<>(2);
        if(material!=ForgeMaterial.BASE&&station>1&&station<ForgeBilletSection.stationCount()-1) {
            float f=material==ForgeMaterial.SPIRIT?.20f:(station%2==0?.22f:.72f);
            float next=material==ForgeMaterial.SPIRIT?.20f:.94f-f;
            bands.add(new ShoulderBand(f,next,material==ForgeMaterial.SPIRIT?.115f:.15f,false));
        }
        if(cracked&&(station==6||station==7))
            bands.add(new ShoulderBand(station==6?.76f:.18f,station==6?.18f:.39f,.06f,true));
        if(bands.isEmpty())return List.of();
        List<ShoulderTriangle> result=new ArrayList<>();
        // The production quad is triangulated across ridge(a) -> belly(c), not a bilinear ruled sheet.
        List<List<SurfaceUV>> triangles=List.of(
                List.of(new SurfaceUV(0,0),new SurfaceUV(0,1),new SurfaceUV(1,1)),
                List.of(new SurfaceUV(0,0),new SurfaceUV(1,1),new SurfaceUV(1,0)));
        for(int side=0;side<triangles.size();side++) {
            List<List<SurfaceUV>> pieces=new ArrayList<>();pieces.add(triangles.get(side));
            for(ShoulderBand band:bands)for(float edge:new float[]{0,band.width}) {
                List<List<SurfaceUV>> next=new ArrayList<>();
                for(List<SurfaceUV> polygon:pieces) {
                    List<SurfaceUV> low=clipShoulder(polygon,band,edge,false),high=clipShoulder(polygon,band,edge,true);
                    if(low.size()>=3)next.add(low);if(high.size()>=3)next.add(high);
                }
                pieces=next;
            }
            for(List<SurfaceUV> polygon:pieces) {
                float u=0,v=0;for(SurfaceUV uv:polygon){u+=uv.along;v+=uv.across;}
                SurfaceUV center=new SurfaceUV(u/polygon.size(),v/polygon.size());
                int kind=0;for(ShoulderBand band:bands)if(band.contains(center))kind=band.crack?2:1;
                for(int i=1;i<polygon.size()-1;i++) {
                    SurfaceUV A=polygon.get(0),B=polygon.get(i),C=polygon.get(i+1);
                    result.add(new ShoulderTriangle(A,B,C,side==0,kind));
                }
            }
        }
        return List.copyOf(result);
    }

    private static List<SurfaceUV> clipShoulder(List<SurfaceUV> polygon,ShoulderBand band,float edge,boolean upper) {
        List<SurfaceUV> result=new ArrayList<>();
        SurfaceUV prior=polygon.get(polygon.size()-1);float before=prior.across-band.lower(prior)-edge;
        for(SurfaceUV current:polygon) {
            float after=current.across-band.lower(current)-edge;
            boolean oldIn=upper?before>=0:before<=0,newIn=upper?after>=0:after<=0;
            if(oldIn!=newIn)result.add(prior.towards(current,before/(before-after)));
            if(newIn)result.add(current);
            prior=current;before=after;
        }
        return result;
    }

    private static int shoulderColor(Slice a,Slice c,SurfaceUV p,int material) {
        if(material==2)return 0xff332e34;
        return material==0?mix(shade(a.steel,.87f),shade(c.steel,.87f),p.along):mix(a.inlay,c.inlay,p.along);
    }

    private static Point shoulderPoint(Slice a,Slice c,SurfaceUV uv,boolean first) {
        // Exact barycentric coordinates on the two original planes, with no floating Y bias.
        Point A=a.ridge,B=first?a.belly:c.belly,C=first?c.belly:c.ridge;
        float wa=first?1-uv.across:1-uv.along;
        float wb=first?uv.across-uv.along:uv.across,wc=first?uv.along:uv.along-uv.across;
        return new Point(A.x()*wa+B.x()*wb+C.x()*wc,A.y()*wa+B.y()*wb+C.y()*wc,A.z()*wa+B.z()*wb+C.z()*wc);
    }

    private static void cap(PoseStack p, MultiBufferSource b, Slice s, boolean end) {
        // Viewed from +X the top fan runs clockwise in (Z,Y); reverse at the tang.
        int c = shade(s.steel, end ? .85f : .71f);
        Point[] loop = {s.far,s.back,s.ridge,s.belly,s.near,s.underNear,s.underFar};
        for (int i=1; i<loop.length-1; i++) {
            Point v = end ? loop[i] : loop[i+1], w = end ? loop[i+1] : loop[i];
            face(p,b,s.lamp,c,loop[0],v,w,w);
        }
    }

    private static void target(ForgeSession s, PoseStack p, MultiBufferSource b, int light) {
        int zone = s.pattern.zone(s.strokes);
        float u = (zone+.5f)/3;
        Slice section = slice(s,u,0,0,light);
        float x = (float)s.pattern.zoneCenter(zone,s.profileStep());
        float width = Math.min(.096f,(float)s.pattern.workLength(s.profileStep())/6.6f);
        float y = section.ridge.y()+.006f;
        float near = section.near.z()+.016f, far = section.far.z()-.016f;
        for (int side : SIDES) {
            float left = x+side*width;
            float inner = left-side*width*.57f;
            // Four flat L-shaped corners surround the actual region and leave its metal visible.
            for (int edge : SIDES) {
                float z = edge < 0 ? far : near;
                plate(p,b,glowing(light,13),left,inner,y,z,z+edge*.009f,0xffedc581);
                plate(p,b,glowing(light,13),left,left-side*.009f,y+.0005f,z,z-edge*.023f,0xffedc581);
            }
        }
    }

    private static final int[] SIDES = {-1,1};
    private static void plate(PoseStack p, MultiBufferSource b, int light, float x, float X, float y,
                              float z, float Z, int color) {
        float l = Math.min(x,X), r = Math.max(x,X), f = Math.min(z,Z), n = Math.max(z,Z);
        face(p,b,light,color,new Point(l,y,f),new Point(l,y,n),new Point(r,y,n),new Point(r,y,f));
    }

    private static void clamps(ForgeSession s, PoseStack p, MultiBufferSource b, int light) {
        Slice root = slice(s,0,0,0,light);
        float x = root.ridge.x(), y = root.far.y();
        for (int side : SIDES) {
            float z = side < 0 ? root.far.z() : root.near.z();
            // Splayed handles pass each other at the pivot, and the jaw meets the actual tang.
            float handle = .5f - side * .064f, hinge = .5f + side*.008f;
            strap(p,b,light,x-.32f,handle,x-.12f,hinge,y,.012f,0xff48545b);
            strap(p,b,light,x-.12f,hinge,x-.033f,z+side*.011f,y,.015f,0xff6e7777);
            strap(p,b,light,x-.033f,z+side*.011f,x+.049f,z,y,.016f,0xff89908e);
        }
        ForgeGeometry.box(p,b,light,x-.137f,y+.013f,.484f,.032f,.012f,.032f,0xffaf9163);
    }

    private static void strap(PoseStack p, MultiBufferSource b, int light, float x, float z, float X,
                              float Z, float y, float radius, int color) {
        p.pushPose();
        p.translate(x,y,z);
        p.mulPose(Axis.YP.rotationDegrees((float)-Math.toDegrees(Math.atan2(Z-z,X-x))));
        ForgeGeometry.box(p,b,light,0,-.01f,-radius,(float)Math.hypot(X-x,Z-z),.021f,radius*2,color);
        p.popPose();
    }

    @Override public boolean shouldRenderOffScreen(WarriorForgeEntity be) {
        return be.divineAt >= 0 && be.getLevel() != null && be.getLevel().getGameTime()-be.divineAt < 240;
    }

    @Override public int getViewDistance() { return 128; }
}
