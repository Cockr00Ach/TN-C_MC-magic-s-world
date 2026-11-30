package com.tnc.tnc.warrior.forge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Held by the same block entity as the active work so the handoff uses a single chunk save. */
final class AnvilWorkShelf {
    private final Map<UUID, ItemStack> items = new HashMap<>();

    boolean contains(UUID owner) { return items.containsKey(owner); }
    int size() { return items.size(); }

    boolean store(UUID owner, ItemStack item) {
        return owner != null && !item.isEmpty() && items.putIfAbsent(owner, item) == null;
    }

    ItemStack claim(UUID owner) {
        ItemStack item = items.remove(owner);
        return item == null ? ItemStack.EMPTY : item;
    }

    void drain(BiConsumer<UUID, ItemStack> deposit) {
        var rows = items.entrySet().iterator();
        while (rows.hasNext()) {
            var row = rows.next();
            deposit.accept(row.getKey(), row.getValue());
            rows.remove();
        }
    }

    void save(CompoundTag tag) {
        var rows = new ListTag();
        items.forEach((owner, item) -> {
            var row = new CompoundTag();
            row.putUUID("Owner", owner);
            row.put("Item", item.save(new CompoundTag()));
            rows.add(row);
        });
        tag.put("AnvilShelf", rows);
    }

    void load(CompoundTag tag) {
        items.clear();
        var rows = tag.getList("AnvilShelf", Tag.TAG_COMPOUND);
        for (int i = 0; i < rows.size(); i++) {
            var row = rows.getCompound(i);
            if (row.hasUUID("Owner")) store(row.getUUID("Owner"), ItemStack.of(row.getCompound("Item")));
        }
    }

    static long absenceSince(long previous, long now, boolean nearby) {
        if (nearby) return -1;
        return previous < 0 || previous > now ? now : previous;
    }

    static boolean due(long since, long now) { return since >= 0 && now - since >= 1200; }
}
