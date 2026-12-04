package com.tnc.tnc.library.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tnc.tnc.library.AstralHall;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Brass engraved ecliptic, divided latitude wheel and an independently revolving planetarium. */
@Mod.EventBusSubscriber(modid = "tnc", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AstralOrreryRenderer implements BlockEntityRenderer<AstralHall.Orrery> {
    private static final RenderType METAL = RenderType.entityCutoutNoCull(
            ResourceLocation.fromNamespaceAndPath("tnc", "textures/block/astral_orrery_metal.png"));
    private static final int GOLD = 0xF6C867, COPPER = 0xBB7547, PALE = 0xFFEDAD, ENAMEL = 0x4D969D;
    private static final double TAU = Math.PI * 2;
    private static final List<Face> OUTER = wheel(7.15, .27, .20, 72, true, GOLD);
    private static final List<Face> ECLIPTIC = wheel(6.48, .38, .15, 60, true, COPPER);
    private static final List<Face> MERIDIAN = wheel(5.83, .19, .18, 72, false, GOLD);
    private static final List<Face> ORBIT = wheel(3.96, .095, .085, 60, false, PALE);
    private static final List<Face> SUN = globe(1.11, 20, 12, GOLD, PALE);
    private static final List<Face> PLANET = globe(.48, 14, 8, ENAMEL, PALE);
    private static final List<Face> MOON = globe(.27, 12, 8, COPPER, GOLD);
    public AstralOrreryRenderer(BlockEntityRendererProvider.Context context) {}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AstralHall.ORRERY, AstralOrreryRenderer::new);
    }
    @Override public int getViewDistance() { return 128; }

    @Override public void render(AstralHall.Orrery core, float partial, PoseStack stack, MultiBufferSource buffer, int light, int overlay) {
        if (core.getLevel() == null) return;
        float angle = (core.getLevel().getGameTime() % 14400L + partial) * .025f;
        VertexConsumer out = buffer.getBuffer(METAL);
        stack.pushPose();
        stack.translate(.5, .5, .5);
        stack.mulPose(Axis.YP.rotationDegrees(-16));
        draw(OUTER, stack, out);
        stack.pushPose();
        stack.mulPose(Axis.ZP.rotationDegrees(-21));
        stack.mulPose(Axis.XP.rotationDegrees(55));
        stack.mulPose(Axis.ZP.rotationDegrees(angle));
        draw(ECLIPTIC, stack, out);
        stack.popPose();
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(71 + 12 * (float)Math.sin(Math.toRadians(angle))));
        stack.mulPose(Axis.ZP.rotationDegrees(25));
        draw(MERIDIAN, stack, out);
        stack.popPose();
        stack.pushPose();
        stack.mulPose(Axis.ZP.rotationDegrees(27));
        stack.mulPose(Axis.XP.rotationDegrees(62));
        stack.mulPose(Axis.ZP.rotationDegrees(-3 * angle));
        draw(ORBIT, stack, out);
        stack.pushPose();
        stack.translate(3.96,0,0);
        draw(PLANET, stack, out);
        stack.popPose();
        stack.translate(-3.96,0,0);
        draw(MOON, stack, out);
        stack.popPose();
        stack.mulPose(Axis.YP.rotationDegrees(1.5f * angle));
        draw(SUN, stack, out);
        stack.popPose();
    }

    private record Face(Vec3[] points, Vec3 normal, int color) {}
    private static void quad(List<Face> mesh, int color, Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a)).normalize();
        mesh.add(new Face(new Vec3[]{a,b,c,d},normal,color));
    }
    private static Vec3 polar(double r, double t, double z) { return new Vec3(r*Math.cos(t),r*Math.sin(t),z); }

    private static List<Face> wheel(double r, double width, double thickness, int steps, boolean divisions, int metal) {
        List<Face> result = new ArrayList<>();
        for (int i=0;i<steps;i++) {
            double a=i*TAU/steps, b=(i+1)*TAU/steps, outer=r+width/2, inner=r-width/2, z=thickness/2;
            Vec3 ob=polar(outer,a,-z), oe=polar(outer,b,-z), ib=polar(inner,a,-z), ie=polar(inner,b,-z);
            Vec3 of=polar(outer,a,z), ef=polar(outer,b,z), inf=polar(inner,a,z), eif=polar(inner,b,z);
            quad(result,metal,of,ef,eif,inf);quad(result,metal,ie,oe,ob,ib);
            quad(result,PALE,ef,of,ob,oe);quad(result,COPPER,inf,eif,ie,ib);
            if (!divisions) continue;
            boolean mark=i%6==0;
            double end=inner-(mark?.35:.105), span=mark?.012:.0045;
            for (double side : new double[]{z+.008,-z-.008}) {
                quad(result,mark?PALE:GOLD,polar(outer-.015,a-span,side),polar(outer-.015,a+span,side),
                        polar(end,a+span/2,side),polar(end,a-span/2,side));
                if (mark) {
                    quad(result,ENAMEL,polar(outer+.22,a,side),polar(outer+.05,a+.019,side),
                            polar(inner+.05,a,side),polar(outer+.05,a-.019,side));
                }
            }
        }
        return List.copyOf(result);
    }

    private static List<Face> globe(double radius,int segments,int rings,int field,int engraving) {
        List<Face> result=new ArrayList<>();
        for(int y=0;y<rings;y++) for(int x=0;x<segments;x++){
            double lat=-Math.PI/2+Math.PI*y/rings, next=lat+Math.PI/rings;
            double a=TAU*x/segments, b=TAU*(x+1)/segments;
            int color=y==rings/2 || x%(segments/2)==0 ? engraving : field;
            quad(result,color,sphere(radius,lat,a),sphere(radius,next,a),sphere(radius,next,b),sphere(radius,lat,b));
        }
        return List.copyOf(result);
    }
    private static Vec3 sphere(double r,double lat,double lon) {
        return new Vec3(r*Math.cos(lat)*Math.cos(lon),r*Math.sin(lat),r*Math.cos(lat)*Math.sin(lon));
    }
    private static void draw(List<Face> mesh,PoseStack stack,VertexConsumer out) {
        PoseStack.Pose pose = stack.last();
        for(Face face: mesh) {
            int color=face.color; Vec3 n=face.normal;
            for(int i=0;i<4;i++){
                Vec3 p=face.points[i];
                out.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z)
                        .color((color>>16)&255,(color>>8)&255,color&255,255).uv(i==0||i==3?0:1,i<2?0:1)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.pack(15,13))
                        .normal(pose.normal(),(float)n.x,(float)n.y,(float)n.z).endVertex();
            }
        }
    }
}