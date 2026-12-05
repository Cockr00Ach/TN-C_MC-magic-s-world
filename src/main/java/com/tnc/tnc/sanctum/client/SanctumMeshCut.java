package com.tnc.tnc.sanctum.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Triangle clipping keeps authored UVs at the reveal edge. Used only for the two short close-ups. */
final class SanctumMeshCut {
    private record Plane(float x, float y, float z, float w) {
        float side(Vector3f p) { return x * p.x + y * p.y + z * p.z + w; }
    }
    private static final int STRIDE = 10;
    private static final int MAX_POLYGON = 12;
    private final Matrix4f local;
    private final Plane[] planes;
    private final boolean keepInside;
    private final Plane[][] bands;
    private final float xMin,xMax,yMin,yMax;

    private SanctumMeshCut(Matrix4f local, boolean keepInside, Plane... planes) {
        this.local = local;
        this.planes = planes;
        this.keepInside = keepInside;
        this.bands=null;
        xMin=xMax=yMin=yMax=0;
    }

    static SanctumMeshCut tears(float length) {
        // The uppermost vertices are at both lower eyelids. Reveal along the existing cheek channels.
        return length >= 1 ? null : new SanctumMeshCut(new Matrix4f(), true, new Plane(0, 1, 0, -(.925F - 2.70F * length)));
    }

    private SanctumMeshCut(Matrix4f local,SanctumRupture.Lip[] lips,float spread,boolean limb){
        this.local=local;
        keepInside=limb;
        yMin=lips[0].y();
        yMax=lips[lips.length-1].y();
        float min=Float.POSITIVE_INFINITY,max=Float.NEGATIVE_INFINITY;
        for(var lip:lips){
            min=Math.min(min,lip.left());
            max=Math.max(max,lip.right());
        }
        xMin=min;
        xMax=max;
        planes=limb
                ?new Plane[]{new Plane(0,0,1,-1.72F),new Plane(0,0,-1,3.8F+Math.min(spread,2)*.22F)}
                :new Plane[]{new Plane(0,0,1,-1.72F)};
        bands=new Plane[lips.length-1][];
        for(int i=0;i<bands.length;i++){
            var low=lips[i];
            var high=lips[i+1];
            float dy=high.y()-low.y();
            float left=(high.left()-low.left())/dy,right=(high.right()-low.right())/dy;
            bands[i]=new Plane[]{new Plane(0,1,0,-low.y()),new Plane(0,-1,0,high.y()),
                    new Plane(1,-left,0,left*low.y()-low.left()),
                    new Plane(-1,right,0,low.right()-right*low.y())};
        }
    }

    static SanctumMeshCut aperture(Matrix4f local,SanctumRupture.Lip[] lips,float spread,boolean limb) {
        return new SanctumMeshCut(local,lips,spread,limb);
    }

    private static float[] point(float[] vertices, int index) {
        float[] p = new float[STRIDE];
        System.arraycopy(vertices, index * STRIDE, p, 0, STRIDE);
        return p;
    }

    private static void between(float[] a, float[] b, float t, float[] p) {
        for (int i = 0; i < STRIDE; i++) p[i] = a[i] + t * (b[i] - a[i]);
    }

    void draw(VertexConsumer out, SanctumMesh.Layer layer, Matrix4f pose, int light) {
        var normal = pose.normal(new Matrix3f());
        var position = new Vector3f();
        var direction = new Vector3f();
        float[][] inside = new float[MAX_POLYGON][], next = new float[MAX_POLYGON][], outside = new float[MAX_POLYGON][];
        float[][] edges = new float[bands==null?2*planes.length:16][STRIDE];
        float[][] mouth=bands==null?null:new float[MAX_POLYGON][];
        if (layer.cutVertices == null) {
            layer.cutVertices = new float[layer.source.length / STRIDE][];
            for (int i = 0; i < layer.cutVertices.length; i++) layer.cutVertices[i] = point(layer.source, i);
        }
        var vertices = layer.cutVertices;
        for (int i = 0; i < layer.corners.length; i += 4) {
            float[] a = vertices[layer.corners[i]], b = vertices[layer.corners[i + 1]], c = vertices[layer.corners[i + 2]];
            inside[0] = a; inside[1] = b; inside[2] = c;
            clip(out, pose, normal, direction, position, layer.blend, light, inside, next, outside, edges, mouth);
            if (layer.corners[i + 2] != layer.corners[i + 3]) {
                inside[0] = a; inside[1] = c; inside[2] = vertices[layer.corners[i + 3]];
                clip(out, pose, normal, direction, position, layer.blend, light, inside, next, outside, edges, mouth);
            }
        }
    }

    private void clip(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vector3f direction, Vector3f position,
                      boolean blended, int light, float[][] inside, float[][] next, float[][] outside, float[][] edges, float[][] mouth) {
        if(bands!=null){
            cutWound(out,pose,normal,direction,position,blended,light,inside,next,outside,edges,mouth);
            return;
        }
        int count = 3, edgeIndex = 0;
        for (Plane plane : planes) {
            if (count < 3) return;
            int kept = 0, removed = 0;
            float[] previous = inside[count - 1];
            float a = side(plane, previous, position);
            for (int j = 0; j < count; j++) {
                float[] p = inside[j];
                float b = side(plane, p, position);
                if ((a >= 0) != (b >= 0)) {
                    float[] edge = edges[edgeIndex++];
                    between(previous, p, a / (a - b), edge);
                    next[kept++] = edge;
                    outside[removed++] = edge;
                }
                if (b >= 0) next[kept++] = p;
                else outside[removed++] = p;
                previous = p;
                a = b;
            }
            if (!keepInside) submit(out, pose, normal, direction, blended, light, outside, removed);
            float[][] swap = inside;
            inside = next;
            next = swap;
            count = kept;
        }
        if (keepInside) submit(out, pose, normal, direction, blended, light, inside, count);
    }

