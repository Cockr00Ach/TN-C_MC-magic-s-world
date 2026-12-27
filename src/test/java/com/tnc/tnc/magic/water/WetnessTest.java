package com.tnc.tnc.magic.water;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class WetnessTest {
    @Test void scaling(){
        assertEquals(90,Wetness.outgoing(100,Wetness.bonus(0)),.001);
        assertEquals(90,Wetness.outgoing(100,Wetness.bonus(99)),.001);
        assertEquals(89,Wetness.outgoing(100,Wetness.bonus(100)),.001);
        assertEquals(80,Wetness.outgoing(100,Wetness.bonus(1000)),.001);
        assertEquals(70,Wetness.outgoing(100,Wetness.bonus(2000)),.001);
        assertEquals(70,Wetness.outgoing(100,Wetness.bonus(Integer.MAX_VALUE)),.001);
    }
}
