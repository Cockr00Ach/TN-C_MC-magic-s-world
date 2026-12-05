package com.tnc.tnc.warrior.forge;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeCommissionClockTest {
    @Test void earnedMinutesChangeOnlyTheFollowingWorkAndReachBothLimits() {
        for (int temper=0; temper<=2; temper++) {
            var worker = new CompoundTag();
            worker.putInt("TncForgeTemper",temper);
            var queue = new ListTag();
            queue.add(new CompoundTag());
            for (int second=0; second<60; second++) assertTrue(ForgeCommission.advance(queue,worker));
            assertEquals(1200,worker.getLong("TncForgeWorkedTicks"));
            assertEquals(60,ForgeCommissionClock.progress(queue.getCompound(0)));
            assertFalse(ForgeCommission.advance(queue,worker));
            assertEquals(1200,worker.getLong("TncForgeWorkedTicks"));
            var next = new CompoundTag();
            queue.add(next);
            ForgeCommission.advance(queue,worker);
            assertEquals(new double[]{.975,1.025,1}[temper],ForgeCommissionClock.progress(next));
            worker.putLong("TncForgeWorkedTicks",1200L*100);
            assertEquals(new double[]{.60,1.60,1}[temper],ForgeCommissionClock.speed(worker,next));
        }
    }

    @Test void fractionalWorkChoosesStageAndLargeRollFinishesOnlyOneJob() {
        var worker = new CompoundTag();
        worker.putInt("TncForgeTemper",3);
        var first = new CompoundTag();
        first.putDouble("TemperRate",.6);
        first.putDouble("Seconds",14.3);
        var second = new CompoundTag();
        var queue = new ListTag();
        queue.add(first); queue.add(second);
        assertTrue(ForgeCommission.advance(queue,worker));
        assertEquals("heating",worker.getString("TncForgeStage"));
        assertTrue(ForgeCommission.advance(queue,worker));
        assertEquals("shaping",worker.getString("TncForgeStage"));
        assertTrue(ForgeCommission.status(queue,worker).contains("约 75 秒"));
        first.putDouble("TemperRate",1e12);
        assertTrue(ForgeCommission.advance(queue,worker));
        assertEquals(60,ForgeCommissionClock.progress(first));
        assertEquals(0,ForgeCommissionClock.progress(second));
        assertFalse(worker.getBoolean("TncForgeBusy"));
        assertEquals(60L,worker.getLong("TncForgeWorkedTicks"));
    }

    @Test void aQuirkyOrderKeepsItsOwnUnclampedDrawAcrossReloads() {
        var worker = new CompoundTag();
        worker.putInt("TncForgeTemper",3);
        double lowest=1, highest=1;
        for (int i=1;i<=256;i++) {
            var order=new CompoundTag();
            order.putUUID("OrderId",new UUID(0,i));
            var receipt = order.copy();
            ForgeCommissionClock.workSecond(worker,order);
            double rate=worker.getDouble("TncForgeWorkSpeed");
            assertTrue(Double.isFinite(rate) && rate>0);
            var saved=order.copy();
            ForgeCommissionClock.workSecond(worker,saved);
            assertEquals(rate,saved.getDouble("TemperRate"));
            ForgeCommissionClock.workSecond(worker,receipt);
            assertEquals(rate,receipt.getDouble("TemperRate"));
            lowest=Math.min(lowest,rate);
            highest=Math.max(highest,rate);
        }
        assertTrue(lowest<.05 && highest>25);
    }
}
