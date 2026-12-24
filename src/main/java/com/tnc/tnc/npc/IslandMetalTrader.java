package com.tnc.tnc.npc;

import com.tnc.tnc.TNMod;
import com.tnc.tnc.adventure.*;
import com.tnc.tnc.home.*;
import com.tnc.tnc.warrior.forge.BlankBenchBlock;
import com.tnc.tnc.world.SkyIslandWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=TNMod.MODID)
public final class IslandMetalTrader {
    private static final String SKU="TncMetalOffer", STOCK="TncMetalStock", DAY="TncMetalMarketDay";
    static long day(long time){return Math.floorDiv(time,24000L);}
    private static long today(DwarfResident d){return day(d.getServer().overworld().getDayTime());}

    // Count successful arrivals, including sold-out and unloaded merchants.
    static final class Market extends SavedData {
        private long date=Long.MIN_VALUE;
        private int arrivals;
        static Market load(CompoundTag tag){
            var market=new Market();
            market.date=tag.getLong("Day");
            market.arrivals=tag.getInt("Arrivals");
            return market;
        }
        @Override public CompoundTag save(CompoundTag tag){
            tag.putLong("Day",date);
            tag.putInt("Arrivals",arrivals);
            return tag;
        }
        int remaining(long now){
            if(now>date){
                date=now;
                arrivals=0;
                setDirty();
            }
            return now==date ? 3-arrivals : 0;
        }
        void arrived(){arrivals++;setDirty();}
    }
    // Only the ordinary metal slot of a blank recipe. Never resolve trophies or general ingot tags.
    enum Offer {
        IRON(1,20,32), GOLD(3,40,24), SPIRIT(4,100,16), RADIANT(5,200,16);
        final int rank, price, amount;
        Offer(int rank,int price,int amount){this.rank=rank;this.price=price;this.amount=amount;}
        Item item(){return BlankBenchBlock.metal(rank);}
    }
    static boolean merchant(DwarfResident d){return d.getPersistentData().contains(SKU);}
    static Offer offer(DwarfResident d){
        String key=d.getPersistentData().getString(SKU);
        for(var o:Offer.values()) if(o.name().equals(key))return o;
        return null;
    }
    static void prepare(DwarfResident d,Offer o){
        if(merchant(d))return;
        var tag=d.getPersistentData();
        tag.putString(SKU,o.name());
        tag.putInt(STOCK,o.amount);
        tag.putLong(DAY,today(d));
        d.setCustomName(Component.literal("矮人行商 · ").append(o.item().getDescription()));
        d.setCustomNameVisible(true);
        d.setPersistenceRequired();
        d.setNoAi(true);
    }
    static boolean expired(DwarfResident d){
        return !d.getPersistentData().contains(DAY) || today(d)!=d.getPersistentData().getLong(DAY)
            || d.getPersistentData().getInt(STOCK)<=0 || offer(d)==null;
    }
    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.level instanceof ServerLevel l)
            || l.getGameTime()%100!=0 || l.players().isEmpty()
            || l!=SkyIslandWorlds.island(l.getServer()) || !SkyIslandAnchors.isComplete(l))return;
        var market=l.getDataStorage().computeIfAbsent(Market::load,Market::new,"tnc_metal_market");
        int remaining=market.remaining(day(l.getServer().overworld().getDayTime()));
        if(remaining<=0)return;
        var players=l.players().stream().filter(p->!p.isSpectator() && p.isAlive() && TownProtection.town(l,p.blockPosition())).toList();
        if(players.isEmpty())return;
        for(int i=0;i<remaining;i++){
            if(!spawn(l,players.get(l.random.nextInt(players.size()))))break;
            market.arrived();
        }
    }
    private static boolean spawn(ServerLevel l,ServerPlayer player){
        var origin=player.blockPosition();
        for(int i=0;i<40;i++){
            var column=origin.offset(l.random.nextInt(57)-28,0,l.random.nextInt(57)-28);
            if(!l.hasChunkAt(column) || column.distSqr(origin)<64)continue;
            BlockPos pos=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,column);
            if(Math.abs(pos.getY()-origin.getY())>4 || !TownProtection.town(l,pos)
                || HousingService.plotAt(l,pos)!=null || HousingService.isOwnedPosition(l,pos)
                || !l.getBlockState(pos.below()).isSolidRender(l,pos.below())
                || !l.isEmptyBlock(pos) || !l.isEmptyBlock(pos.above())
                || !l.getEntitiesOfClass(DwarfResident.class,new AABB(pos).inflate(24),IslandMetalTrader::merchant).isEmpty()
                || !l.getEntities(null,new AABB(pos).inflate(1)).isEmpty())continue;
            var d=TNNpcs.CLAN_RESIDENTS.get(DwarfTrade.ORE_SORTER).get().create(l);
            if(d==null)return false;
            d.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,l.random.nextFloat()*360,0);
            if(!l.noCollision(d))continue;
            var offers=Offer.values();
            prepare(d,offers[l.random.nextInt(offers.length)]);
            if(l.addFreshEntity(d))return true;
        }
        return false;
    }
    static boolean nearby(ServerPlayer p,DwarfResident d){
        return p.isAlive() && !p.isSpectator() && d.isAlive() && d.level()==p.level()
            && p.distanceToSqr(d)<=36 && !expired(d);
    }
    static void open(ServerPlayer p,DwarfResident d){
        if(!nearby(p,d))return;
        var o=offer(d);
        p.openMenu(new SimpleMenuProvider((id,inv,user)->new Shop(id,p,d),
            Component.literal("矮人行商 · "+o.price+"铜/件 · 点击购买")));
    }
    static void buy(ServerPlayer p,DwarfResident d){
        if(!nearby(p,d))return;
        var o=offer(d);
        var inv=p.getInventory();
        var unit=new ItemStack(o.item());
        int slot=inv.getSlotWithRemainingSpace(unit);
        if(slot<0)slot=inv.getFreeSlot();
        if(slot<0){p.displayClientMessage(Component.literal("背包已满"),true);return;}
        var purse=AdventureService.profile(p);
        if(!purse.debit(o.price,"矮人行商 · "+unit.getHoverName().getString())){
            p.displayClientMessage(Component.literal("钱币不足，需要 "+o.price+" 铜"),true);return;
        }
        if(inv.getItem(slot).isEmpty())inv.setItem(slot,unit);
        else inv.getItem(slot).grow(1);
        inv.setChanged();
        var tag=d.getPersistentData();
        tag.putInt(STOCK,tag.getInt(STOCK)-1);
        AdventureSavedData.get(p.server).setDirty();
        AdventureService.sync(p,false,"");
        p.displayClientMessage(Component.literal("购入 ").append(o.item().getDescription()).append(" ×1，余款 "+purse.coins()+" 铜"),true);
    }
    static final class Shop extends ChestMenu {
        final DwarfResident seller;
        Shop(int id,ServerPlayer p,DwarfResident seller){
            super(MenuType.GENERIC_9x1,id,p.getInventory(),new SimpleContainer(9),1);
            this.seller=seller;
            refresh();
        }
        private void refresh(){
            int left=seller.getPersistentData().getInt(STOCK);
            getContainer().setItem(4,left<=0?ItemStack.EMPTY:new ItemStack(offer(seller).item(),left));
        }
        @Override public boolean stillValid(Player p){return p instanceof ServerPlayer s && nearby(s,seller);}
        @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
        @Override public void broadcastChanges(){refresh();super.broadcastChanges();}
        @Override public void clicked(int slot,int button,ClickType type,Player p){
            if(slot==4 && button==0 && type==ClickType.PICKUP && getCarried().isEmpty() && p instanceof ServerPlayer s)
                buy(s,seller);
            refresh();
            sendAllDataToRemote();
        }
    }
}
