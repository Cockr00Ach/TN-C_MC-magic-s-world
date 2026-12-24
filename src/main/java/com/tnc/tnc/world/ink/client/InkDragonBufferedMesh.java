package com.tnc.tnc.world.ink.client;

import com.mojang.blaze3d.vertex.*;
import com.tnc.tnc.world.ink.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import org.joml.Matrix4f;

/** Indexed CPU skinning with standard, shader-compatible quad submission. */
final class InkDragonBufferedMesh {
    record Batch(InkDragonMeshData.Group group,InkDragonTopology.Mesh mesh,float[] transformed,java.nio.ByteBuffer packed,short[] skin){}
    static Batch decode(InkDragonMeshData.Group group,int lod,InkDragonRig rig){
        var mesh=InkDragonTopology.build(group,lod);return new Batch(group,mesh,new float[mesh.xyz().length],
                InkDragonBulkSubmit.available()?InkDragonVertexPacking.allocate(mesh.corners().length,OverlayTexture.NO_OVERLAY):null,
                group.name().equals("body")?rig.weights(lod,mesh.vertices()):null);
    }
    static void draw(Batch batch,InkDragonRig rig,PoseStack.Pose pose,VertexConsumer out,int light,float opacity){
        var mesh=batch.mesh;var xyz=mesh.xyz();var transformed=batch.transformed;var position=new Vector3f();var normal=new Vector3f();
        for(int v=0;v<mesh.vertices();v++){
            int k=v*3;
            position.set(xyz[k],xyz[k+1],xyz[k+2]);
            if(batch.skin!=null)rig.skin(batch.skin[v]).transformPosition(position);
            pose.pose().transformPosition(position);
            transformed[k]=position.x;transformed[k+1]=position.y;transformed[k+2]=position.z;
        }
        var corners=mesh.corners();var normals=mesh.normals();
        Object writer=batch.packed==null?null:InkDragonBulkSubmit.writer(out);
        if(writer!=null) {
            var packed=batch.packed;
            for(int q=0;q<mesh.quads();q++) {
                normal(pose,normal,normals,q,batch.skin==null?null:rig.skin(batch.skin[corners[q*4]]));
                int packedNormal=InkDragonVertexPacking.normal(normal.x,normal.y,normal.z);
                for(int corner=0;corner<4;corner++) {
                    int index=q*4+corner,v=corners[index],k=v*3,p=index*InkDragonVertexPacking.STRIDE;
                    packed.putFloat(p,transformed[k]);packed.putFloat(p+4,transformed[k+1]);packed.putFloat(p+8,transformed[k+2]);
                    packed.putInt(p+12,InkDragonVertexPacking.color(mesh.rgba()[v],opacity));
                    packed.putInt(p+28,light);packed.putInt(p+32,packedNormal);
                }
            }
            InkDragonBulkSubmit.push(writer,packed,corners.length);
            return;
        }
        InkDragonBulkSubmit.legacy(corners.length);
        for(int q=0;q<mesh.quads();q++){
            normal(pose,normal,normals,q,batch.skin==null?null:rig.skin(batch.skin[corners[q*4]]));
            for(int corner=0;corner<4;corner++){
                int v=corners[q*4+corner],k=v*3,c=mesh.rgba()[v];
                // Constant white texels, but finite UV derivatives for shader tangents.
                float u=corner==0||corner==3?.25F:.75F,vv=corner<2?.25F:.75F;
                out.vertex(transformed[k],transformed[k+1],transformed[k+2],((c>>>24)&255)/255F,((c>>>16)&255)/255F,((c>>>8)&255)/255F,
                        Math.round((c&255)*opacity)/255F,u,vv,OverlayTexture.NO_OVERLAY,light,normal.x,normal.y,normal.z);
            }
        }
    }
    private static void normal(PoseStack.Pose pose,Vector3f out,float[] normals,int q,Matrix4f skin){
        int n=q*3;out.set(normals[n],normals[n+1],normals[n+2]);
        if(skin!=null)skin.transformDirection(out);
        pose.normal().transform(out);
        if(out.lengthSquared()>1e-12f)out.normalize();else out.set(0,1,0);
    }
}
