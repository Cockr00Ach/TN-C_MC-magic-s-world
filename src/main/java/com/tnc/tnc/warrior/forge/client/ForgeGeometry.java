package com.tnc.tnc.warrior.forge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tnc.tnc.warrior.forge.WarriorForgeContent;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Flat shading, ordinary entity depth tests and packed block/sky light. */
final class ForgeGeometry {
    private static final ResourceLocation WHITE = WarriorForgeContent.id("textures/misc/warrior_forge_white.png");
    private static final RenderType SOLID = RenderType.entityCutoutNoCull(WHITE);
    private static final RenderType BLENDED = RenderType.entityTranslucent(WHITE);

    record Point(float x, float y, float z) {
        Point towards(Point other, float t) {
            return new Point(x + (other.x - x) * t, y + (other.y - y) * t, z + (other.z - z) * t);
        }
    }

    private ForgeGeometry() {}

    static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int blue = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xff000000 | r << 16 | g << 8 | blue;
    }

    static int shade(int color, float k) {
        int r = Math.min(255, (int) (((color >> 16) & 255) * k));
        int g = Math.min(255, (int) (((color >> 8) & 255) * k));
        int b = Math.min(255, (int) ((color & 255) * k));
        return (color & 0xff000000) | r << 16 | g << 8 | b;
    }

    static void face(PoseStack p, MultiBufferSource b, int light, int color, Point a, Point c, Point d, Point e) {
        face(p, b, light, color, color, a, c, d, e);
    }

    /** The two end colors interpolate along a strip, including its cooling front. */
    static void face(PoseStack p, MultiBufferSource b, int light, int first, int second,
                     Point a, Point c, Point d, Point e) {
        float ux = c.x - a.x, uy = c.y - a.y, uz = c.z - a.z;
        float vx = d.x - a.x, vy = d.y - a.y, vz = d.z - a.z;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float n = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (n < 0.00000001f) return;
        nx /= n; ny /= n; nz /= n;
        VertexConsumer v = b.getBuffer((first >>> 24) == 255 ? SOLID : BLENDED);
        var pose = p.last();
        vertex(v, pose, light, first, a, 0, 0, nx, ny, nz);
        vertex(v, pose, light, first, c, 0, 1, nx, ny, nz);
        vertex(v, pose, light, second, d, 1, 1, nx, ny, nz);
        vertex(v, pose, light, second, e, 1, 0, nx, ny, nz);
    }

    /** A genuine planar triangle with its own normal and three interpolated material colours. */
    static void triangle(PoseStack p, MultiBufferSource b, int light, int ca, int cb, int cc, Point a, Point c, Point d) {
        float ux=c.x-a.x,uy=c.y-a.y,uz=c.z-a.z,vx=d.x-a.x,vy=d.y-a.y,vz=d.z-a.z;
        float nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx;
        float n=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
        if(n<.00000001f)return;
        nx/=n;ny/=n;nz/=n;
        VertexConsumer v=b.getBuffer((ca>>>24)==255?SOLID:BLENDED);
        var pose=p.last();
        vertex(v,pose,light,ca,a,0,0,nx,ny,nz);
        vertex(v,pose,light,cb,c,0,1,nx,ny,nz);
        vertex(v,pose,light,cc,d,1,1,nx,ny,nz);
        vertex(v,pose,light,cc,d,1,1,nx,ny,nz);
    }

    private static void vertex(VertexConsumer v, PoseStack.Pose pose, int light, int color, Point at,
                               float u, float t, float nx, float ny, float nz) {
        v.vertex(pose.pose(), at.x, at.y, at.z).color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24)
                .uv(u, t).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
    }

    static void box(PoseStack p, MultiBufferSource b, int light, float x, float y, float z,
                    float w, float h, float d, int color) {
        float X = x + w, Y = y + h, Z = z + d;
        Point a = new Point(x, y, z), c = new Point(x, Y, z), e = new Point(X, Y, z), f = new Point(X, y, z);
        Point g = new Point(x, y, Z), j = new Point(x, Y, Z), k = new Point(X, Y, Z), m = new Point(X, y, Z);
        face(p, b, light, shade(color, .86f), a, c, e, f);
        face(p, b, light, shade(color, .91f), g, m, k, j);
        face(p, b, light, shade(color, .79f), a, g, j, c);
        face(p, b, light, shade(color, .94f), f, e, k, m);
        face(p, b, light, color, c, j, k, e);
        face(p, b, light, shade(color, .65f), a, f, m, g);
    }

    static void ring(PoseStack p, MultiBufferSource b, float cx, float y, float cz, float radius, float width,
                     int color, double phase) {
        ripple(p, b, LightTexture.FULL_BRIGHT, cx, y, cz, radius, radius, width / radius, color, phase, 32);
    }

    static void ripple(PoseStack p, MultiBufferSource b, int light, float cx, float y, float cz,
                       float rx, float rz, float inset, int color, double phase, int steps) {
        float cosine = (float) Math.cos(phase), sine = (float) Math.sin(phase);
        float turnX = (float) Math.cos(2 * Math.PI / steps), turnZ = (float) Math.sin(2 * Math.PI / steps);
        Point outer = new Point(cx + rx * cosine, y, cz + rz * sine);
        Point inner = new Point(cx + rx * cosine * (1 - inset), y, cz + rz * sine * (1 - inset));
        for (int i = 0; i < steps; i++) {
            float nextX = cosine * turnX - sine * turnZ;
            sine = sine * turnX + cosine * turnZ;
            cosine = nextX;
            Point nextOuter = new Point(cx + rx * cosine, y, cz + rz * sine);
            Point nextInner = new Point(cx + rx * cosine * (1 - inset), y, cz + rz * sine * (1 - inset));
            face(p, b, light, color, outer, inner, nextInner, nextOuter);
            outer = nextOuter;
            inner = nextInner;
        }
    }
}
