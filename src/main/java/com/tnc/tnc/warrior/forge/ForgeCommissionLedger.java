package com.tnc.tnc.warrior.forge;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

/** Stable worker and employer IDs survive resident recreation and chunk unloads. */
final class ForgeCommissionLedger extends SavedData {
    private final CompoundTag workers;

    private final CompoundTag deliveries;

    ForgeCommissionLedger() { this(new CompoundTag(),new CompoundTag()); }
    private ForgeCommissionLedger(CompoundTag workers, CompoundTag deliveries) {
        this.workers = workers;
        this.deliveries = deliveries;
    }

    static ForgeCommissionLedger get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                ForgeCommissionLedger::load,ForgeCommissionLedger::new,"tnc_forge_commissions");
    }

    static ForgeCommissionLedger load(CompoundTag tag) {
        return new ForgeCommissionLedger(tag.getCompound("Workers"),tag.getCompound("Deliveries"));
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.put("Workers",workers.copy());
        tag.put("Deliveries",deliveries.copy());
        return tag;
    }

    ListTag queue(UUID worker, UUID employer) {
        return workers.getCompound(worker.toString()).getList(employer.toString(),Tag.TAG_COMPOUND);
    }

    ListTag queue(UUID worker, ServerPlayer player) {
        var orders = queue(worker,player.getUUID());
        reconcile(worker,player.getUUID(),orders,account(player,worker));
        return orders;
    }

    static CompoundTag account(ServerPlayer player, UUID worker) {
        return child(accounts(player),worker.toString());
    }

    static CompoundTag accounts(ServerPlayer player) {
        var persisted = child(player.getPersistentData(),Player.PERSISTED_NBT_TAG);
        return child(persisted,"TncForgeOrderTickets");
    }

    private static CompoundTag child(CompoundTag parent, String name) {
        if (!parent.contains(name,Tag.TAG_COMPOUND)) parent.put(name,new CompoundTag());
        return parent.getCompound(name);
    }

    // Every historical product already has a unique WeaponId even if the order predates tickets.
    private static UUID id(CompoundTag order) {
        if (order.hasUUID("OrderId")) return order.getUUID("OrderId");
        var result = order.getCompound("Result");
        var craft = result.getCompound("tag").getCompound(ForgeWeaponData.KEY);
        if (craft.hasUUID("WeaponId")) return craft.getUUID("WeaponId");
        return UUID.nameUUIDFromBytes(result.toString().getBytes(StandardCharsets.UTF_8));
    }

    static void recordPayment(CompoundTag account, CompoundTag order) {
        order.putUUID("OrderId",id(order));
        order.putBoolean("Ticketed",true);
        var paid = account.getList("Paid",Tag.TAG_COMPOUND);
        paid.add(order.copy());
        account.put("Paid",paid);
    }

    // Called on the server thread in the same operation that puts the sealed product in hand.
    void recordDelivery(UUID worker, UUID owner, ListTag orders, CompoundTag account) {
        var order = orders.getCompound(0);
        UUID orderId = id(order);
        if (order.getBoolean("Ticketed")) {
            var paid = account.getList("Paid",Tag.TAG_COMPOUND);
            paid.removeIf(tag -> id((CompoundTag)tag).equals(orderId));
        } else {
            child(account,"LegacyReceived").putBoolean(orderId.toString(),true);
        }
        // Keep the original ready result until a freshly loaded player save confirms delivery.
        var byWorker = child(deliveries,owner.toString());
        var sent = byWorker.getList(worker.toString(),Tag.TAG_COMPOUND);
        if (sent.stream().noneMatch(tag -> id((CompoundTag)tag).equals(orderId))) sent.add(order.copy());
        byWorker.put(worker.toString(),sent);
        orders.remove(0);
        update(worker,owner,orders);
    }

    void reconcile(UUID worker, UUID owner, ListTag orders, CompoundTag account) {
        var sent = deliveries.getCompound(owner.toString()).getList(worker.toString(),Tag.TAG_COMPOUND);
        var alreadyReceived = account.getCompound("LegacyReceived");
        var active = new HashMap<UUID,CompoundTag>();
        var dispatched = new HashMap<UUID,CompoundTag>();
        var restored = new ListTag();
        // Orders created before tickets precede new ones. Dispatch entries retain their FIFO order.
        for (var tag : sent) {
            var job = (CompoundTag)tag;
            var orderId = id(job);
            dispatched.put(orderId,job);
            if (!job.getBoolean("Ticketed") && !alreadyReceived.contains(orderId.toString())) restored.add(job.copy());
        }
        for (var tag : orders) {
            var job = (CompoundTag)tag;
            var orderId = id(job);
            if (job.getBoolean("Ticketed")) active.put(orderId,job);
            else if (!dispatched.containsKey(orderId) && !alreadyReceived.contains(orderId.toString())) restored.add(job);
        }
        // The paid list and the player's inventory share one save. A missing new ticket means
        // payment rolled back or the product has already been received, even if the world is older.
        for (var tag : account.getList("Paid",Tag.TAG_COMPOUND)) {
            var ticket = (CompoundTag)tag;
            var orderId = id(ticket);
            var current = active.get(orderId);
            if (dispatched.containsKey(orderId)) restored.add(dispatched.get(orderId).copy());
            else restored.add(current != null ? current : ticket.copy());
        }
        if (!orders.equals(restored)) {
            orders.clear();
            orders.addAll(restored);
            update(worker,owner,orders);
        }
    }

    void confirmLoadedPlayer(UUID employer, CompoundTag accounts) {
        String ownerKey = employer.toString();
        var owner = deliveries.getCompound(ownerKey);
        var workerKeys = new HashSet<>(accounts.getAllKeys());
        workerKeys.addAll(owner.getAllKeys());
        // A world-first payment can leave a queued order for which the loaded player has no ticket.
        for (String key : workers.getAllKeys()) {
            if (workers.getCompound(key).contains(ownerKey)) workerKeys.add(key);
        }
        for (String worker : workerKeys) {
            var account = accounts.getCompound(worker);
            var workerId = UUID.fromString(worker);
            reconcile(workerId,employer,queue(workerId,employer),account);
            if (!owner.contains(worker)) continue;
            var paid = new HashSet<String>();
            for (var ticket : account.getList("Paid",Tag.TAG_COMPOUND)) paid.add(id((CompoundTag)ticket).toString());
            var sent = owner.getList(worker,Tag.TAG_COMPOUND);
            if (sent.removeIf(tag -> {
                var job = (CompoundTag)tag;
                String key = id(job).toString();
                return job.getBoolean("Ticketed") ? !paid.contains(key) : account.getCompound("LegacyReceived").contains(key);
            })) setDirty();
            if (sent.isEmpty()) owner.remove(worker);
        }
        if (owner.isEmpty()) deliveries.remove(ownerKey);
    }

    void update(UUID worker, UUID employer, ListTag queue) {
        String id = worker.toString();
        var owners = workers.getCompound(id);
        if (queue.isEmpty()) owners.remove(employer.toString());
        else owners.put(employer.toString(),queue);
        if (owners.isEmpty()) workers.remove(id);
        else workers.put(id,owners);
        setDirty();
    }
}
