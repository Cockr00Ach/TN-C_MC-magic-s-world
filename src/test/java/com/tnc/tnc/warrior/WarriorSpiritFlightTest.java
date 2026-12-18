package com.tnc.tnc.warrior;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static com.tnc.tnc.warrior.WarriorLineMotifs.Motif.*;
import static org.junit.jupiter.api.Assertions.*;

class WarriorSpiritFlightTest {
    @Test void dragonCirclesOnceAndThenAdvancesAlongAim() {
        Vec3 aim = new Vec3(0,0,1);
        assertEquals(1.65, WarriorSpiritFlight.path(DRAGON,aim,4).x,1e-6);
        assertEquals(-1.65, WarriorSpiritFlight.path(DRAGON,aim,8).z,1e-6);
        assertEquals(-1.65, WarriorSpiritFlight.path(DRAGON,aim,12).x,1e-6);
        assertEquals(WarriorSpiritFlight.path(DRAGON,aim,0),WarriorSpiritFlight.path(DRAGON,aim,16));
        assertEquals(16.65,WarriorSpiritFlight.path(DRAGON,aim,36).z,1e-6);
    }
    @Test void motionMatchesFlight() {
        assertEquals(12,WarriorSpiritFlight.poseTime(16));
        assertEquals(25,WarriorSpiritFlight.poseTime(36));
    }
    @Test void fastCrossingHitsBetweenTicks() {
        AABB box = new AABB(-.1,0,1,.1,1,1.2);
        assertTrue(WarriorSpiritFlight.intersects(box,new Vec3(0,.5,0),new Vec3(0,.5,3)));
        assertFalse(WarriorSpiritFlight.intersects(box,new Vec3(1,.5,0),new Vec3(1,.5,3)));
    }
    @Test void allAnimalLaunchesAreContinuousEvenAtVerticalAim() {
        for (var kind:WarriorLineMotifs.Motif.values()) {
            for (var aim:java.util.List.of(new Vec3(0,1,0),new Vec3(1,-1,1).normalize())) {
                var before=WarriorSpiritFlight.path(kind,aim,15.999);
                var release=WarriorSpiritFlight.path(kind,aim,16);
                assertTrue(before.distanceTo(release)<.002,kind.name());
                assertTrue(WarriorSpiritFlight.path(kind,aim,36).subtract(release).dot(aim)>6);
            }
        }
    }
    @Test void launchSpineIsStraightAndSizeTracksTempering() {
        assertEquals(3f,WarriorLineMotifs.flightScale(0));
        assertEquals(5.5f,WarriorLineMotifs.flightScale(5000));
        assertEquals(8f,WarriorLineMotifs.flightScale(10000));
        var dragon=WarriorLineMotifs.flightModel(DRAGON);
        assertTrue(dragon.plates().size()<=600);
        for (var p:dragon.strokes().get(0).points()) {
            assertEquals(0,WarriorLineMotifs.flightPose(DRAGON,0,p,12,false).x,1e-6);
        }
        for (var kind:WarriorLineMotifs.Motif.values()) {
            for (var plate:WarriorLineMotifs.flightModel(kind).plates()) {
                for(var point:plate.points()) {
                    var v=WarriorLineMotifs.flightPose(kind,plate.group(),point,17,false);
                    assertTrue(Double.isFinite(v.lengthSqr()),kind.name());
                }
            }
        }
    }
    @Test void cooldownIsPerPlayerAndExpiresAtExactlyTenSeconds() {
        var player = new net.minecraft.nbt.CompoundTag();
        assertTrue(WarriorSpiritFlight.ready(player, 0));
        WarriorSpiritFlight.started(player, 50);
        assertFalse(WarriorSpiritFlight.ready(player, 50));
        assertFalse(WarriorSpiritFlight.ready(player.copy(), 249));
        assertTrue(WarriorSpiritFlight.ready(new net.minecraft.nbt.CompoundTag(), 51));
        assertTrue(WarriorSpiritFlight.ready(player, 250));
    }
}
