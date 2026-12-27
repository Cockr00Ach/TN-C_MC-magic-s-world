package com.tnc.tnc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.domain.DomainField;
import com.tnc.tnc.magic.domain.DomainSpells;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.WeakHashMap;

import static java.lang.Math.*;

/** Thin terrain-following rim, with local cues driven by the server's actual target list. */
@Mod.EventBusSubscriber(modid="tnc", value=Dist.CLIENT, bus=Mod.EventBusSubscriber.Bus.MOD)
public final class DomainFieldRenderer extends EntityRenderer<DomainField> {
    private static final double TAU = PI * 2;
    private static final int SEGMENTS = 96;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final ResourceLocation TEXTURE = ResourceLocation.parse("tnc:textures/astral/fire0.png");
    private final WeakHashMap<DomainField, Floor> floors = new WeakHashMap<>();
    private final WeakHashMap<Entity, Trail> trails = new WeakHashMap<>();

    private DomainFieldRenderer(EntityRendererProvider.Context context) { super(context); }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DomainField.type(), DomainFieldRenderer::new);
    }
    @Override public ResourceLocation getTextureLocation(DomainField entity) { return TEXTURE; }

    private static final class Floor {
        final double[] y = new double[SEGMENTS];
        int sampled = -100;
        void sample(DomainField field, Vec3 at) {
            if (field.tickCount - sampled < 2) return;
            sampled = field.tickCount;
            var level = field.level();
            var pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < SEGMENTS; i++) {
                double a = TAU*i/SEGMENTS;
                double x = at.x + cos(a)*DomainSpells.RADIUS, z = at.z + sin(a)*DomainSpells.RADIUS;
                y[i] = at.y;
                for (int offset = 1; offset >= -5; offset--) {
                    pos.set(x, at.y + offset, z);
                    if (!level.hasChunkAt(pos)) break;
                    var collision = level.getBlockState(pos).getCollisionShape(level, pos);
                    if (collision.isEmpty()) continue;
                    y[i] = pos.getY() + collision.max(Direction.Axis.Y);
                    break;
                }
            }
        }
    }

    private static final class Trail {
        final Vec3[] past = new Vec3[9];
        int lastTick = -100;
        void sample(Entity e) {
            if (lastTick == e.tickCount) return;
            if (lastTick != e.tickCount - 1 || e.position().distanceToSqr(past[0]) > 9)
                java.util.Arrays.fill(past, e.position());
            System.arraycopy(past, 0, past, 1, past.length - 1);
            past[0] = e.position();
            lastTick = e.tickCount;
        }
    }

    @Override public void render(DomainField field, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource buffers, int light) {
        var domain = field.domain();
        if (domain == null) return;
        Entity owner = field.level().getEntity(field.ownerId());
        Vec3 origin = field.getPosition(partial);
        Vec3 at = owner == null ? origin : owner.getPosition(partial);
        double age = field.tickCount + partial;
        var floor = floors.computeIfAbsent(field, ignored -> new Floor());
        floor.sample(field, at);
        var m = stack.last().pose();
        var center = at.subtract(origin);
        var marks = field.targets();
        int colour = domain.colour();
        // One quiet central seal and a smaller counter-rotating core. The outer ring
        // tells the player the radius; the core tells them which element is active.
        double breathe = 1.0 + .035 * sin(age * .11);
        AstralSeals.draw(buffers, m, center.add(0,.045,0), UP, 1.38 * breathe, age, .57, domain.seal());
        AstralSeals.draw(buffers, m, center.add(0,.051,0), UP, .77 * breathe, -age * .63, .24, domain.seal());
        drawCoreMotif(buffers.getBuffer(WaterRenderTypes.geometry()), m, center, domain.element(), age, colour);
        if (domain.element() == Element.FIRE) {
            for (int i = 0; i < marks.length; i += 2) {
                Entity e = field.level().getEntity(marks[i]);
                if (e == null) continue;
                AstralSeals.draw(buffers, m, e.getPosition(partial).subtract(origin).add(0,.065,0), UP,
                        min(1.6, .63 + e.getBbWidth()*.42), age, .72 + .18*cos(age*TAU/10), "fire");
            }
        }
        if (owner != null) {
            drawCasterMark(buffers.getBuffer(WaterRenderTypes.geometry()), m,
                    owner.getPosition(partial).subtract(origin).add(0,.085,0), domain.element(), age, colour);
        }
        var out = buffers.getBuffer(WaterRenderTypes.geometry());
        for (int i=0; i<SEGMENTS; i++) {
            int j = (i+1)%SEGMENTS;
            double a = TAU*i/SEGMENTS, b = TAU*(i+1)/SEGMENTS;
            double y = floor.y[i]-origin.y+.075, z = floor.y[j]-origin.y+.075;
            if (abs(y-z) > 1.5) z = y;
            double r = DomainSpells.RADIUS;
            double pulse = .5 + .5*cos(4*a - age*.055);
            band(out,m,center.x,center.z,a,b,y,z,r,.145,colour,.25);
            band(out,m,center.x,center.z,a,b,y+.008,z+.008,r,.052,colour,.84);
            if (i%12 < 8) band(out,m,center.x,center.z,a,b,y+.02,z+.02,r-.18,.032,colour,.25+.55*pulse);
            if (i%8 == 0) band(out,m,center.x,center.z,a-.011,a+.011,y+.022,y+.022,r-.32,.14,colour,.81);
        }
        for (int i=0; i<marks.length; i+=2) {
            Entity target = field.level().getEntity(marks[i]);
            if (target == null || !target.isAlive()) continue;
            Vec3 foot = target.getPosition(partial).subtract(origin).add(0,.09,0);
            int flags = marks[i+1];
            double t = age + target.getId()%29;
            double r = min(1.3, .27+target.getBbWidth()*.52);
            switch (domain.element()) {
                case WATER -> {
                    if ((flags & DomainField.ALLY) != 0) {
                        wake(out, m, target, foot, origin, t, colour);
                    } else {
                        // Two concentric ripples travel inward against the legs of a slowed target.
                        for (int k=0;k<2;k++) {
                            double f = ((t+12*k)%24)/24;
                            arc(out,m,foot.add(0,.25*(1-f),0),r*(1.38-.73*f),0,TAU,0,.059,colour,.74*sin(PI*f));
                        }
                    }
                }
                case WIND -> {
                    for (int k=0;k<2;k++)
                        arc(out,m,foot,r,t*.16+k*PI,PI*1.37,.96,.052,colour,.76);
                }
                case FIRE -> arc(out,m,foot,r,t*.09,PI*1.5,.25,.052,0xFFAC48,.82);
                case LIGHTNING -> {
                    double a = t*.15;
                    for (int k=0;k<6;k++) {
                        Vec3 from = radial(foot,a+.36*k,r,.18+.13*k);
                        Vec3 to = radial(foot,a+.36*(k+1),r,.31+.13*k);
                        Vec3 tip = radial(foot,a+.36*k+.23,r+.08,.31+.13*k+.09*sin(k*13+floor(t/3)));
                        StoneArt.line(stack,buffers,from,tip,.021,colour,.93);
                        StoneArt.line(stack,buffers,tip,to,.015,0xD7F4FF,.94);
                    }
                }
                case DARK -> {
                    var head = foot.add(0,target.getEyeHeight()-.08,0);
                    arc(out,m,head,r*.78,-t*.08,TAU,0,.11,0x210F32,.76);
                    arc(out,m,head,r*.8,-t*.08,PI,.06,.04,0xBE82F9,.83);
                }
                case EARTH, LIGHT -> {
                    if ((flags & DomainField.SHIELD) != 0) for(int k=0;k<4;k++) {
                        double a=k*PI*.5+t*.026;
                        arc(out,m,foot.add(0,.21,0),r,a,1.16,.08,.12,colour,.85);
                        arc(out,m,foot.add(0,.36,0),r,a+.16,.86,.04,.055,colour,.6);
                    }
                    if ((flags & DomainField.CLEANSE) != 0)
                        arc(out,m,foot.add(0,.78,0),r*.86,0,TAU,0,.033,0xFFF4C0,.72);
                }
            }
        }
    }

    private static void drawCoreMotif(VertexConsumer out, Matrix4f m, Vec3 center,
                                      Element element, double age, int colour) {
        double r = .92 + .04 * sin(age * .15);
        switch (element) {
            case LIGHTNING -> {
                for (int i = 0; i < 6; i++) {
                    double a = age * .035 + i * PI / 3.0;
                    band(out, m, center.x, center.z, a - .04, a + .33,
                            center.y + .052, center.y + .052, r, .032, colour, .78);
                    band(out, m, center.x, center.z, a + .33, a + .52,
                            center.y + .052, center.y + .052, r * .72, .024, 0xE8F6FF, .72);
                }
            }
            case FIRE -> {
                for (int i = 0; i < 8; i++) {
                    double a = age * .022 + i * PI / 4.0;
                    band(out, m, center.x, center.z, a - .11, a + .11,
                            center.y + .055, center.y + .075, r, .052, 0xFFB34D, .74);
                }
            }
            case WATER -> {
                for (int i = 0; i < 2; i++) {
                    double f = (age * .018 + i * .5) % 1.0;
                    arc(out, m, center.add(0,.056,0), r * (.58 + f * .42),
                            age * .025 + i * PI, PI * 1.35, .012, .035, colour, .58 * (1 - f));
                }
            }
            case WIND -> {
                for (int i = 0; i < 2; i++) {
                    double a = age * .027 + i * PI;
                    arc(out, m, center.add(0,.06,0), r * (.55 + i * .18), a, PI * 1.32,
                            .18, .028, colour, .65);
                }
            }
            case EARTH -> {
                for (int i = 0; i < 4; i++) {
                    double a = i * PI / 2.0 + age * .008;
                    band(out, m, center.x, center.z, a - .13, a + .13,
                            center.y + .058, center.y + .058, r * .84, .09, colour, .74);
                }
            }
            case LIGHT -> {
                for (int i = 0; i < 8; i++) {
                    double a = i * PI / 4.0;
                    band(out, m, center.x, center.z, a - .018, a + .018,
                            center.y + .06, center.y + .06, .28, .035, 0xFFF4C0, .85);
                    band(out, m, center.x, center.z, a - .025, a + .025,
                            center.y + .06, center.y + .06, r * .82, .028, colour, .62);
                }
            }
            case DARK -> {
                arc(out, m, center.add(0,.058,0), r * .82, -age * .022, PI * 1.65,
                        .01, .07, 0x24122F, .82);
                arc(out, m, center.add(0,.06,0), r * .64, age * .019, PI * 1.25,
                        .01, .035, 0xD09AF8, .62);
            }
        }
    }

    private static void drawCasterMark(VertexConsumer out, Matrix4f m, Vec3 foot,
                                       Element element, double age, int colour) {
        double r = .53 + .035 * sin(age * .12);
        switch (element) {
            case WATER -> {
                arc(out, m, foot, r, age * .08, TAU, 0, .032, colour, .48);
                arc(out, m, foot.add(0,.16,0), r * .78, -age * .11, TAU, 0, .026, 0xA8F2FF, .52);
            }
            case WIND -> {
                arc(out, m, foot, r, age * .08, PI * 1.4, .24, .035, colour, .64);
                arc(out, m, foot, r * .72, -age * .10, PI * 1.1, .18, .028, 0xE7FFFF, .50);
            }
            case FIRE -> arc(out, m, foot, r, age * .06, TAU, 0, .048, 0xFF9B3D, .72);
            case LIGHTNING -> {
                for (int i = 0; i < 4; i++) {
                    double a = age * .07 + i * PI / 2;
                    band(out, m, foot.x, foot.z, a - .05, a + .22,
                            foot.y + .035, foot.y + .035, r, .032, colour, .78);
                }
            }
            case EARTH -> {
                arc(out, m, foot, r, 0, TAU, 0, .07, colour, .54);
                arc(out, m, foot.add(0,.12,0), r * .72, age * .018, TAU, 0, .035, 0xF1C36E, .42);
            }
            case LIGHT -> arc(out, m, foot.add(0,.14,0), r, -age * .035, TAU, 0, .035, 0xFFF4C0, .72);
            case DARK -> arc(out, m, foot, r, -age * .045, PI * 1.65, .01, .075, 0xAA6CE0, .66);
        }
    }

    private void wake(VertexConsumer out, Matrix4f m, Entity e, Vec3 foot, Vec3 origin, double t, int colour) {
        Trail trail = trails.computeIfAbsent(e, ignored -> new Trail());
        trail.sample(e);
        arc(out,m,foot,.48+.08*sin(t*.14),0,TAU,0,.04,colour,.61);
        Vec3 prev = foot;
        for (int i=1; i<trail.past.length; i++) {
            Vec3 p = trail.past[i].subtract(origin).add(0,.087,0);
            Vec3 step = p.subtract(prev);
            if (step.horizontalDistanceSqr() > .0001) {
                double angle = atan2(step.z, step.x);
                double fade = 1 - i/(double)trail.past.length;
                for (int side=-1; side<=1; side+=2) {
                    double a = angle+side*PI*.5, r = .17+i*.043;
                    vertex(out,m,prev,a,r-.043,.032,colour,.76*fade);
                    vertex(out,m,p,a,r,.032,colour,.76*fade);
                    vertex(out,m,p,a,r,-.032,colour,.29*fade);
                    vertex(out,m,prev,a,r-.043,-.032,colour,.29*fade);
                }
            }
            prev = p;
        }
    }

    private static Vec3 radial(Vec3 p, double a, double r, double y) {
        return p.add(r*cos(a), y, r*sin(a));
    }
    private static void vertex(VertexConsumer out, Matrix4f m, Vec3 pos, double angle, double r,
                               double width, int c, double opacity) {
        point(out,m,pos.x+cos(angle)*(r+width),pos.y,pos.z+sin(angle)*(r+width),c,opacity);
    }
    private static void arc(VertexConsumer out, Matrix4f m, Vec3 at, double r, double start,
                            double span, double rise, double width, int c, double opacity) {
        int n = (int)ceil(span*4);
        for (int i=0;i<n;i++) {
            double f = i/(double)n, g = (i+1)/(double)n;
            double taper = span >= TAU ? 1 : .2+.8*sin(PI*(f+g)*.5);
            band(out,m,at.x,at.z,start+span*f,start+span*g,at.y+rise*f,at.y+rise*g,
                    r,width*taper,c,opacity*taper);
        }
    }
    private static void band(VertexConsumer out, Matrix4f m, double x, double z, double a, double b,
                             double y1, double y2, double r, double w, int c, double alpha) {
        double inner=r-w/2, outer=r+w/2;
        point(out,m,x+cos(a)*inner,y1,z+sin(a)*inner,c,alpha);
        point(out,m,x+cos(b)*inner,y2,z+sin(b)*inner,c,alpha);
        point(out,m,x+cos(b)*outer,y2,z+sin(b)*outer,c,alpha);
        point(out,m,x+cos(a)*outer,y1,z+sin(a)*outer,c,alpha);
    }
    private static void point(VertexConsumer out, Matrix4f m, double x, double y, double z, int c, double opacity) {
        out.vertex(m,(float)x,(float)y,(float)z).color(c>>16&255,c>>8&255,c&255,(int)(255*opacity)).endVertex();
    }
}
