package com.tnc.tnc.titles;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import static com.tnc.tnc.titles.Title.*;
import static org.junit.jupiter.api.Assertions.*;

class TitleDiscoveryTest {
    private final EnumSet<Title> surprises=EnumSet.of(BRAVE,FALL,JINX,LAST);

    @Test void noHintsOnPartialProgressAndRevealAtTheExactGoal(){
        for(Title t:surprises){
            for(int n=0;n<t.goal;n++){
                assertTrue(t.concealed(n),t.id);
                assertFalse(t.canTrack(n),t.id);
                assertEquals("？？？",t.labelFor(n),t.id);
                assertEquals("获得后揭晓。",t.conditionFor(n),t.id);
                assertTrue(t.effectFor(n).isEmpty(),t.id);
            }
            assertFalse(t.concealed(t.goal));
            assertEquals(t.label,t.labelFor(t.goal));
            assertEquals(t.label,t.labelFor(t.goal+1));
            assertEquals(t.condition,t.conditionFor(t.goal));
            assertEquals(t.condition,t.conditionFor(t.goal+1));
            assertEquals(t.effect,t.effectFor(t.goal));
            assertEquals(t.effect,t.effectFor(t.goal+1));
            assertFalse(t.canTrack(t.goal));
            assertTrue(t.concealed(0)); // revoke
            assertTrue(t.effectFor(0).isEmpty(),t.id);
        }
    }

    @Test void ordinaryAndTribalTitlesStillExplainTheirGoalsAndSupportTracking(){
        for(Title t:EnumSet.complementOf(surprises)){
            assertFalse(t.concealed(0),t.id);
            assertEquals(t.label,t.labelFor(0),t.id);
            assertEquals(t.condition,t.conditionFor(0),t.id);
            assertEquals(t.effect,t.effectFor(0),t.id);
            assertTrue(t.canTrack(t.goal-1),t.id);
            assertFalse(t.canTrack(t.goal),t.id);
        }
    }
}
