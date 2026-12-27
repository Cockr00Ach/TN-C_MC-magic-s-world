package com.tnc.tnc.magic.wind;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WindPulseRulesTest {
    @Test void trigger(){
        assertTrue(WindPulseRules.proc(.119f));
        assertFalse(WindPulseRules.proc(.12f));
        assertTrue(WindPulseRules.inside(9,0,false));
        assertFalse(WindPulseRules.inside(10,0,false));
    }
    @Test void field(){
        assertTrue(WindPulseRules.pull(16));
        assertFalse(WindPulseRules.pull(17));
        assertTrue(WindPulseRules.inside(64,0,true));
        assertFalse(WindPulseRules.inside(65,0,true));
        assertFalse(WindPulseRules.inside(4,7,true));
        assertEquals(130,WindPulseRules.amplify(100),.001);
    }
}
