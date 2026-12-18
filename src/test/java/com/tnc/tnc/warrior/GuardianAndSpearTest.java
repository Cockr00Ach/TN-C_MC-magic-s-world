package com.tnc.tnc.warrior;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.warrior.WarriorLineMotifs.Motif.GUAN_YU;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;

class GuardianAndSpearTest {
    @Test void guardianHasSeparateBladeSilkAndBeard(){
        var model=WarriorLineMotifs.flightModel(GUAN_YU);
        assertTrue(model.plates().stream().anyMatch(f->f.opacity()>.8f));
        assertTrue(model.plates().stream().noneMatch(f->f.group()==0 &&
            f.points().stream().allMatch(v->v.y<1.72)));
        assertTrue(model.strokes().stream().anyMatch(s->s.color()==0xfff6dd));
        for(int group=1;group<=3;group++){
            int g=group;
            assertTrue(model.strokes().stream().filter(s->s.group()==g).flatMap(s->s.points().stream())
                .anyMatch(p->WarriorLineMotifs.pose(GUAN_YU,g,p,.15).distanceTo(WarriorLineMotifs.pose(GUAN_YU,g,p,.67))>.04));
        }
    }
    @Test void theShaftRestsInThePalmBetweenCollars() throws Exception {
        var root=Path.of("src/main/resources/assets/tnc/models");
        var item=JsonParser.parseString(Files.readString(root.resolve("item/wind_relic_spear.json"))).getAsJsonObject();
        double z=item.getAsJsonArray("tnc_grip").get(2).getAsDouble();
        for(String hand:new String[]{"righthand","lefthand"}){
            var display=item.getAsJsonObject("display").getAsJsonObject("thirdperson_"+hand);
            double y=display.getAsJsonArray("translation").get(1).getAsDouble()+(z-8)*display.getAsJsonArray("scale").get(2).getAsDouble();
            assertEquals(-2,y,.001);
        }
        var shaft=JsonParser.parseString(Files.readString(root.resolve("wind/arsenal/spear.json"))).getAsJsonObject();
        for(var e:shaft.getAsJsonArray("elements")){
            var box=e.getAsJsonObject();
            double a=box.getAsJsonArray("from").get(2).getAsDouble(),b=box.getAsJsonArray("to").get(2).getAsDouble();
            if(b-a>.3 || a>10)continue;
            for(double at:new double[]{z,z+6.6})assertTrue(at<a-.5 || at>b+.5);
        }
    }
}
