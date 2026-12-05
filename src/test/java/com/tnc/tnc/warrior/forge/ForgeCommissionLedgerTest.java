package com.tnc.tnc.warrior.forge;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ForgeCommissionLedgerTest {
    private final UUID worker = UUID.randomUUID(), owner = UUID.randomUUID();

    // This is the product NBT layout used before OrderId and paid tickets existed.
    private static CompoundTag order(int seconds) {
        var craft = new CompoundTag();
        craft.putUUID("WeaponId",UUID.randomUUID());
        var itemTag = new CompoundTag();
        itemTag.put(ForgeWeaponData.KEY,craft);
        var result = new CompoundTag();
        result.putString("id","minecraft:iron_sword");
        result.putByte("Count",(byte)1);
        result.put("tag",itemTag);
        var order = new CompoundTag();
        order.put("Result",result);
        order.putInt("Seconds",seconds);
        return order;
    }

    @Test void aPaidTicketReconcilesEitherSaveOrderWithoutChargingAgain() {
        var ledger = new ForgeCommissionLedger();
        var account = new CompoundTag();
        var job = order(0);
        ForgeCommissionLedger.recordPayment(account,job);
        var unsavedWorld = ledger.save(new CompoundTag());
        var orders = ledger.queue(worker,owner);
        orders.add(job);
        ledger.update(worker,owner,orders);

        var staleWorld = ForgeCommissionLedger.load(unsavedWorld);
        var accounts = new CompoundTag();
        accounts.put(worker.toString(),account.copy());
        staleWorld.confirmLoadedPlayer(owner,accounts);
        var restored = staleWorld.queue(worker,owner);
        assertEquals(orders,restored,"Paid inventory saved first: restore the exact sealed order");
        staleWorld.reconcile(worker,owner,restored,account.copy());
        assertEquals(1,restored.size());

        var savedWorld = ForgeCommissionLedger.load(ledger.save(new CompoundTag()));
        savedWorld.confirmLoadedPlayer(owner,new CompoundTag());
        var unpaid = savedWorld.queue(worker,owner);
        assertTrue(unpaid.isEmpty(),"Queue saved first: the player kept the materials and owes no order");
    }

    @Test void deliveryRecoversBothSplitSavesAndPreservesUnclaimedSiblings() {
        var ledger = new ForgeCommissionLedger();
        var account = new CompoundTag();
        var jobs = ledger.queue(worker,owner);
        for (int i=0;i<2;i++) {
            var job = order(0);
            ForgeCommissionLedger.recordPayment(account,job);
            job.putInt("Seconds",ForgeCommission.DURATION);
            jobs.add(job);
        }
        ledger.update(worker,owner,jobs);
        var first = jobs.getCompound(0).copy();
        var second = jobs.getCompound(1).copy();
        var beforeWorld = ledger.save(new CompoundTag());
        var beforePlayer = account.copy();
        ledger.recordDelivery(worker,owner,jobs,account);

        var oldWorld = ForgeCommissionLedger.load(beforeWorld);
        var staleQueue = oldWorld.queue(worker,owner);
        oldWorld.reconcile(worker,owner,staleQueue,account.copy());
        assertEquals(1,staleQueue.size(),"Product already in saved player inventory");
        assertEquals(second,staleQueue.getCompound(0));

        var newWorld = ForgeCommissionLedger.load(ledger.save(new CompoundTag()));
        var recover = newWorld.queue(worker,owner);
        newWorld.reconcile(worker,owner,recover,beforePlayer);
        assertEquals(first,recover.getCompound(0),"Player inventory rolled back: immediately redeliver the original");
        assertEquals(second,recover.getCompound(1));
        newWorld.recordDelivery(worker,owner,recover,beforePlayer);
        newWorld.reconcile(worker,owner,recover,beforePlayer);
        assertEquals(1,recover.size());
        assertEquals(second,recover.getCompound(0));
        var accounts = new CompoundTag();
        accounts.put(worker.toString(),beforePlayer.copy());
        newWorld.confirmLoadedPlayer(owner,accounts);
        assertTrue(newWorld.save(new CompoundTag()).getCompound("Deliveries").isEmpty(),
                "Drop the recovery copy once an actually loaded save no longer holds its ticket");
    }

    @Test void oldOrdersWithoutTicketsKeepTheirIdentityAndDeliveryOrderAfterRollback() {
        var ledger = new ForgeCommissionLedger();
        var account = new CompoundTag();
        var jobs = ledger.queue(worker,owner);
        var first = order(60);
        var second = order(60);
        jobs.add(first); jobs.add(second);
        ledger.update(worker,owner,jobs);
        var before = ledger.save(new CompoundTag());
        ledger.recordDelivery(worker,owner,jobs,account);
        ledger.recordDelivery(worker,owner,jobs,account);
        var stale = ForgeCommissionLedger.load(before);
        var staleJobs = stale.queue(worker,owner);
        stale.reconcile(worker,owner,staleJobs,account.copy());
        assertTrue(staleJobs.isEmpty(),"Legacy receipts suppress old saved queue entries");
        var fresh = ForgeCommissionLedger.load(ledger.save(new CompoundTag()));
        var missing = fresh.queue(worker,owner);
        fresh.reconcile(worker,owner,missing,new CompoundTag());
        assertEquals(first,missing.getCompound(0));
        assertEquals(second,missing.getCompound(1));
    }

    @Test void oneWorkerProgressesOneOrderAndRestoresItUnderTheSameEmployer() {
        var ledger = new ForgeCommissionLedger();
        var worker = UUID.randomUUID();
        var owner = UUID.randomUUID();
        var queue = new ListTag();
        queue.add(new CompoundTag());
        queue.add(new CompoundTag());
        ledger.update(worker,owner,queue);
        for (int i=0;i<39;i++) ForgeCommission.advance(queue);
        var reloaded = ForgeCommissionLedger.load(ledger.save(new CompoundTag()));
        assertTrue(reloaded.queue(UUID.randomUUID(),owner).isEmpty());
        assertTrue(reloaded.queue(worker,UUID.randomUUID()).isEmpty());
        var jobs = reloaded.queue(worker,owner);
        assertEquals(39,jobs.getCompound(0).getInt("Seconds"));
        assertTrue(ForgeCommission.status(jobs).contains("落锤"));
        for (int i=39;i<60;i++) ForgeCommission.advance(jobs);
        assertEquals(0,jobs.getCompound(1).getInt("Seconds"));
        ForgeCommission.advance(jobs);
        assertEquals(1,jobs.getCompound(1).getInt("Seconds"));
        assertEquals(60,jobs.getCompound(0).getInt("Seconds"));
        assertTrue(ForgeCommission.status(jobs).contains("待领 1 件"));
        jobs.remove(0);
        reloaded.update(worker,owner,jobs);
        var remaining = ForgeCommissionLedger.load(reloaded.save(new CompoundTag())).queue(worker,owner);
        assertEquals(1,remaining.size());
        assertEquals(1,remaining.getCompound(0).getInt("Seconds"));
    }
}
