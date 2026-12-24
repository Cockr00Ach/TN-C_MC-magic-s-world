package com.tnc.tnc.titles;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class TitleLoadoutTest {
    private final TitleLoadout slots=new TitleLoadout("horse","mastery",false);
    @Test void catalog(){
        var names=new HashSet<String>();
        assertEquals(44,Title.values().length);
        for(var t:Title.values()){
            assertSame(t,Title.of(t.id));
            assertTrue(names.add(t.label));
            assertTrue(t.goal>0&&!t.condition.isBlank()&&!t.effect.isBlank());
        }
    }
    @Test void hiddenKeepsPassiveAndRestoresCurrentSelection(){
        var hidden=slots.change("hide","",t->true,true);
        assertEquals("",hidden.visible());
        assertEquals("mastery",hidden.active());
        var changed=hidden.change("show","snow",t->true,false);
        assertEquals("",changed.visible());
        assertEquals("snow",changed.change("hide","",t->true,true).visible());
        assertEquals("mastery",changed.active());
    }
    @Test void serverRejectsForgedRequests(){
        for(String op:new String[]{"show","active"}){
            assertSame(slots,slots.change(op,"invalid",t->true,false));
            assertSame(slots,slots.change(op,"arms",t->false,false));
        }
        assertSame(slots,slots.change("active","former",t->true,false));
        assertSame(slots,slots.change("active","arms",t->true,true));
        assertSame(slots,slots.change("active","",t->true,true));
    }
    @Test void independentRemoval(){
        assertEquals("mastery",slots.change("show","",t->false,true).active());
        assertEquals("horse",slots.change("active","",t->false,false).visible());
        assertEquals("arms",slots.change("active","arms",t->true,false).active());
    }
}
