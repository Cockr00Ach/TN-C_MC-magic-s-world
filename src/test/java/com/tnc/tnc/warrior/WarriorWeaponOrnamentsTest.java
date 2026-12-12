package com.tnc.tnc.warrior;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import com.google.gson.GsonBuilder;
import static org.junit.jupiter.api.Assertions.*;

class WarriorWeaponOrnamentsTest {
    private static final List<String> IDS=WarriorWeaponRanks.catalogue().stream()
            .map(WarriorWeaponRanks.Entry::id).toList();
    @Test void bowDrawIsContinuousAndStopsGrowingAtFullCharge() {
        for(String id:IDS)if(id.endsWith("bow")) {
            var idle=WarriorWeaponOrnaments.build(id,77,true,0);
            var half=WarriorWeaponOrnaments.build(id,77,true,.5);
            var full=WarriorWeaponOrnaments.build(id,77,true,1);
            assertTrue(idle.size()<half.size(),id);
            assertNotEquals(half.get(0),full.get(0),id);
            assertEquals(full,WarriorWeaponOrnaments.build(id,77,true,2),id);
        }
    }
    @Test void ornamentsAreBoundedFiniteVolumesAndAnimateWithoutAccumulating() throws Exception {
        var frames=new LinkedHashMap<String,Object>();
        for(String id:IDS) {
            // The travelling dragons are hidden between passes. Sample during the ascent.
            var first=WarriorWeaponOrnaments.build(id,26,false);
            assertFalse(first.isEmpty(),id);assertTrue(first.size()<160,id);
            assertNotEquals(first,WarriorWeaponOrnaments.build(id,33,false),id+" must move");
            for(double t:new double[]{0,1,23,30,40,55,69,80,10000,100000000})for(boolean active:new boolean[]{false,true}) {
                var boxes=WarriorWeaponOrnaments.build(id,t,active);
                assertTrue(boxes.size()<160,id);
                for(var b:boxes) {
                    assertTrue(Double.isFinite(b.x()+b.y()+b.z()+b.w()+b.h()+b.d()),id);
                    assertTrue(b.w()>0 && b.h()>0 && b.d()>0,id);
                    assertTrue(Math.abs(b.x())<32 && Math.abs(b.y())<32 && Math.abs(b.z())<32,id);
                }
            }
            frames.put(id,List.of(first,WarriorWeaponOrnaments.build(id,33,true)));
        }
        assertTrue(WarriorWeaponOrnaments.build("iron_sword",10,true).isEmpty());
        Path output=Path.of("build/tnc-weapon-ornaments.json");Files.createDirectories(output.getParent());
        Files.writeString(output,new GsonBuilder().setPrettyPrinting().create().toJson(frames));
    }
}
