package com.tnc.tnc.equipment;

import com.tnc.tnc.equipment.WarriorRaiment.*;
import com.tnc.tnc.warrior.WarriorWaveStyle;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WarriorRaimentTest {
    @Test void everyWeaponHasThreeForgeChoices() {
        for (var style:WarriorWaveStyle.values())
            assertTrue(Arrays.stream(School.values()).filter(s->s.dropTier()==0 && s.element==null && s.accepts(style)).count()>=3,style.name());
    }
    @Test void catalogIsUniqueAndBossOnlySetsHaveOneSourcePerPart() {
        Set<String> ids=new HashSet<>();
        for (var pattern:WarriorRaiment.PATTERNS) for (boolean boots:new boolean[]{false,true}) {
            assertTrue(ids.add(boots ? pattern.hatId() : pattern.id(false)));
            if (pattern.school().dropTier()>0) {
                assertEquals(pattern.school().dropTier(),pattern.tier());
                assertFalse(WarriorRaimentDrops.source(pattern.school(),boots).isBlank());
            }
        }
        assertEquals(102,ids.size());
        assertEquals(8,WarriorRaimentDrops.TABLE.size());
        assertTrue(WarriorRaimentDrops.TABLE.keySet().stream().noneMatch(id->id.startsWith("tnc:")));
    }
    @Test void everyElementHasOneCraftedSetForEveryWeapon() {
        var elements=EnumSet.noneOf(com.tnc.tnc.magic.Element.class);
        for (var pattern:WarriorRaiment.PATTERNS) {
            var school=pattern.school();
            if(school.element==null)continue;
            elements.add(school.element);
            assertEquals(school.element.id(),school.key());
            assertEquals(0,school.dropTier());
            assertEquals(20,school.power(pattern.tier()));
            assertTrue(school.passive(pattern.tier()).contains(school.element.cn()+"元素"));
            for(var style:WarriorWaveStyle.values())assertTrue(school.accepts(style));
        }
        assertEquals(EnumSet.allOf(com.tnc.tnc.magic.Element.class),elements);
        for (var element:com.tnc.tnc.magic.Element.values())
            assertEquals(1,WarriorRaiment.PATTERNS.stream().filter(p->p.school().element==element).count());
    }
    @Test void mixedGradesAndSchools() {
        for (var body:WarriorRaiment.PATTERNS) {
            assertEquals(0,WarriorRaiment.paired(body,null));
            for (var boot:WarriorRaiment.PATTERNS)
                assertEquals(body.school()==boot.school()?Math.min(body.tier(),boot.tier()):0,WarriorRaiment.paired(body,boot));
        }
    }
}
