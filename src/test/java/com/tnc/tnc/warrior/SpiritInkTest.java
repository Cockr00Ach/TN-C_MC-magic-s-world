package com.tnc.tnc.warrior;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SpiritInkTest {
    @Test void everyAnimalIsAnOpenAnimatedDrawing(){
        for(var kind:WarriorLineMotifs.Motif.values()){
            if(kind==WarriorLineMotifs.Motif.GUAN_YU)continue;
            var m=WarriorLineMotifs.flightModel(kind);
            assertTrue(m.plates().isEmpty(),kind.name());
            assertTrue(m.strokes().size()>=10,kind.name());
            assertTrue(m.strokes().stream().mapToInt(s->s.points().size()).sum()<1100,kind.name());
            for(var stroke:m.strokes())for(var p:stroke.points())for(int tick=0;tick<=25;tick++){
                var q=WarriorLineMotifs.flightPose(kind,stroke.group(),p,tick,false);
                assertTrue(Double.isFinite(q.lengthSqr()) && q.length()<7,kind.name());
            }
        }
    }
}
