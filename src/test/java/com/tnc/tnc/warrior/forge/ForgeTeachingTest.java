package com.tnc.tnc.warrior.forge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeTeachingTest {
    @Test void firstLessonOffersOnlyTheFirstAction() {
        var lesson = ForgeTeaching.lesson(null);
        assertEquals(1, lesson.size());
        var first = lesson.get(0);
        assertTrue(first.contains("4块铁锭"));
        assertTrue(first.contains("右键左边的赤膛炉"));
        assertTrue(first.contains("就开始烧"));
        assertFalse(first.contains("煤"));
        assertFalse(first.contains("木棍"));
        assertFalse(first.contains("柄"));
    }

    @Test void oldAndNewQuenchedBilletsGetOnlyTheirMatchingGripHint() {
        for (var pattern : ForgePattern.values()) {
            for (boolean current : new boolean[]{false, true}) {
                var job = new ForgeSession(pattern);
                job.handForged = current;
                job.stage = ForgeSession.Stage.ASSEMBLY;
                var text = String.join("", ForgeTeaching.lesson(job));
                assertTrue(text.contains(ForgeGuidePages.gripRecipe(pattern)));
                assertTrue(text.contains("装配座"));
                assertTrue(text.contains("插"));
                assertEquals(ForgeSession.Stage.ASSEMBLY, job.stage);
            }
        }
    }

    @Test void finishedAndColdWorkpiecesReceiveDifferentNextActions() {
        var job = new ForgeSession(ForgePattern.JIAN);
        job.stage = ForgeSession.Stage.SHAPING;
        job.heat = 400;
        job.strokes = 5;
        assertTrue(String.join("", ForgeTeaching.lesson(job)).contains("回火"));
        job.heat = 750;
        assertTrue(String.join("", ForgeTeaching.lesson(job)).contains("还差7锤"));
        job.strokes = 12;
        assertTrue(String.join("", ForgeTeaching.lesson(job)).contains("淬火槽"));
        job.stage = ForgeSession.Stage.READY;
        assertTrue(String.join("", ForgeTeaching.lesson(job)).contains("取走成品"));
    }
}
