package com.tnc.tnc.client;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
class HudGaugeTest {
    @Test void fractionalHealthAndEmptyMeters() {
        assertEquals(0,HudGauge.pixels(0,20,59));
        assertEquals(0,HudGauge.pixels(120,0,59));
        assertEquals(1,HudGauge.pixels(.25f,450,59));
        assertEquals(58,HudGauge.pixels(449,450,59));
    }
    @Test void foodTemperingAndOverflow() {
        assertEquals(30,HudGauge.pixels(10,20,59));
        assertEquals(51,HudGauge.pixels(10000,10000,51));
        assertEquals(59,HudGauge.pixels(30,20,59));
    }

    @Test void originalFramesHaveExactlyOneFillLine() throws java.io.IOException {
        checkRail("armor_bar/temperingbar",65,19);
        checkRail("mana_bar/thundermagicbar",46,18);
    }
    private void checkRail(String asset,int start,int row) throws java.io.IOException {
        String base="src/main/resources/assets/tnc/textures/gui/"+asset;
        var empty=javax.imageio.ImageIO.read(new java.io.File(base+"_empty.png"));
        var full=javax.imageio.ImageIO.read(new java.io.File(base+"_fill.png"));
        for(int y=0;y<26;y++)for(int x=0;x<168;x++) {
            assertEquals(y==row && x>=start && x<167, empty.getRGB(x,y)!=full.getRGB(x,y));
        }
        assertEquals(167,start+HudGauge.pixels(20,20,167-start));
        assertEquals(0,HudGauge.pixels(0,20,167-start));
    }
}
