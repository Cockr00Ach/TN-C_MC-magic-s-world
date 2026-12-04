package com.tnc.tnc.library;

import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.free.ElementalIntent;
import com.tnc.tnc.magic.free.FreeMagicIntent;
import java.util.Arrays;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LibraryCatalogTest {
    @Test void eachRegisteredSpellHasOneFolioWithItsRealCommand() {
        int count = 0;
        for (Element element : Element.values()) {
            var actual = new HashSet<String>();
            for (var folio : LibraryCatalog.entries(element.id())) {
                assertTrue(actual.add(folio.title()), folio.title());
                assertEquals(folio.title(), parsedName(element, folio.spell()), folio.spell());
                assertFalse(folio.use().isBlank());
                assertFalse(folio.notes().isBlank());
                count++;
            }
            var expected = new HashSet<String>();
            if (element == Element.WATER) {
                for (var shape : FreeMagicIntent.Shape.values()) expected.add(shape.label);
            } else {
                for (var ability : ElementalIntent.Ability.values()) {
                    if (ability.element() == element) expected.add(ability.label);
                }
            }
            assertEquals(expected, actual, element.id());
        }
        assertEquals(148, count);
    }

    @Test void lessonExamplesResolveToTheReadersSchoolWithTheirIntendedModifiers() {
        for (Element element : Element.values()) {
            var lessons = LibraryCatalog.entries("tutorial", element.id());
            String basic = parsedName(element, lessons.get(0).spell());
            for (var lesson : lessons) assertEquals(basic, parsedName(element, lesson.spell()), lesson.spell());
            if (element == Element.WATER) {
                var modifiers = FreeMagicIntent.parse(lessons.get(1).spell()).orElseThrow();
                assertTrue(modifiers.has(FreeMagicIntent.GIANT) && modifiers.has(FreeMagicIntent.FAST));
                assertEquals(FreeMagicIntent.Mode.REPEAT, FreeMagicIntent.parse(lessons.get(3).spell()).orElseThrow().mode());
                assertTrue(FreeMagicIntent.parse(lessons.get(2).spell()).orElseThrow().chantPower() >= 3);
            } else {
                var modifiers = ElementalIntent.parse(lessons.get(1).spell(), element).orElseThrow();
                assertTrue(modifiers.has(ElementalIntent.GIANT) && modifiers.has(ElementalIntent.FAST));
                assertTrue(ElementalIntent.parse(lessons.get(3).spell(), element).orElseThrow().has(ElementalIntent.REPEAT));
                assertTrue(ElementalIntent.parse(lessons.get(2).spell(), element).orElseThrow().chantPower() >= 3);
            }
        }
    }

    @Test void easilyConfusedMandarinNamesMatchTheDistinctionsTaughtInTheBook() {
        for (String spoken : Arrays.asList("水球", "水弹", "谁秋", "税球"))
            assertEquals("水弹", parsedName(Element.WATER, spoken));
        assertEquals("水炮", parsedName(Element.WATER, "水泡"));
        assertEquals("水泡囚笼", parsedName(Element.WATER, "泡泡牢笼"));
        assertEquals("水剑", parsedName(Element.WATER, "水之长剑"));
        assertEquals("水箭", parsedName(Element.WATER, "水之飞箭"));
        assertEquals("岩之阵", parsedName(Element.EARTH, "岩阵"));
        assertEquals("噬咒", parsedName(Element.DARK, "引爆诅咒"));
        assertEquals("影袭", parsedName(Element.DARK, "暗影突袭"));
    }

    private static String parsedName(Element context, String spoken) {
        // FreeMagicServer.prepare tries the elemental parser first, then water.
        var elemental = ElementalIntent.parse(spoken, context);
        return elemental.map(i -> i.ability().label)
            .orElseGet(() -> FreeMagicIntent.parse(spoken).orElseThrow(() -> new AssertionError(spoken)).shape().label);
    }
}
