package com.tnc.tnc.life.routes;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import java.util.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.nbt.ListTag;

@Mod.EventBusSubscriber(modid="tnc")
public final class StoneOrigin extends SavedData {
    private final Map<Long,BitSet> sections=new HashMap<>();
    static StoneOrigin get(ServerLevel l){
        return l.getDataStorage().computeIfAbsent(StoneOrigin::read,StoneOrigin::new,"tnc_placed_rock");
    }
    static int index(BlockPos b){return (b.getX()&15)|((b.getZ()&15)<<4)|((b.getY()&15)<<8);}
    static long key(BlockPos b){return SectionPos.asLong(b.getX()>>4,b.getY()>>4,b.getZ()>>4);}
    static boolean natural(ServerLevel l,BlockPos b){
        var bits=get(l).sections.get(key(b));return bits==null||!bits.get(index(b));
    }
    static void mark(ServerLevel l,BlockPos b){
        var ledger=get(l);ledger.sections.computeIfAbsent(key(b),k->new BitSet()).set(index(b));ledger.setDirty();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void place(BlockEvent.EntityPlaceEvent e){
        if(e.getLevel() instanceof ServerLevel l&&RockVine.stone(e.getPlacedBlock()))mark(l,e.getPos());
    }
    @Override public CompoundTag save(CompoundTag tag){
        ListTag list=new ListTag();
        sections.forEach((key,bits)->{var row=new CompoundTag();row.putLong("At",key);row.putLongArray("Bits",bits.toLongArray());list.add(row);});
        tag.put("Sections",list);return tag;
    }
    static StoneOrigin read(CompoundTag t){
        var ledger=new StoneOrigin();for(var value:t.getList("Sections",10)){
            var row=(CompoundTag)value;ledger.sections.put(row.getLong("At"),BitSet.valueOf(row.getLongArray("Bits")));
        }
        return ledger;
    }
}
