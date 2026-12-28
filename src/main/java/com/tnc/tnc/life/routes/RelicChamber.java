package com.tnc.tnc.life.routes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import java.util.LinkedHashMap;


/** A separate, deliberate transaction. Ordinary slots never accept a star. */
final class RelicChamber {
    private static final String INSTALLED="RelicChamber", LEFT="StarSeconds", RATE="StarRate", DAY="TncStarDay";
    static boolean installed(RouteNodeEntity n){return n.getPersistentData().getBoolean(INSTALLED);}
    static int seconds(RouteNodeEntity n){return n.getPersistentData().getInt(LEFT);}
    private static CompoundTag ledger(ServerPlayer p){
        var root=p.getPersistentData();
        if(!root.contains(Player.PERSISTED_NBT_TAG,10))root.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }
    static int quote(ServerPlayer p){
        var t=ledger(p);
        return t.contains(DAY)&&t.getLong(DAY)>=day(p)?300:1200;
    }
    private static long day(ServerPlayer p){return Math.floorDiv(p.serverLevel().getServer().overworld().getDayTime(),24000L);}
    static boolean plain(ItemStack s){return !s.isEmpty()&&!s.hasTag()&&!s.serializeNBT().contains("ForgeCaps");}
    static boolean commit(ServerPlayer p,RouteNodeEntity n,int quoted){
        if(n.kind()!=RouteKind.DIGEST||n.isRemoved()||p.isSpectator()||!p.isAlive()||!n.mayUse(p)
           ||n.getLevel()!=p.serverLevel()||seconds(n)>0)return false;
        boolean upgrade=!installed(n);
        if(quoted!=(upgrade?0:quote(p)))return false;
        var needed=new LinkedHashMap<Item,Integer>();
        if(upgrade){
            needed.put(RouteContent.item("resonance_gel"),1);
            needed.put(RouteContent.item("mist_cloth"),1);
            needed.put(RouteContent.item("radiant_gold"),2);
            needed.put(RouteContent.item("foldleaf_film"),1);
        }else needed.put(Items.NETHER_STAR,2);
        // Plan deductions before mutating anything. Excludes offhand, cursor, armour and protected stacks.
        var takes=new LinkedHashMap<Integer,Integer>();
        var slots=p.getInventory().items;
        for(int i=0;i<slots.size();i++){
            var s=slots.get(i);
            int want=needed.getOrDefault(s.getItem(),0);
            if(want<=0||!plain(s))continue;
            int amount=Math.min(want,s.getCount());
            needed.put(s.getItem(),want-amount);
            takes.put(i,amount);
        }
        if(needed.values().stream().anyMatch(v->v>0)){
            p.displayClientMessage(Component.literal(upgrade?"缺少改装材料，未扣除物品":"背包须有两颗普通凋灵之星，保留最后一颗"),true);
            return false;
        }
        var t=n.getPersistentData();
        if(upgrade){
            takes.forEach((i,c)->slots.get(i).shrink(c));
            t.putBoolean(INSTALLED,true);
        }else{
            slots.get(takes.keySet().iterator().next()).shrink(1);
            ledger(p).putLong(DAY,day(p));
            t.putInt(RATE,quoted/150);
            t.putInt(LEFT,150);
        }
        p.getInventory().setChanged();
        n.setChanged();
        p.serverLevel().sendBlockUpdated(n.getBlockPos(),n.getBlockState(),n.getBlockState(),2);
        return true;
    }
    static boolean release(RouteNodeEntity n){
        int left=seconds(n);
        if(left<=0)return false;
        int rate=n.getPersistentData().getInt(RATE);
        if((rate!=2&&rate!=8)||n.kind().capacity-n.mana<rate){
            n.status="星核暂歇 · 请导出魔力";
            return true;
        }
        n.receive(rate);
        n.getPersistentData().putInt(LEFT,left-1);
        n.status="星核 · "+rate+" M/s · 余 "+(left-1)+" 秒";
        n.setChanged();
        return true;
    }
}
