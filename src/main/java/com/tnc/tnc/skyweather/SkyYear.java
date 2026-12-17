package com.tnc.tnc.skyweather;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import java.util.LinkedHashMap;
import java.util.Map;

final class SkyYear extends SavedData {
    private long offset;
    private final Map<Long,Integer> snow = new LinkedHashMap<>();
    static SkyYear of(ServerLevel level){
        return level.getDataStorage().computeIfAbsent(SkyYear::load,SkyYear::new,"tnc_sky_year");
    }
    private static SkyYear load(CompoundTag tag){
        SkyYear year=new SkyYear();
        year.offset=tag.getLong("Offset");
        long[] data=tag.getLongArray("Snow");
        for(int i=0;i+1<data.length;i+=2) year.snow.put(data[i],(int)data[i+1]);
        return year;
    }
    @Override public CompoundTag save(CompoundTag tag){
        tag.putLong("Offset",offset);
        long[] data=new long[snow.size()*2];
        int i=0;
        for(var e:snow.entrySet()){data[i++]=e.getKey();data[i++]=e.getValue();}
        tag.putLongArray("Snow",data);
        return tag;
    }
    int solarOffset(){return Math.floorMod(offset,SkyPhase.ALL.length*SkyPhase.DAYS);}
    SkyPhase phase(ServerLevel l){return SkyPhase.at(l.getDayTime()/24000+offset);}
    void select(ServerLevel l,SkyPhase phase){
        offset=(long)phase.ordinal()*SkyPhase.DAYS-l.getDayTime()/24000;
        setDirty();
    }
    boolean allowed(BlockPos pos,int existing){
        return existing==0 ? snow.size()<100000 : snow.getOrDefault(pos.asLong(),0)==existing;
    }
    void remember(BlockPos pos,int count){snow.put(pos.asLong(),count);setDirty();}
    void thaw(ServerLevel level){
        for(int i=0;i<12 && !snow.isEmpty();i++){
            var entry=snow.entrySet().iterator().next();
            long key=entry.getKey();
            int depth=snow.remove(key);
            BlockPos pos=BlockPos.of(key);
            if(!level.hasChunkAt(pos)){snow.put(key,depth);continue;}
            var state=level.getBlockState(pos);
            if(state.is(Blocks.SNOW)&&state.getValue(SnowLayerBlock.LAYERS)==depth){
                if(depth==1)level.removeBlock(pos,false);
                else if(level.setBlockAndUpdate(pos,state.setValue(SnowLayerBlock.LAYERS,depth-1))) snow.put(key,depth-1);
            }
            setDirty();
        }
    }
}