    private void cutWound(VertexConsumer out,Matrix4f pose,Matrix3f normal,Vector3f direction,Vector3f scratch,
                          boolean blend,int light,float[][] polygon,float[][] work,float[][] outside,
                          float[][] edges,float[][] mouth){
        float lowX=Float.POSITIVE_INFINITY,lowY=lowX,lowZ=lowX;
        float highX=Float.NEGATIVE_INFINITY,highY=highX,highZ=highX;
        for(int i=0;i<3;i++){
            var p=polygon[i];
            local.transformPosition(scratch.set(p[0],p[1],p[2]));
            lowX=Math.min(lowX,scratch.x);highX=Math.max(highX,scratch.x);
            lowY=Math.min(lowY,scratch.y);highY=Math.max(highY,scratch.y);
            lowZ=Math.min(lowZ,scratch.z);highZ=Math.max(highZ,scratch.z);
        }
        if(!keepInside&&(highX<=xMin||lowX>=xMax||highY<=yMin||lowY>=yMax||highZ<=1.72F)
                ||keepInside&&lowZ>=planes[1].w()){
            submit(out,pose,normal,direction,blend,light,polygon,3);
            return;
        }
        if(keepInside&&highZ<=1.72F)return;
        int result=split(planes[0],polygon,3,mouth,outside,edges,0,scratch);
        int count=result>>8;
        if(!keepInside)submit(out,pose,normal,direction,blend,light,outside,result&255);
        if(count<3)return;
        if(keepInside){
            result=split(planes[1],mouth,count,work,outside,edges,2,scratch);
            submit(out,pose,normal,direction,blend,light,outside,result&255);
            count=result>>8;
            System.arraycopy(work,0,mouth,0,count);
        }else{
            // Keep the surface beyond the ends of the tear once, rather than for each slab.
            result=split(bands[0][0],mouth,count,work,outside,edges,2,scratch);
            submit(out,pose,normal,direction,blend,light,outside,result&255);
            count=result>>8;
            if(count<3)return;
            result=split(bands[bands.length-1][1],work,count,mouth,outside,edges,4,scratch);
            submit(out,pose,normal,direction,blend,light,outside,result&255);
            count=result>>8;
        }
        if(count<3)return;
        for(var band:bands){
            if(highY<=-band[0].w()||lowY>=band[1].w())continue;
            System.arraycopy(mouth,0,polygon,0,count);
            int n=count;
            var src=polygon;
            var dest=work;
            for(int i=0;i<band.length&&n>=3;i++){
                result=split(band[i],src,n,dest,outside,edges,6+i*2,scratch);
                if(!keepInside&&i>=2)submit(out,pose,normal,direction,blend,light,outside,result&255);
                n=result>>8;
                var swap=src;src=dest;dest=swap;
            }
            if(keepInside)submit(out,pose,normal,direction,blend,light,src,n);
        }
    }

    private int split(Plane plane,float[][] input,int count,float[][] accepted,float[][] rejected,
                      float[][] edges,int edgeIndex,Vector3f scratch) {
        int in=0,out=0;
        var before=input[count-1];
        float a=side(plane,before,scratch);
        for(int i=0;i<count;i++){
            var point=input[i];
            float b=side(plane,point,scratch);
            if((a>=0)!=(b>=0)){
                var edge=edges[edgeIndex++];
                between(before,point,a/(a-b),edge);
                accepted[in++]=edge;
                rejected[out++]=edge;
            }
            if(b>=0)accepted[in++]=point;
            else rejected[out++]=point;
            before=point;
            a=b;
        }
        return (in<<8)|out;
    }

    private float side(Plane plane, float[] p, Vector3f scratch) {
        return plane.side(local.transformPosition(scratch.set(p[0], p[1], p[2])));
    }

    private static void submit(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vector3f dir,
                               boolean blended, int light, float[][] poly, int count) {
        for (int i = 1; i + 1 < count; i++) {
            vertex(out, pose, normal, dir, blended, light, poly[0]);
            vertex(out, pose, normal, dir, blended, light, poly[i]);
            vertex(out, pose, normal, dir, blended, light, poly[i+1]);
            vertex(out, pose, normal, dir, blended, light, poly[i+1]);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vector3f dir,
                               boolean blended, int light, float[] p) {
        normal.transform(dir.set(p[6], p[7], p[8]));
        if (dir.lengthSquared() > 1e-8F) dir.normalize();
        int packed = LightTexture.pack(Math.max((int)p[9], LightTexture.block(light)), LightTexture.sky(light));
        out.vertex(pose, p[0], p[1], p[2]).color(p[5], p[5], p[5], blended ? .67F : 1)
                .uv(p[3], p[4]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packed)
                .normal(dir.x, dir.y, dir.z).endVertex();
    }
}
