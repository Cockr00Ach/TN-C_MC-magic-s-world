package com.tnc.tnc.warrior;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WarriorDodgeTest {
    @Test void cooldownAndImmunityHaveSeparateDeadlines(){
        var d=new WarriorDodge();
        assertTrue(d.begin(1));assertTrue(d.immune(8));assertFalse(d.immune(9));
        assertFalse(d.begin(10));assertTrue(d.sprint(11));assertFalse(d.sprint(12));
        assertFalse(d.begin(40));assertTrue(d.begin(41));
    }
    @Test void rewardClearsCooldownWithoutGrantingPassiveImmunity(){
        var d=new WarriorDodge();d.begin(1);d.reward(10);
        assertFalse(d.immune(10));assertEquals(140,d.free(10));
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        new WarriorComboSyncPacket(new byte[0],new int[0],-1,0,0,140).encode(buf);
        assertEquals(140,WarriorComboSyncPacket.decode(buf).freeDodge());
        for(int t=10;t<150;t++)assertTrue(d.begin(t));
        assertEquals(0,d.free(150));assertTrue(d.begin(150));assertFalse(d.begin(151));
    }
}
