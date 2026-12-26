package com.tnc.tnc.world.ink;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class InkDragonCombatRulesTest {
    @Test void beamDistancesAreClampedToSegment(){
        assertEquals(0,InkDragonCombatRules.segmentDistanceSquared(new Vec3(5,0,0),Vec3.ZERO,new Vec3(10,0,0)),1e-8);
        assertEquals(25,InkDragonCombatRules.segmentDistanceSquared(new Vec3(15,0,0),Vec3.ZERO,new Vec3(10,0,0)),1e-8);
        assertEquals(9,InkDragonCombatRules.segmentDistanceSquared(new Vec3(5,3,0),Vec3.ZERO,new Vec3(10,0,0)),1e-8);
        assertEquals(4,InkDragonCombatRules.segmentDistanceSquared(new Vec3(0,2,0),Vec3.ZERO,Vec3.ZERO),1e-8);
    }
    @Test void hitVolumeCoversAuthoredHeadAndTailButStaysBounded(){
        var box=InkDragonCombatRules.hitBounds(Vec3.ZERO,0,false);
        double midY=(box.minY+box.maxY)/2,midZ=(box.minZ+box.maxZ)/2;
        assertTrue(box.contains(new Vec3(box.minX+1,midY,midZ)),"head side must be pickable");
        assertTrue(box.contains(new Vec3(box.maxX-1,midY,midZ)),"tail side must be pickable");
        assertFalse(box.contains(new Vec3(0,200,0)),"do not turn culling into an infinite hitbox");
    }
}
