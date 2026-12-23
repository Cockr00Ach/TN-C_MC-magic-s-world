package com.tnc.tnc.world.yan;

import com.tnc.tnc.equipment.Starless;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import java.util.Map;

final class OathSlot {
    private static final String KEY="DuelNecklace", TEMP="YanTemporary";
    private static SimpleContainer slot(ServerPlayer p){
        try{
            var api=Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
            var cap=api.getMethod("get",net.minecraft.world.entity.LivingEntity.class).invoke(null,p);
            if(cap==null)return null;
            Object necklace=((Map<?,?>)api.getMethod("getContainers").invoke(cap)).get("necklace");
            if(necklace==null)return null;
            return (SimpleContainer)Class.forName("io.wispforest.accessories.api.AccessoriesContainer")
                .getMethod("getAccessories").invoke(necklace);
        }catch(ReflectiveOperationException e){
            com.mojang.logging.LogUtils.getLogger().error("Cannot access duel necklace",e);
            return null;
        }
    }
    static void save(ServerPlayer p,CompoundTag kit){
        var c=slot(p);
        if(c==null||c.getContainerSize()==0)return;
        int i=0;
        for(int j=0;j<c.getContainerSize();j++)if(c.getItem(j).isEmpty()){i=j;break;}
        kit.putInt(KEY,i);
        kit.put("SavedNecklace",c.getItem(i).save(new CompoundTag()));
    }
    static void wear(ServerPlayer p,CompoundTag kit){
        if(!kit.contains(KEY))return;
        var c=slot(p);int i=kit.getInt(KEY);
        if(c==null||i>=c.getContainerSize())return;
        var item=new ItemStack(Starless.amulet());
        item.getOrCreateTag().putBoolean(TEMP,true);
        c.setItem(i,item);c.setChanged();
    }
    static void restore(ServerPlayer p,CompoundTag kit){
        if(!kit.contains(KEY))return;
        var c=slot(p);int i=kit.getInt(KEY);
        if(c==null||i>=c.getContainerSize())return;
        var current=c.getItem(i);
        if(current.is(Starless.amulet())&&current.hasTag()&&current.getTag().getBoolean(TEMP)){
            c.setItem(i,ItemStack.of(kit.getCompound("SavedNecklace")));c.setChanged();
        }
    }
}
