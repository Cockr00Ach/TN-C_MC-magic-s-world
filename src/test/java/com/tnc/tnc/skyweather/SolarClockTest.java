package com.tnc.tnc.skyweather;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SolarClockTest {
    @Test void horizonIntervalsAndClockContinuity() {
        long previous = SolarClock.map(-6001, 0);
        for (int day=0; day<96; day++) {
            int light = 0;
            for (int t=-6000;t<18000;t++) {
                long solar = SolarClock.map(day*24000L+t,0);
                if (solar<previous || solar-previous>2) fail("sky jump at "+day+"/"+t);
                previous=solar;
                double a=(solar-day*24000L-6000)/24000.0;
                double f=Math.abs(a);
                if ((2*f+0.5-0.5*Math.cos(Math.PI*f))/3 < .25) light++;
            }
            assertEquals(SolarClock.daylight(SkyPhase.at(day)), light, 3);
            assertEquals(24000L*day+6000,SolarClock.map(24000L*day+6000,0));
            assertEquals(24000L*day+18000,SolarClock.map(24000L*day+18000,0));
        }
    }

    @Test void isolatedDimensionAndSeasonSelection() {
        Object sky = new Object(), other = new Object();
        SolarClock.bindServer(sky,32);
        assertEquals(12000,SolarClock.localTime(other,12000));
        assertTrue(SolarClock.localTime(sky,12000)<12786);
        SolarClock.bindServer(sky,80);
        assertTrue(SolarClock.localTime(sky,12000)>12786);
        assertEquals(SolarClock.map(12000,80),SolarClock.map(12000,-16));
    }
}
