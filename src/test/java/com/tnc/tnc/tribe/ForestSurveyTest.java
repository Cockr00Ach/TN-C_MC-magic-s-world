package com.tnc.tnc.tribe;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class ForestSurveyTest {
    @Test void bothThresholdsAreRequired(){
        boolean[] forest=new boolean[128*128],roots=new boolean[128*128];
        for(int z=0;z<100;z++)Arrays.fill(forest,z*128,z*128+100,true);
        for(int i=0;i<160;i++)roots[i/20*5*128+i%20*5]=true;
        assertTrue(ForestSurvey.enough(forest,roots));
        roots[0]=false;
        assertFalse(ForestSurvey.enough(forest,roots));
        roots[0]=true;
        forest[99]=false;
        assertFalse(ForestSurvey.enough(forest,roots));
    }
    @Test void riverAndMultipleStemsDoNotInflateCounts(){
        boolean[] forest=new boolean[128*128],roots=new boolean[128*128];
        Arrays.fill(forest,true);
        for(int i=0;i<159;i++) {
            int a=i/20*5*128+i%20*5;
            roots[a]=roots[a+1]=roots[a+128]=roots[a+129]=true;
        }
        assertFalse(ForestSurvey.enough(forest,roots));
        roots[120]=true;
        assertTrue(ForestSurvey.enough(forest,roots));
        for(int i=0;i<128;i++)forest[i*128+62]=false;
        assertFalse(ForestSurvey.enough(forest,roots));
        assertFalse(ForestSurvey.enough(new boolean[128*128],roots));
    }
}
