package com.tnc.tnc.warrior;

import com.tnc.tnc.warrior.WarriorLineMotifs.Motif;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpiritMotionTest {
    @Test void everyAnimalMovesDuringItsFlight(){
        for(Motif kind:Motif.values()){
            if(kind==Motif.GUAN_YU)continue;
            var p=new Vec3(.28,.48,-1.1);
            boolean changed=false;
            for(int i=0;i<=25;i++){
                double beat=SpiritMotion.beat(kind,i,false);
                assertTrue(beat>=0 && beat<=1,kind.name());
                Vec3 v=SpiritMotion.body(kind,p,i,false);
                assertTrue(Double.isFinite(v.lengthSqr()));
                changed|=v.distanceTo(p)>.01;
            }
            assertTrue(changed,kind.name());
        }
    }
    @Test void dragonHeadAndFlightAxisStayLocked(){
        for(int age=12;age<=25;age++){
            Vec3 head=new Vec3(0,.1,.5);
            assertEquals(head,SpiritMotion.body(Motif.DRAGON,head,age,false));
        }
    }
}
