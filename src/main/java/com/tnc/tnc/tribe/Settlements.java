package com.tnc.tnc.tribe;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

final class Settlements extends SavedData {
    private final Map<BlockPos,Tribe> sites=new LinkedHashMap<>();
    private final Set<Long> expanded=new HashSet<>();
    private final Set<Long> surveyed=new HashSet<>();
    static Settlements get(ServerLevel l) {
        return l.getDataStorage().computeIfAbsent(Settlements::load,Settlements::new,"tnc_tribes_v1");
    }
    private static Settlements load(CompoundTag tag) {
        Settlements d=new Settlements();
        for(Tribe t:Tribe.values())for(long pos:tag.getLongArray(t.id))d.sites.put(BlockPos.of(pos),t);
        for(long k:tag.getLongArray("expanded"))d.expanded.add(k);
        for(long k:tag.getLongArray("surveyed"))d.surveyed.add(k);
        return d;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        for(Tribe t:Tribe.values())tag.putLongArray(t.id,sites.entrySet().stream().filter(e->e.getValue()==t).mapToLong(e->e.getKey().asLong()).toArray());
        tag.putLongArray("expanded",expanded.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("surveyed",surveyed.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }
    void expandNear(ServerLevel l,BlockPos p) {
        BlockPos c=nearest(p,null,48);
        if(c==null||expanded.contains(c.asLong())||!l.hasChunksAt(c.offset(-24,0,-24),c.offset(24,0,24)))return;
        new SitePlan(l,c,sites.get(c)).neighbors();
    }
    void expanded(BlockPos c){expanded.add(c.asLong());setDirty();}
    boolean checked(long key){return surveyed.contains(key);}
    void mark(long key){if(surveyed.add(key))setDirty();}
    void put(BlockPos pos,Tribe t){sites.put(pos.immutable(),t);setDirty();}
    BlockPos nearest(BlockPos p,Tribe type,int radius) {
        BlockPos best=null;
        double distance=(double)radius*radius;
        for(var e:sites.entrySet()){
            if(type!=null&&e.getValue()!=type)continue;
            BlockPos k=e.getKey();
            double x=(double)k.getX()-p.getX(),z=(double)k.getZ()-p.getZ(),d=x*x+z*z;
            if(d<=distance){distance=d;best=k;}
        }
        return best;
    }
}
