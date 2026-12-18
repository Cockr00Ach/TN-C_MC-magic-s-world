package com.tnc.tnc.warrior;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import net.minecraft.nbt.CompoundTag;

class WarriorEnergyParryTest {
    @Test void championFollowThroughRequiresSameHandAndExpires() {
        var state = new WarriorComboService.State();
        assertFalse(state.canCatchChampion(105,null));

        state.releasedUntil = 106;
        assertTrue(state.inReleaseWindow(105));
        assertFalse(state.inReleaseWindow(106));
        assertFalse(state.canCatchChampion(105,null));
        state.interruptedUntil = 107;
        assertFalse(state.inReleaseWindow(105));
    }
    @Test void sevenCastsBuyOneUltimate() {
        var tag=new CompoundTag();
        assertFalse(WarriorUltimateService.addEnergy(tag,WarriorCombos.bySlot(1)));
        for(int i=0;i<7;i++){
            assertEquals(i,WarriorUltimateService.energy(tag));
            assertFalse(WarriorUltimateService.spendEnergy(tag));
            assertTrue(WarriorUltimateService.addEnergy(tag,WarriorCombos.bySlot(0)));
        }
        assertFalse(WarriorUltimateService.addEnergy(tag,WarriorCombos.bySlot(0)));
        var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        new WarriorComboSyncPacket(new byte[0],new int[0],-1,7).encode(buf);
        assertEquals(7,WarriorComboSyncPacket.decode(buf).ultimateEnergy());
        assertTrue(WarriorUltimateService.spendEnergy(tag));
        assertFalse(WarriorUltimateService.spendEnergy(tag));
        assertEquals(0,WarriorUltimateService.energy(tag));
    }
    @Test void releaseAfterSuccessOrFailureIsIdempotent(){
        var state=new WarriorComboService.State();
        state.heldSkill=WarriorCombos.bySlot(1);
        assertTrue(state.finishParry(50,true));
        assertFalse(state.finishParry(51,false));
        assertEquals(0,state.parryReady);
        state.heldSkill=WarriorCombos.bySlot(1);
        assertTrue(state.finishParry(55,false));
        assertFalse(state.finishParry(60,false));
        assertEquals(155,state.parryReady);
        assertNull(state.heldSkill);
    }
}
