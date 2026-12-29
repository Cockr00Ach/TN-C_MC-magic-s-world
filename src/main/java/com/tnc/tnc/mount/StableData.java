package com.tnc.tnc.mount;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.UUID;

/** One server-side stable per player. The bag is an access key, not a copy of the livestock. */
final class StableData extends SavedData {
    final StableKind.Collection herd=new StableKind.Collection();
    private final CompoundTag animals=new CompoundTag();
    private UUID active;
    static StableData get(MinecraftServer server,UUID owner){
        return server.overworld().getDataStorage().computeIfAbsent(StableData::read,StableData::new,"tnc_stable_"+owner);
    }
    static StableData read(CompoundTag tag){
        StableData data=new StableData();
        data.herd.greeted=tag.getBoolean("Met");
        var saved=tag.getCompound("Animals");
        for(var kind:StableKind.values()){
            if(!saved.contains(kind.id,10))continue;
            data.herd.owned.add(kind);
            data.animals.put(kind.id,saved.getCompound(kind.id).copy());
        }
        if(!data.herd.select(StableKind.byId(tag.getString("Selected"))) && !data.herd.owned.isEmpty())
            data.herd.selected=data.herd.owned.iterator().next();
        if(data.herd.selected!=null && tag.hasUUID("Active"))data.active=tag.getUUID("Active");
        return data;
    }
    @Override public CompoundTag save(CompoundTag out){
        out.putBoolean("Met",herd.greeted);
        if(herd.selected!=null)out.putString("Selected",herd.selected.id);
        if(active!=null)out.putUUID("Active",active);
        var saved=animals.copy();
        for(var kind:herd.owned)if(!saved.contains(kind.id))saved.put(kind.id,new CompoundTag());
        out.put("Animals",saved);
        return out;
    }
    UUID active(){return active;}
    void active(UUID id){active=id;setDirty();}

    // A recalled mount keeps its health and species-specific reserves, never a position,
    // previous rider, equipment inventory or entity UUID from another world.
    private static final String[] KEEP={"TncSwimStamina","TncSwimCapacity","TncSwimWarningSent",
        "VoyageReserve","VoyageCapacity","VoyageCooldown","Health","CustomName"};
    void store(LandMount mount,StableKind kind){
        var saved=new CompoundTag();
        if(mount.getHealth()>0){
            var raw=mount.saveWithoutId(new CompoundTag());
            for(String key:KEEP)if(raw.contains(key))saved.put(key,raw.get(key).copy());
        }
        animals.put(kind.id,saved);
        herd.owned.add(kind);
        setDirty();
    }
    void restore(LandMount mount,StableKind kind){
        var saved=animals.getCompound(kind.id);
        if(saved.isEmpty())return;
        var fresh=mount.saveWithoutId(new CompoundTag());
        fresh.merge(saved);
        mount.load(fresh);
    }
}
