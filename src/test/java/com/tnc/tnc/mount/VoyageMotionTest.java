package com.tnc.tnc.mount;

import static com.tnc.tnc.mount.VoyageMotion.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.google.gson.JsonParser;
import java.nio.file.*;

class VoyageMotionTest {
    private static void run(VoyageMotion m, int steps, boolean room, boolean allowed) {
        for (int i=0; i<steps; i++)
            m.air(FORWARD|UP,true,false,room,allowed,true,0,0,.5,0);
    }

    @Test void runwayNeedsActualDistanceRoomAndAllowedDimension() {
        var m=new VoyageMotion(true);
        run(m,11,true,true);
        assertFalse(m.flying);
        run(m,2,false,true);
        run(m,2,true,false);
        assertFalse(m.flying);
        m.collision(true,false);
        assertEquals(0,m.run);
        run(m,12,true,true);
        assertEquals(Pose.TAKEOFF,m.pose);
        assertTrue(m.vertical>0);
    }

    @Test void cliffStartAndDismountCancelClimb() {
        var m=new VoyageMotion(true);
        m.air(FORWARD|UP,false,true,true,true,true,0,0,0,0);
        assertTrue(m.flying);
        m.clearPilot();
        for(int i=0;i<15;i++)m.air(0,false,false,true,true,false,0,0,0,0);
        assertTrue(m.vertical<0);
        m.air(0,true,false,true,true,false,0,0,0,0);
        assertEquals(Pose.LAND,m.pose);
        assertFalse(m.flying);
    }

    @Test void diveUsesRealDescentAndDecaysAfterPullUp() {
        var m=new VoyageMotion(true);
        m.flying=true;
        for(int i=0;i<30;i++)m.air(FORWARD,false,false,true,true,true,65,0,0,0);
        assertEquals(0,m.diveExtra);
        for(int i=0;i<30;i++)m.air(FORWARD,false,false,true,true,true,65,.9,0,0);
        assertEquals(1.7,m.speed,1e-6);
        m.air(FORWARD,false,false,true,true,true,0,.9,0,0);
        assertEquals(Pose.TUCKED,m.pose);
        for(int i=0;i<12;i++)m.air(FORWARD,false,false,true,true,true,0,0,0,1);
        assertEquals(Pose.TUCKED,m.pose);
        assertEquals(0,m.vertical,1e-6);
        for(int i=0;i<8;i++){
            m.air(FORWARD|UP,false,false,true,true,true,0,0,0,0);
            assertEquals(Pose.PULL_UP,m.pose);
        }
        for(int i=0;i<40;i++)m.air(FORWARD,false,false,true,true,true,0,0,0,1);
        assertEquals(Pose.BANK_RIGHT,m.pose);
        assertEquals(1.15,m.speed,1e-6);
    }

    @Test void fatigueRequiresReleaseToRecharge() {
        var m=new VoyageMotion(true);
        m.flying=true;
        for(int i=0;i<WING+40;i++)m.air(FORWARD|UP,false,false,true,true,true,0,0,0,0);
        assertEquals(0,m.reserve);
        assertTrue(m.vertical<0);
        for(int i=0;i<40;i++)m.air(0,false,false,true,true,true,0,0,0,0);
        assertEquals(20,m.reserve);
        assertEquals(-m.speed/12,m.vertical,.0001);
    }

    private static void sea(VoyageMotion m,int keys,boolean wet,boolean deep,double yaw) {
        m.swim(keys,wet,true,true,deep,true,0,yaw,0);
    }

    @Test void leapNeedsOpenWaterAndForwardMomentum() {
        var m=new VoyageMotion(false);
        sea(m,UP|FORWARD,true,true,0);
        assertFalse(m.jumped);
        m.speed=.85;
        sea(m,FORWARD,true,true,0);
        sea(m,UP|FORWARD,true,false,0);
        assertFalse(m.jumped);
        sea(m,FORWARD,true,true,0);
        m.swim(UP|FORWARD,true,true,false,true,true,0,0,0);
        assertFalse(m.jumped);
    }

    private static void leap(VoyageMotion m,double error) {
        double height=0,peak=0;
        sea(m,FORWARD,true,true,0);
        for(int i=0;i<20;i++){
            sea(m,i==0?FORWARD|UP:FORWARD,i==0,true,0);
            assertEquals(Pose.LEAP,m.pose);
            height+=m.vertical;
            peak=Math.max(peak,height);
        }
        assertEquals(3.5,peak,1e-6);
        assertEquals(0,height,1e-6);
        for(int i=0;i<4;i++)sea(m,FORWARD,true,true,error);
        assertEquals(Pose.ENTRY,m.pose);
    }

    @Test void entryRequiresFourCleanTicksAndChainsAtMostThreeTimes() {
        var m=new VoyageMotion(false);
        m.speed=.85;
        for(int i=1;i<=4;i++){
            leap(m,0);
            assertEquals(Math.min(i,3),m.streak);
        }
        for(int i=0;i<12;i++)sea(m,FORWARD,true,true,0);
        assertEquals(1.25,m.speed);
        leap(m,31);
        assertEquals(0,m.streak);
        leap(m,0);
        for(int i=0;i<60;i++)sea(m,FORWARD,true,true,0);
        assertEquals(0,m.streak);
    }

    @Test void flickIsEdgeTriggeredAndSharedAirIsFinite() {
        var m=new VoyageMotion(false);
        double angle=0;
        for(int i=0;i<50;i++){
            sea(m,ABILITY,true,true,-5);
            angle+=m.turn;
        }
        assertEquals(-65,angle);
        for(int i=0;i<AIR+2;i++)m.swim(FORWARD,true,false,false,true,false,2,0,0);
        assertEquals(0,m.reserve);
        assertEquals(.45,m.speed);
        sea(m,0,true,true,0);
        assertEquals(12,m.reserve);
        m.clearPilot();
        assertEquals(0,m.previousKeys);
        assertEquals(0,m.turn);
    }

    @Test void everyStateHasItsOwnRigClipAndEgg() throws Exception {
        Path base=Path.of("src/main/resources/assets/tnc");
        for(String id:new String[]{"wind_pterosaur","surf_dolphin"}){
            var animations=JsonParser.parseString(Files.readString(base.resolve("animations/mount/"+id+".animation.json")))
                    .getAsJsonObject().getAsJsonObject("animations");
            for (Pose p : VoyageKind.of(id).clips) {
                assertTrue(animations.has("animation."+id+"."+p.name().toLowerCase(java.util.Locale.ROOT)),p.name());
            }
            assertTrue(Files.isRegularFile(base.resolve("geo/mount/"+id+".geo.json")));
            assertTrue(Files.isRegularFile(base.resolve("textures/entity/mount/"+id+".png")));
            assertTrue(Files.isRegularFile(base.resolve("models/item/"+id+"_spawn_egg.json")));
        }
    }
}
