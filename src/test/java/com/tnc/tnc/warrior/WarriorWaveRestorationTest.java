package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.client.WarriorWaveVisual;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorWaveRestorationTest {
    @Test void offensiveFinishersHaveWavesButGuardBreakersAndEvasionDoNot() {
        for(var s:WarriorCombos.all()) {
            if(s.family()==WarriorWeaponFamily.BOW || s.slot()==1 || s.slot()==2 || s.backsteps())assertNull(WarriorWaves.specFor(s),s.id());
            else assertNotNull(WarriorWaves.specFor(s),s.id());
        }
    }
    @Test void airCrescentHasVisibleWidthFromCastersDirectionAndAgeStartsOnReceipt() {
        var span=WarriorWaveVisual.span(new Vec3(1,0,0),new Vec3(0,1,0),1.3,false);
        assertEquals(1.3,span.x,1e-8);assertTrue(span.y>.4);
        Vec3 dir=new Vec3(0,0,1);
        var outer=WarriorWaveVisual.point(Vec3.ZERO,dir,span,0,0,false);
        var inner=WarriorWaveVisual.point(Vec3.ZERO,dir,span,0,.32,false);
        assertEquals(.32,Math.abs(outer.y-inner.y),1e-8,"The face needs screen height, not merely flight-axis depth");
        assertEquals(.5,WarriorWaveVisual.age(1000,1000,.5f));
        assertEquals(0,WarriorWaveVisual.age(0,1000,0));
    }

    @Test void advancedFinishersUseDistinctFlyingQiFormations() {
        var high=WarriorCombos.bySlot(WarriorWeaponFamily.LONGSWORD,6);
        assertEquals(3,WarriorWaves.shotPlan(WarriorWaveStyle.SWORD,high).size());
        assertEquals(3,WarriorWaves.shotPlan(WarriorWaveStyle.SPEAR,high).size());
        assertEquals(2,WarriorWaves.shotPlan(WarriorWaveStyle.SCYTHE,high).size());
        assertEquals(1,WarriorWaves.shotPlan(WarriorWaveStyle.SWORD,
                WarriorCombos.bySlot(WarriorWeaponFamily.LONGSWORD,0)).size());
        var sword=WarriorWaves.shotPlan(WarriorWaveStyle.SWORD,high);
        assertTrue(sword.get(1).flight().feather());
        assertEquals(-1,sword.get(1).flight().hand);
        assertEquals(1,sword.get(2).flight().hand);
        assertTrue(sword.get(1).damage()<1);
    }

    @Test void flyingPathsFollowTheCasterAndRespectTheTravelBudget() {
        for(var mode:WarriorQiFlight.values()){
            assertEquals(mode,WarriorQiFlight.unpack(mode.pack(0x19b4e5)));
            assertEquals(0x19b4e5,mode.pack(0x19b4e5)&0xffffff);
            var origin=new Vec3(2,3,4);
            for(double yaw:new double[]{0,.7,Math.PI,-1.24}){
                var dir=new Vec3(-Math.sin(yaw),0,Math.cos(yaw));
                var side=new Vec3(-dir.z,0,dir.x);
                double length=16.35;
                var end=WarriorWaves.position(origin,dir,mode,999,length);
                var mid=WarriorWaves.position(origin,dir,mode,length*.5,length);
                if(mode.returning()) {
                    assertEquals(0,end.distanceTo(origin),1e-8);
                    assertTrue(mid.subtract(origin).dot(dir)>7);
                } else {
                    assertEquals(length,end.subtract(origin).dot(dir),1e-8);
                }
                if(mode.feather()){
                    assertEquals(0,end.subtract(origin).dot(side),1e-8);
                    assertTrue(mid.y>origin.y+1);
                }
                if(mode==WarriorQiFlight.CROSS_LEFT || mode==WarriorQiFlight.CROSS_RIGHT){
                    assertTrue(WarriorWaves.position(origin,dir,mode,3,length).subtract(origin).dot(side)*mode.hand>1);
                    assertTrue(mid.subtract(origin).dot(side)*mode.hand<-1);
                }else if(mode.hand!=0)assertTrue(mid.subtract(origin).dot(side)*mode.hand>.8);
                for(double d=0;d<=length;d+=.25){
                    var p=WarriorWaves.position(origin,dir,mode,d,length);
                    var q=WarriorWaves.position(origin,dir,mode,d+.25,length);
                    assertTrue(Double.isFinite(p.lengthSqr()) && q.distanceTo(p)<.5,mode.name());
                }
            }
        }
    }

    @Test void actualWeaponMoveSetsKeepDefenseAndEvasionFreeOfProjectiles() {
        for(var entry:WarriorWeaponRanks.catalogue()){
            var id="tnc:"+entry.id();
            var style=WarriorWaveStyle.select(entry.id(),entry.branch().name()).style();
            var family=switch(entry.branch()){
                case HALBERD,SPEAR -> WarriorWeaponFamily.SPEAR;
                case SCYTHE,GREATSWORD -> WarriorWeaponFamily.GREATSWORD;
                case HAMMER -> WarriorWeaponFamily.HAMMER;
                case LONGSWORD -> WarriorWeaponFamily.LONGSWORD;
                case BOW -> WarriorWeaponFamily.BOW;
            };
            for(var skill:WarriorCombos.forRank(family,entry.rank())){
                var actual=WarriorPerformance.forId(skill,id);
                var shots=WarriorWaves.shotPlan(style,actual);
                if(actual.slot()<3 || WarriorWaves.specFor(actual)==null){
                    assertEquals(1,shots.size(),id);
                    assertEquals(WarriorQiFlight.WAVE,shots.get(0).flight());
                } else if(style==WarriorWaveStyle.SWORD){
                    assertEquals(3,shots.size(),id);
                    if(actual.slot()==3)assertEquals(WarriorQiFlight.JIAN,shots.get(0).flight());
                }
            }
        }
    }
}
