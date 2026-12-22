package com.tnc.tnc.mount;

import static com.tnc.tnc.mount.VoyageMotion.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class RiderControlsTest {
    @Test void controlsAreRelativeToViewAtEveryHeading() {
        for (int yaw=-180; yaw<=180; yaw+=15) {
            var f = RiderControls.direction(yaw,1,0);
            var left = RiderControls.direction(yaw,0,-1);
            var right = RiderControls.direction(yaw,0,1);
            var back = RiderControls.direction(yaw,-1,0);
            assertEquals(0,f.x()*right.x()+f.z()*right.z(),1e-6);
            assertEquals(1,f.x()*right.z()-f.z()*right.x(),1e-6);
            assertEquals(-left.x(),right.x(),1e-6);
            assertEquals(-left.z(),right.z(),1e-6);
            assertEquals(-f.x(),back.x(),1e-6);
            assertEquals(-f.z(),back.z(),1e-6);
        }
        assertEquals(-1,RiderControls.direction(0,0,1).x());
        assertEquals(-1,RiderControls.direction(90,0,1).z());
    }

    @Test void flightAndCrabHaveDistinctLateralAndReverseCommands() {
        for (int key : new int[]{LEFT,RIGHT,BACK,LEFT|RIGHT,FORWARD|BACK}) {
            var bird=new ExpeditionMotion(VoyageKind.HUMMINGBIRD);
            bird.flying=true;
            var crab=new ExpeditionMotion(VoyageKind.CRAB);
            for(int i=0;i<10;i++){
                bird.bird(key,false,true,true,true);
                crab.crab(key,true,true,false,true,true);
            }
            for(var m:new ExpeditionMotion[]{bird,crab}){
                assertEquals(key==BACK?-1:0, (int)Math.signum(m.speed));
                assertEquals(key==RIGHT?1:key==LEFT?-1:0,(int)Math.signum(m.lateral));
            }
        }
    }

    @Test void griffinReversesOnTheGroundAndInFlight() {
        var m = new ExpeditionMotion(VoyageKind.GRIFFIN);
        for(int i=0;i<10;i++) m.griffin(BACK,true,true,true,true,0);
        assertEquals(-.23,m.speed,1e-7);
        assertEquals(Pose.WALK,m.pose);
        m.flying=true;
        for(int i=0;i<10;i++) m.griffin(BACK,false,true,true,true,0);
        assertEquals(-.28,m.speed,1e-7);
        for(int i=0;i<10;i++) m.griffin(BACK|FORWARD,false,true,true,true,0);
        assertEquals(0,m.speed);
    }

    @Test void pitchControlsDivingAndPullUpWithoutAbilityKey() {
        var m = new VoyageMotion(true);
        m.flying=true;
        m.air(FORWARD,false,false,true,true,true,14,0,0,0);
        assertFalse(m.diving);
        for(int i=0;i<30;i++) m.air(FORWARD,false,false,true,true,true,0,0,0,0);
        assertEquals(1.15,m.speed,1e-6);
        for(int i=0;i<30;i++) m.air(FORWARD,false,false,true,true,true,62,.85,0,0);
        assertEquals(1.70,m.speed,1e-6);
        assertTrue(m.vertical<0);
        m.air(FORWARD,false,false,true,true,true,10,.5,0,0);
        assertTrue(m.diving);
        int before=m.reserve;
        for(int i=0;i<8;i++) m.air(FORWARD,false,false,true,true,true,-35,0,0,0);
        assertTrue(m.vertical>0);
        assertEquals(before-8,m.reserve);
        assertEquals(Pose.PULL_UP,m.pose);
        m.air(FORWARD|DOWN,false,false,true,true,true,-65,0,0,0);
        assertFalse(m.pitchingUp);
        assertFalse(m.diving);
    }

    @Test void wingsOpenOnGlideAndOrdinaryClimbsDoNotRestartTheFold() {
        var m = new VoyageMotion(true);
        m.flying = true;
        m.air(FORWARD,false,false,true,true,true,-30,0,0,0);
        assertEquals(Pose.FLIGHT,m.pose);
        m.air(FORWARD,false,false,true,true,true,55,0,0,0);
        assertEquals(Pose.DIVE,m.pose);
        m.air(FORWARD,false,false,true,true,true,0,.5,0,0);
        assertEquals(Pose.TUCKED,m.pose);
        assertEquals(Pose.TUCKED, VoyageKind.pose(VoyageKind.pack(m.pose,m.reserve,0,0,false)));
        m.air(0,false,false,true,true,true,0,0,0,0);
        assertEquals(Pose.GLIDE,m.pose);
        m.air(FORWARD,false,false,true,true,true,-30,0,0,0);
        assertEquals(Pose.FLIGHT,m.pose);
        m.air(FORWARD,false,false,true,true,true,55,0,0,0);
        m.clearPilot();
        assertFalse(m.wingsTucked);
        for(int i=0;i<10;i++) m.air(FORWARD,false,false,true,true,true,55,.4,0,0);
        assertTrue(m.vertical < 0);
        m.air(FORWARD,true,false,true,true,true,0,0,0,0);
        assertEquals(Pose.LAND,m.pose);
        assertFalse(m.wingsTucked);
    }

    @Test void noFreeClimbOrFlightWhenRiderGone() {
        var m=new VoyageMotion(true);
        m.flying=true;
        m.reserve=0;
        m.air(FORWARD,false,false,true,true,true,-70,0,0,0);
        assertTrue(m.vertical<=0);
        m.air(FORWARD,false,false,true,true,false,60,1,0,0);
        assertFalse(m.diving);
        assertTrue(m.vertical<0);
    }

    @Test void dolphinFlickAndCameraHaveNoFeedbackAtYawSeam() {
        for (int sign:new int[]{-1,1}) {
            var m=new VoyageMotion(false);
            float base=sign*172, camera=base, bias=0;
            double total=0;
            for(int i=0;i<8;i++){
                m.swim(ABILITY,true,true,true,true,true,0,0,sign);
                assertEquals(0,m.steering);
                assertEquals(base,RiderControls.steeringYaw(camera,bias),1e-4);
                camera=RiderControls.wrap(camera+(float)m.turn);
                bias=RiderControls.wrap(bias+(float)m.turn);
                total+=m.turn;
            }
            assertEquals(sign*65,total);
            assertEquals(0,RiderControls.wrap(base+bias-camera),1e-4);
            for(int i=0;i<10;i++)m.swim(0,true,true,true,true,true,0,0,sign);
            assertEquals(sign*4.5,m.steering);
            m.clearPilot();
            assertEquals(0,m.steering);
            assertEquals(0,m.turn);
        }
    }

    @Test void dolphinStopsSinkingAndUpDoesNotTriggerLeapUnderwater() {
        var m=new VoyageMotion(false);
        m.speed=.8;
        for(int i=0;i<10;i++)m.swim(DOWN,true,false,true,true,false,1,0,0);
        assertTrue(m.vertical<0);
        for(int i=0;i<10;i++)m.swim(0,true,false,true,true,false,1,0,0);
        assertEquals(0,m.vertical,1e-7);
        m.speed=.85;
        m.swim(FORWARD|UP,true,true,true,true,false,.25,0,0);
        assertFalse(m.jumped);
        assertTrue(m.vertical>0);
    }

    @Test void fullChargePersistsUntilRelease() {
        assertFalse(RiderControls.holdJump(9,true));
        for(int tick=10;tick<=500;tick++) assertTrue(RiderControls.holdJump(tick,true));
        assertFalse(RiderControls.holdJump(-10,false));
        assertFalse(RiderControls.holdJump(10,false));
    }

    @Test void oldSavesKeepTheirFractionAndBarsFit() {
        for (var k:VoyageKind.values()){
            int old=k.originalCapacity();
            assertEquals(k.capacity,RiderControls.restore(old,old,k.capacity));
            assertEquals(k.capacity/2,RiderControls.restore(old/2,old,k.capacity));
            assertEquals(0,RiderControls.restore(-5,old,k.capacity));
            assertEquals(k.capacity,RiderControls.restore(k.capacity+9,k.capacity,k.capacity));
        }
        assertEquals(240,RiderControls.restore(180,360,480));
        assertEquals(108,RiderControls.barWidth(84,150));
        assertEquals(95,RiderControls.barWidth(84,95));
        assertFalse(RiderControls.valid(Float.NaN,0));
        assertFalse(RiderControls.valid(0,Float.POSITIVE_INFINITY));
        assertFalse(RiderControls.valid(0,91));
        assertTrue(RiderControls.valid(-180,90));
    }
}
