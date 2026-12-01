package com.tnc.tnc.warrior.forge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeTeachingTest {
    @Test void firstLessonExplainsSuppliesToolsAndTheRealFirstInteraction() {
        var text = String.join("", ForgeTeaching.lesson(null));
        assertTrue(text.contains("铁锭七块"));
        assertTrue(text.contains("木棍三根"));
        assertTrue(text.contains("皮革两张"));
        assertTrue(text.contains("皮革、木棍、皮革"));
        assertTrue(text.contains("潜行空手右键左炉"));
    }

    @Test void anAlreadyQuenchedBilletGetsItsOwnHandleAndAssemblyLesson() {
        for (var pattern : ForgePattern.values()) {
            var job = new ForgeSession(pattern);
            job.stage = ForgeSession.Stage.ASSEMBLY;
            var text = String.join("", ForgeTeaching.lesson(job));
            assertTrue(text.contains(ForgeGuidePages.gripRecipe(pattern)));
            assertTrue(text.contains("副手或背包"));
            assertTrue(text.contains("约一秒"));
            assertTrue(text.contains("空手右键砧"));
            assertEquals(ForgeSession.Stage.ASSEMBLY, job.stage);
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
