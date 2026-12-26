package com.tnc.tnc.client;

import com.tnc.tnc.magic.fire.TitanTiming;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static com.tnc.tnc.boss.fire.FlameTitanMotion.*;
import static org.junit.jupiter.api.Assertions.*;

class FlameTitanTest {
    @Test void graspAndThrowUseTheRenderedHands(){
        var center=new Vec3(1,65,2);
        for(int t=CATCH;t<=90;t++){
            Vec3 p=world(center,0,hand(GRAB,t,-1).add(0,.43,.51));
            assertEquals(1,p.x,1e-5);
            assertEquals(12.2,p.z,1e-5);
            assertEquals(TitanTiming.grip(pose(GRAB,t)),p.y-65,1e-5);
        }
        assertEquals(16.2,world(Vec3.ZERO,-90,hand(GRAB,BURN,-1).add(0,.43,.51)).y,1e-5);
        assertTrue(world(Vec3.ZERO,-90,orb(RELEASE)).x>15);
        assertTrue(orb(RELEASE).z>orb(24).z+5);
    }
    @Test void jumpingAndMovingOutOfMarkersAvoidDamage(){
        assertFalse(waveHits(IMPACT-1,2,0));
        assertTrue(waveHits(IMPACT+10,15.2,0));
        assertFalse(waveHits(IMPACT+10,15.2,1.1));
        assertFalse(ventHits(WARNING-1,0,0,0));
        assertTrue(ventHits(WARNING,2,7,1));
        assertFalse(ventHits(WARNING,3,0,3));
        assertFalse(ventHits(WARNING,1,14,0));
        assertTrue(1+2*SPACING+WARNING+15<duration(VENTS));
    }
    @Test void validSingleRigAcrossAllMoves(){
        for(int move=REST;move<=VENTS;move++)for(int i=0;i<=duration(move);i+=2){
            int[] count={0};
            var titan=new CinderTitan(move,i,1234+i,(a,b,c,d,rgb,alpha)->{
                if(!Double.isFinite(a.lengthSqr()+b.lengthSqr()+c.lengthSqr()+d.lengthSqr()) || alpha<0 || alpha>1)fail();
                count[0]++;
            });
            titan.body();
            if(move!=RISE)assertTrue(count[0]>9000);
            titan.fire();
            titan.radiance((p,w,h,c,a)->count[0]+=16);
            assertTrue(count[0]<14000);
        }
    }
}
