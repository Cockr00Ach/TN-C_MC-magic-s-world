package com.tnc.tnc.world.ink;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class InkDragonMeshDataTest {
    @Test void exactApprovedMeshLoadsAndLodsOnlyRemoveDetails()throws Exception{
        try(var in=Files.newInputStream(Path.of("src/main/resources/assets/tnc/meshes/ink_celestial_dragon.mesh"))){
            var mesh=InkDragonMeshData.read(in);assertEquals(11,mesh.groups().size());assertTrue(mesh.triangles(0)>140414&&mesh.triangles(0)<180000);
            assertTrue(mesh.groups().stream().anyMatch(g->g.name().equals("jaw")&&g.vertices(0)>0));
            assertTrue(mesh.triangles(2)<mesh.triangles(1)&&mesh.triangles(1)<mesh.triangles(0));
            for(var group:mesh.groups())for(int lod=0;lod<3;lod++)assertEquals(0,group.vertices(lod)%3);
        }
    }
    @Test void distanceLodsHaveExplicitBoundaries(){assertEquals(0,InkDragonMeshData.lod(95));assertEquals(1,InkDragonMeshData.lod(96));assertEquals(2,InkDragonMeshData.lod(192));}
    @Test void everyRigRetainsTheRaisedLoopAndFitsTheFlightEnvelope()throws Exception{
        try(var in=Files.newInputStream(Path.of("src/main/resources/assets/tnc/meshes/ink_celestial_dragon.mesh"))){
            var mesh=InkDragonMeshData.read(in);
            var envelope=InkDragonFlightRules.bounds(net.minecraft.world.phys.Vec3.ZERO,90);
            double scale=InkDragonCombatRules.BODY_SCALE;
            assertEquals("body",mesh.groups().get(0).name());
            assertEquals(4,mesh.groups().stream().filter(g->g.name().contains("_leg_")).count());
            for(int lod=0;lod<3;lod++){
                int low=0,high=0,left=0,right=0;
                for(var g:mesh.groups()){
                    assertTrue(g.vertices(lod)>0,g.name()+" missing from LOD "+lod);
                    var b=java.nio.ByteBuffer.wrap(g.levels().get(lod)).order(java.nio.ByteOrder.BIG_ENDIAN);
                    while(b.hasRemaining()){
                        float x=b.getFloat(),y=b.getFloat(),z=b.getFloat();b.getInt();
                        assertTrue(envelope.contains(x*scale,(y+1)*scale,z*scale),g.name());
                        if(!g.name().equals("body"))continue;
                        if(x<0&&y<2)low++;
                        if(y>13&&Math.abs(z)<4)high++;
                        if(z< -6&&y>5)left++;
                        if(z>6&&y>5)right++;
                    }
                }
                assertTrue(low>200&&high>200&&left>200&&right>200,"Coil missing in LOD "+lod);
            }
            assertTrue(mesh.triangles(2)<34000);
        }
    }
    @Test void compactSkinIsAContinuousSurfaceRatherThanSkippedTriangles()throws Exception{
        try(var in=Files.newInputStream(Path.of("src/main/resources/assets/tnc/meshes/ink_celestial_dragon.mesh"))){
            var data=InkDragonMeshData.read(in);
            int corners=0,unique=0;
            for(var g:data.groups()){
                var topology=InkDragonTopology.build(g,2);
                corners+=topology.corners().length;
                unique+=topology.vertices();
                if(g.name().equals("body")){
                    assertTrue(topology.pairedQuads()*2>topology.originalTriangles()*.95);
                }
            }
            assertTrue(corners<74000);
            assertTrue(unique<24000);
            System.out.println("Compact animated vertices="+unique+", submitted corners="+corners);
        }
    }
    @Test void rejectsWrongMagicTruncationAndMemoryBomb()throws Exception{
        assertThrows(IOException.class,()->InkDragonMeshData.read(new ByteArrayInputStream(new byte[64])));
        var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);
        out.writeInt(0x49444D31);out.writeInt(1);out.writeInt(1);out.writeInt(3);out.writeUTF("body");for(int i=0;i<3;i++)out.writeFloat(0);
        out.writeInt(Integer.MAX_VALUE);
        assertThrows(IOException.class,()->InkDragonMeshData.read(new ByteArrayInputStream(bytes.toByteArray())));
        out.flush();assertThrows(IOException.class,()->InkDragonMeshData.read(new ByteArrayInputStream(bytes.toByteArray(),0,16)));
    }
}
