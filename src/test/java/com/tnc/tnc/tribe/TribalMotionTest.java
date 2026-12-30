package com.tnc.tnc.tribe;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.tribe.TribalMotion.*;

class TribalMotionTest {
    @Test void strideLooksAlongAllCompassHeadingsAndVerticalSwimmingKeepsYaw(){
        for(int angle=-180;angle<180;angle+=5){
            double rad=Math.toRadians(angle);
            float yaw=yaw(-Math.sin(rad),Math.cos(rad),26);
            assertEquals(1,Math.cos(Math.toRadians(yaw-angle)),1e-5);
        }
        assertEquals(73,yaw(0,0,73));
    }

    @Test void arrowsThatAreMovingAwayOrOffCourseDoNotCauseDodges(){
        assertNull(evade(10,0,-2,0,1));
        assertNull(evade(10,7,2,0,1));
        assertNull(evade(5,0,0,0,1));
        assertNull(evade(30,0,1,0,1));
        assertEquals(new Step(0.0,-1.0),evade(12,-1,2,0,1));
        assertTrue(evade(12,1,2,0,-1).z()>0);
    }

    @Test void orbitChangesSideClosesAtRangeAndAvoidsTheHorse(){
        var left=choose(0,0,13,0,0,0,24,1,13,false,null);
        var right=choose(0,0,13,0,0,0,24,-1,13,false,null);
        assertEquals(-left.z(),right.z(),1e-7);
        assertTrue(left.z()>.325);
        assertTrue(choose(0,0,2,0,0,0,24,1,13,false,null).x()<0);
        assertTrue(choose(0,0,22,0,0,0,24,1,13,false,null).x()>0);
        assertTrue(choose(0,0,13,0,0,0,24,1,13,true,new Step(0,1)).z()>left.z());
    }

    @Test void fullDuelKeepsTheShooterInsideEvenOnCornerDodges(){
        for(int sx:new int[]{-1,1})for(int sz:new int[]{-1,1}){
            double x=23*sx,z=23*sz;
            for(int tick=0;tick<1800;tick++){
                double a=tick*.035;
                Step step=choose(x,z,23*Math.sin(a)-x,23*Math.cos(a)-z,
                    .8*Math.cos(a),-.8*Math.sin(a),24,(tick/24)%2==0?1:-1,9+tick%9,
                    tick%40<10,tick%30<6?new Step(sx,0):null);
                x+=step.x();z+=step.z();
                assertTrue(ArcheryRules.inField(x,z,23.5));
                assertTrue(Math.hypot(step.x(),step.z())<=.571);
            }
        }
    }
}
