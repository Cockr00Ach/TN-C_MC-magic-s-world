package com.tnc.tnc.world.fire;

import com.tnc.tnc.boss.fire.FlameTitanEntity;
import com.tnc.tnc.boss.fire.FlameTitanRegistration;
import net.minecraft.world.Difficulty;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod.EventBusSubscriber(modid = "tnc")
public final class FlameTitanEncounter extends SavedData {
    private static final TicketType<Integer> TICKET = TicketType.create("tnc_flame_titan", Integer::compare, 100);
    private UUID boss;
    static FlameTitanEncounter get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FlameTitanEncounter::load, FlameTitanEncounter::new, "tnc_flame_titan_encounter");
    }
    private static FlameTitanEncounter load(CompoundTag tag) { var s = new FlameTitanEncounter(); if(tag.hasUUID("Boss"))s.boss=tag.getUUID("Boss"); return s; }
    @Override public CompoundTag save(CompoundTag tag) { if(boss!=null)tag.putUUID("Boss",boss); return tag; }
    public String summon(ServerLevel level) {
        if(!FlameTitanSanctum.KEY.equals(level.dimension()))return "unavailable";
        if(level.getDifficulty()==Difficulty.PEACEFUL)return "peaceful";
        var at=FlameTitanSanctumLayout.BOSS;
        level.getChunkSource().addRegionTicket(TICKET,new ChunkPos(at),2,0);
        level.getChunkAt(at);
        if(boss!=null)return "active";
        var entity=FlameTitanRegistration.TYPE.create(level);
        if(entity==null)return "unavailable";
        entity.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
        if(!level.noCollision(entity,entity.getBoundingBox()))return "obstructed";
        return level.addFreshEntity(entity)?"summoned":"unavailable";
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void joined(EntityJoinLevelEvent event) {
        if(!(event.getLevel() instanceof ServerLevel level) || !FlameTitanSanctum.KEY.equals(level.dimension())
                || !(event.getEntity() instanceof FlameTitanEntity titan)) return;
        var state=get(level); if(state.boss==null){state.boss=titan.getUUID();state.setDirty();} else if(!titan.getUUID().equals(state.boss))event.setCanceled(true);
    }
    @SubscribeEvent public static void removed(EntityLeaveLevelEvent event) { if(event.getEntity().getRemovalReason()!=null&&event.getEntity().getRemovalReason().shouldDestroy())clear(event.getEntity()); }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void defeated(LivingDeathEvent event){if(!event.isCanceled())clear(event.getEntity());}
    private static void clear(net.minecraft.world.entity.Entity removed){
        if(!(removed instanceof FlameTitanEntity titan) || !(titan.level() instanceof ServerLevel level)
                || !FlameTitanSanctum.KEY.equals(level.dimension()))return;
        var state=get(level); if(titan.getUUID().equals(state.boss)){state.boss=null;state.setDirty();}
    }
}
