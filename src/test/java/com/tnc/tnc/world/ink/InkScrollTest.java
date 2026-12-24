package com.tnc.tnc.world.ink;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.world.ink.InkScrollRules.*;

class InkScrollTest {
    @Test void markedAreaHasThreeReachableIslandsAndAFreeOutside(){
        for(int phase=1;phase<=3;phase++){
            assertTrue(exposed(phase,0,0));
            assertFalse(exposed(phase,RADIUS+.01,0));
            for(int i=0;i<3;i++){
                Vec3 at=island(phase,i);
                assertFalse(exposed(phase,at.x,at.z));
                assertFalse(exposed(phase,at.x+ISLAND-.01,at.z));
                assertTrue(exposed(phase,at.x+ISLAND+.01,at.z));
                assertTrue(at.length()-ISLAND<WARNING*.15);
            }
        }
    }
    @Test void stainAndGroundFadeAreBounded(){
        assertTrue(stain(0,1)>0);
        assertEquals(40,stain(0,10000));
        assertEquals(100,stain(98,12));
        for(int phase=0;phase<=3;phase++)assertTrue(paper(3,phase)<paper(28,phase)&&paper(28,phase)<paper(80,phase));
        assertTrue(paper(80,1)<paper(80,2)&&paper(80,2)<paper(80,3));
    }
    @Test void curvedSpineKeepsHeadAndSegmentLengthAndResetsAcrossTeleports(){
        var spine=new InkDragonSpine();
        for(int i=0;i<250;i++){
            double a=i*.021;
            spine.record(i,new Vec3(64*Math.cos(a),3,64*Math.sin(a)),(float)Math.toDegrees(a));
        }
        float[][] w=spine.sample(249,(float)Math.toDegrees(249*.021),false,1);
        assertEquals(0,w[0][448],.001);
        assertEquals(0,w[2][448],.001);
        assertTrue(Math.abs(w[2][1456])>10);
        for(int i=449;i<=1520;i++){
            double length=Math.hypot(1/16.+w[2][i]-w[2][i-1],w[0][i]-w[0][i-1]);
            assertTrue(length>.018&&length<.115,"section "+i+" length="+length);
        }
        spine.record(250,new Vec3(0,0,800),0);
        assertEquals(0,spine.sample(250,0,false,1)[2][1456],.01);
        var rest=spine.sample(251,0,true,1);
        for(var channel:rest)for(float n:channel)assertEquals(0,n,.0001);
    }
    @Test void crossingNorthDoesNotWhipTheTail(){
        assertEquals(Math.toRadians(2),InkDragonSpine.wrap(Math.toRadians(-358)),1e-6);
        var spine=new InkDragonSpine();spine.record(10,Vec3.ZERO,179);spine.record(11,new Vec3(0,0,-1),-179);
        assertTrue(Math.abs(spine.turn())<.03);
    }
}
