package com.tnc.tnc.world.ink.client;

import com.tnc.tnc.world.ink.*;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.io.*;
import static org.junit.jupiter.api.Assertions.*;

class InkDragonRigTest {
    private static final Path ASSETS=Path.of("src/main/resources/assets/tnc/meshes");
    static InkDragonRig load()throws IOException{
        try(var in=Files.newInputStream(ASSETS.resolve("ink_celestial_dragon.rig"))){return new InkDragonRig(in);}
    }
    static InkDragonMeshData mesh()throws IOException{
        try(var in=Files.newInputStream(ASSETS.resolve("ink_celestial_dragon.mesh"))){return InkDragonMeshData.read(in);}
    }
    @Test void allLodsFollowTheSameCoilWithoutCrossBinding()throws Exception{
        var rig=load();
        var body=mesh().groups().get(0);
        assertEquals("body",body.name());
        rig.pose(new InkDragonSpine(),90,0,0,0,false);
        for(int lod=0;lod<3;lod++){
            var m=InkDragonTopology.build(body,lod);
            var ids=rig.weights(lod,m.vertices());
            var v=new Vector3f();
            for(int i=0;i<m.vertices();i++){
                v.set(m.xyz()[i*3],m.xyz()[i*3+1],m.xyz()[i*3+2]);
                rig.skin(ids[i]).transformPosition(v);
                var origin=rig.frame(ids[i]);
                assertTrue(v.distance(origin.m30(),origin.m31(),origin.m32())<6.4f);
            }
        }
    }
    @Test void extendsInCruiseAndFollowsTheTurnWithoutStretching()throws Exception{
        var rig=load();var path=new InkDragonSpine();
        for(int i=0;i<=450;i++)path.record(i,new Vec3(-1.55*i,0,0),90);
        rig.pose(path,90,450,0,0,false);
        assertTrue(rig.frame(rig.count()-1).m30()>91,"tail must leave the old coiled envelope");
        float z=rig.frame(420).m32();
        rig.pose(path,90,480,0,0,false);
        assertTrue(Math.abs(z-rig.frame(420).m32())>.2);
        for(int i=1;i<=80;i++){
            double a=i*.022;
            path.record(i+450,new Vec3(-697.5-70*Math.sin(a),0,70*(Math.cos(a)-1)),90+(float)Math.toDegrees(a));
        }
        rig.pose(path,190.84f,530,.5f,.24f,false);
        assertTrue(Math.abs(rig.frame(400).m32())>38,"tail must trail the previous heading");
        for(int i=1;i<rig.count();i++){
            var a=rig.frame(i-1);var b=rig.frame(i);
            assertEquals(100.8384/512,new Vector3f(a.m30(),a.m31(),a.m32()).distance(b.m30(),b.m31(),b.m32()),.00002);
            assertEquals(1,rig.skin(i).determinant(),.003);
        }
        rig.pose(path,90,530,0,0,true);
        for(int i=0;i<rig.count();i++)assertEquals(new Matrix4f(),rig.skin(i));
    }
    @Test void darkAndSilverStayInOneBoundedBatch()throws Exception{
        var rig=load();
        rig.pose(new InkDragonSpine(),90,5,0,0,false);
        var lights=new InkDragonRadiance();
        for(var g:mesh().groups())lights.capture(g.name(),new Matrix4f().translate(0,0,-400).scale(6));
        int[] count=new int[2];
        lights.draw(rig,(x,y,z,c,a,u,v)->{
            assertTrue(Float.isFinite(x+y+z)&&a>=0&&a<=1);
            count[(int)c]++;
        },5,1,1);
        assertTrue(count[0]>800&&count[1]>800);
        assertTrue(count[0]+count[1]<9200);
        assertEquals(0,(count[0]+count[1])%4);
    }
    @Test void rejectsInvalidData(){
        assertThrows(IOException.class,()->new InkDragonRig(new ByteArrayInputStream(new byte[16])));
    }
}
