package com.tnc.tnc.warrior.client;

import com.tnc.tnc.warrior.WarriorAnimation;
import com.tnc.tnc.warrior.WarriorWavePacket;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorQiMeshTest {
    @Test void launchCarriesTheAnimationWithoutChangingTheFlight() {
        var packet=new WarriorWavePacket(ResourceLocation.fromNamespaceAndPath("minecraft","overworld"),
                Vec3.ZERO,new Vec3(0,0,1),false,.95,5,1,0xcceeff,0x2288aa,80,WarriorAnimation.SWORD_BREAKER);
        var bytes=new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.encode(bytes);
            assertEquals(packet,WarriorWavePacket.decode(bytes));
            bytes.clear();
            packet.encode(bytes);
            bytes.setByte(bytes.writerIndex()-1,255);
            assertThrows(DecoderException.class,()->WarriorWavePacket.decode(bytes));
        } finally {bytes.release();}
    }
    @Test void bothPassesStayFiniteAndQuadAlignedAtEveryAge() {
        for(var shape:WarriorQiMesh.Form.values())for(boolean near:new boolean[]{true,false})
            for(double t=0;t<shape.ticks;t+=.5){
                int[] counts={0,0};
                new WarriorQiMesh((glow,p,c,a)->{
                    assertTrue(Double.isFinite(p.x()+p.y()+p.z()));
                    assertTrue(a>=0&&a<=1);
                    counts[glow?1:0]++;
                },(x,z)->0,near,t,.92,0xddffff,0x4488cc).draw(shape,1);
                for(int count:counts){assertTrue(count>0);assertEquals(0,count%4);}
                assertTrue(counts[0]+counts[1]<(near?3800:1300));
            }
    }
    @Test void silhouetteAndHandednessAreReadableFromBehind() {
        for(var shape:WarriorQiMesh.Form.values()) for(int sign:new int[]{1,-1}){
            double[] ext={0,0,0};
            new WarriorQiMesh((g,p,c,a)->{
                if(a<.05)return;
                ext[0]=Math.max(ext[0],Math.abs(p.x()));
                ext[1]=Math.max(ext[1],p.y());
                ext[2]+=a*p.x()*(p.y()-1);
            },(x,z)->0,true,5,1,0xffffff,0x55bbff).draw(shape,sign);
            switch(shape){
                case VERTICAL -> assertTrue(ext[1]>3 && ext[0]<1.8);
                case SWEEP -> assertTrue(ext[0]>1.8 && ext[1]<1.8);
                case CUT -> assertTrue(ext[2]*sign>0);
                case CRESCENT -> assertTrue(ext[0]>1.7 && ext[1]>1.2);
                case QUAKE -> assertTrue(ext[0]>1.7 && ext[1]>.7);
            }
        }
    }
    @Test void horizontalEdgeKeepsThicknessWhenLookingDownFromAbove() {
        for(double pitch:new double[]{0,.16,.32,.60}){
            double[] bounds={Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY};
            new WarriorQiMesh((glow,p,c,a)->{
                if(glow || a<.22 || Math.abs(p.x())>.11)return;
                double height=p.y()*Math.cos(pitch)+p.z()*Math.sin(pitch);
                bounds[0]=Math.min(bounds[0],height);
                bounds[1]=Math.max(bounds[1],height);
            },(x,z)->0,true,3,1,0xffffff,0x48aaff).draw(WarriorQiMesh.Form.SWEEP,1);
            assertTrue(bounds[1]-bounds[0]>.12, "edge-on at pitch "+pitch);
        }
    }
    @Test void noFissuresOrRubbleOverEmptySpace() {
        new WarriorQiMesh((g,p,c,a)->fail("No terrain"),(x,z)->Double.NaN,true,10,1,0,0)
                .draw(WarriorQiMesh.Form.QUAKE,1);
    }

    @Test void cinematicMovesFromFaceToBehindAndFramesTheStrike(){
        for(boolean heavy:new boolean[]{true,false}){
            var start=WarriorCinematicShot.at(0,heavy);
            assertTrue(start.depth()>0 && start.fov()<45);
            for(int i=1;i<=96;i++){
                var shot=WarriorCinematicShot.at(i,heavy);
                assertTrue(Math.abs(shot.roll())<=12);
                assertTrue(Math.hypot(shot.depth()-start.depth(),shot.side()-start.side())<1);
                start=shot;
            }
            var hit=WarriorCinematicShot.at(86,heavy);
            assertTrue(hit.depth()<-5 && hit.fov()>80);
            assertTrue(heavy?hit.height()>5:hit.aimHeight()>3);
        }
    }

    @Test void templeAndMountainHaveFiniteBoundedVertexStreams(){
        for(boolean near:new boolean[]{true,false})for(boolean gate:new boolean[]{true,false})
            for(double age=8;age<=96;age+=.5){
                int[] counts={0,0};
                var mesh=new WarriorHeavenMesh((g,p,rgb,a)->{
                    assertTrue(Double.isFinite(p.x()+p.y()+p.z()));
                    assertTrue(a>=0 && a<=1);
                    counts[g?1:0]++;
                },age,near);
                if(gate)mesh.gate();else mesh.mountain();
                for(int count:counts)assertTrue(count>0 && count%4==0);
                assertTrue(counts[0]+counts[1]<5000);
            }
    }
}
