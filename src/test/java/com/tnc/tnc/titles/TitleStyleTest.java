package com.tnc.tnc.titles;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;
import static com.tnc.tnc.titles.TitleStyle.*;

class TitleStyleTest {
    @Test void codecRoundTripsEvenSolidBlackAtMinimumSize() {
        assertEquals(new TitleStyle(0,75,0,0),unpack(0));
        for (int rgb:new int[]{0,0x12cde4,0xffffff}) for (int percent=MIN;percent<=MAX;percent+=STEP)
            for (int flags=0;flags<32;flags++) for (int frame=0;frame<4;frame++) {
                var s=new TitleStyle(rgb,percent,flags,frame);
                assertEquals(s,unpack(s.packed()));
            }
    }

    @Test void rejectUnknownBitsAndFallbackOnInvalidData(){
        assertNull(unpack(-1));
        assertNull(unpack(1L<<35));
        assertEquals(preset(Title.SNOW),resolve(Title.SNOW,Long.MAX_VALUE));
        assertThrows(IllegalArgumentException.class,()->new TitleStyle(0,96,1,1));
        assertThrows(IllegalArgumentException.class,()->new TitleStyle(0,100,32,0));
        assertThrows(IllegalArgumentException.class,()->new TitleStyle(0,100,0,4));
    }

    @Test void presetsAndEditsStayIndependent(){
        var styles=new HashSet<TitleStyle>();
        for (Title t:Title.values()){
            var initial=preset(t);
            styles.add(initial);
            assertEquals(initial,initial.nextFrame().nextFrame().nextFrame().nextFrame());
            assertEquals(MAX,initial.resize(100).percent());
            assertEquals(MIN,initial.resize(-100).percent());
            var draft=initial.toggle(BRUSH).color(0);
            assertNotEquals(draft,preset(t));
            assertEquals(draft,resolve(t,draft.packed()));
        }
        assertTrue(styles.size()>=20);
    }

    @Test void controlsFitSmallAndLargeScaledWindows(){
        for(int width:new int[]{320,354,386,390,448,540,960})
            for(int height=240;height<=350;height++){
                var b=TitleLayout.fit(width,height);
                assertTrue(b.right()-b.left()>=184);
                assertTrue(b.top()+b.rows()*b.row()<=b.bottom());
                assertTrue(b.control(0)>=b.paper()+2);
                assertTrue(b.step()>=17);
                assertTrue(b.control(4)+15<=b.footer()-4);
                assertTrue(b.footer()+22<=b.bottom());
            }
    }
}
