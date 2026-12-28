package com.tnc.tnc.life.routes;

import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import appeng.api.storage.MEStorage;
import appeng.api.stacks.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.config.*;
import appeng.api.implementations.menuobjects.*;
import appeng.menu.locator.*;
import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.MenuOpener;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.api.inventories.*;
import net.minecraft.world.SimpleContainer;
import java.util.UUID;

/** One ephemeral terminal per viewer. Inventory stays in the existing world ledger. */
final class TreeME extends ItemMenuHost implements IPortableTerminal, MEStorage, ISegmentedInventory {
    private static final TicketType<ChunkPos> VISIT=TicketType.create("tnc_tree_visit",
        java.util.Comparator.comparingLong(ChunkPos::toLong),100);
    record Address(UUID id,int rev,boolean remote,boolean craft) implements MenuLocator {
        public <T> T locate(Player player,Class<T> type){
            TreeME h=new TreeME(player,this);
            if(!type.isInstance(h)||player instanceof ServerPlayer&&h.resolve()==null)return null;
            return type.cast(h);
        }
    }
    static void register(){
        MenuLocators.register(Address.class,(a,b)->b.writeUUID(a.id).writeInt(a.rev).writeBoolean(a.remote).writeBoolean(a.craft),
            b->new Address(b.readUUID(),b.readInt(),b.readBoolean(),b.readBoolean()));
    }
    static ServerLevel world(ServerPlayer p,TreeLedger.Tree tree){
        for(var l:p.server.getAllLevels())if(TreeLedger.level(l).equals(tree.level))return l;
        return null;
    }
    static void visit(ServerLevel l,TreeLedger.Tree t){
        var pos=new ChunkPos(t.pos);
        l.getChunkSource().addRegionTicket(VISIT,pos,2,pos);
    }
    static void open(ServerPlayer p,TreeLedger.Tree t,boolean remote){
        var l=world(p,t);
        if(l==null||!TreeSeal.permits(t,p,TreeSeal.VIEW))return;
        if(remote){visit(l,t);l.getChunkAt(t.pos);}
        if(!(l.getBlockEntity(t.pos) instanceof RouteNodeEntity n)||!TreeLedger.matches(t,n)){
            p.displayClientMessage(Component.literal("树叶失联 · 请确认生命之树仍在原处"),true);return;
        }
        boolean craft=t.crafting&&TreeLedger.active(n)&&TreeSeal.permits(t,p,TreeSeal.STORE|TreeSeal.TAKE);
        if(!launch(p,new Address(t.id,t.revision,remote,craft)))
            p.displayClientMessage(Component.literal("树根暂未响应，请检查共享权限"),true);
    }
    private static boolean launch(ServerPlayer p,Address a){
        return a.craft?MenuOpener.open(CraftingTermMenu.TYPE,p,a):MenuOpener.open(MEStorageMenu.TYPE,p,a);
    }
    private InternalInventory worktop;
    @Override public InternalInventory getSubInventory(net.minecraft.resources.ResourceLocation key){
        if(!address.craft||!appeng.parts.reporting.CraftingTerminalPart.INV_CRAFTING.equals(key))return null;
        if(worktop==null){
            var data=getPlayer() instanceof ServerPlayer sp?TreeLedger.get(sp.serverLevel()).desk(sp.getUUID()):new SimpleContainer(9);
            worktop=new BaseInternalInventory(){
                public int size(){return 9;}
                public ItemStack getStackInSlot(int slot){return data.getItem(slot);}
                public void setItemDirect(int slot,ItemStack s){data.setItem(slot,s);}
                public void sendChangeNotification(int slot){data.setChanged();}
            };
        }
        return worktop;
    }
    final Address address;
    RouteNodeEntity node;
    final appeng.util.ConfigManager config=new appeng.util.ConfigManager(()->{});
    TreeME(Player p,Address a){
        super(p,null,new ItemStack(RouteContent.item(a.remote?"travelling_leaf":"life_tree")));
        address=a;
        config.registerSetting(Settings.SORT_BY,SortOrder.NAME);
        config.registerSetting(Settings.VIEW_MODE,ViewItems.ALL);
        config.registerSetting(Settings.SORT_DIRECTION,SortDir.ASCENDING);
    }
    public Component getDescription(){return Component.literal("生命之树");}
    public MEStorage getInventory(){return this;}
    public appeng.api.util.IConfigManager getConfigManager(){return config;}
    public ItemStack getMainMenuIcon(){return getItemStack();}
    public void returnToMainMenu(Player p,appeng.menu.ISubMenu sub){
        if(p instanceof ServerPlayer sp&&resolve()!=null)launch(sp,address);
    }
    public boolean onBroadcastChanges(net.minecraft.world.inventory.AbstractContainerMenu m){
        return isClientSide()||resolve()!=null;
    }
    public double extractAEPower(double amount,Actionable mode,PowerMultiplier multiplier){
        return isClientSide()||resolve()!=null&&TreeLedger.active(node)?amount:0;
    }
    boolean bound(ItemStack s){
        var tag=s.getTag();
        return s.is(RouteContent.item("travelling_leaf"))&&tag!=null&&tag.hasUUID("Tree")
            &&address.id.equals(tag.getUUID("Tree"))&&address.rev==tag.getInt("Rev");
    }
    TreeLedger.Tree resolve(){
        if(!(getPlayer() instanceof ServerPlayer p))return null;
        var tree=TreeLedger.get(p.serverLevel()).trees.get(address.id);
        if(tree==null||tree.revision!=address.rev||!TreeSeal.permits(tree,p,TreeSeal.VIEW))return null;
        var l=world(p,tree);
        if(l==null||!l.hasChunkAt(tree.pos))return null;
        if(address.remote){
            if(!bound(p.getMainHandItem())&&!bound(p.getOffhandItem()))return null;
        }else if(l!=p.serverLevel()||p.distanceToSqr(Vec3.atCenterOf(tree.pos))>64)return null;
        if(!(l.getBlockEntity(tree.pos) instanceof RouteNodeEntity n)||!TreeLedger.matches(tree,n)||!n.mayUseOwner(tree.owner))return null;
        if(address.craft&&(!tree.crafting||!TreeLedger.active(n)||!TreeSeal.permits(tree,p,TreeSeal.STORE|TreeSeal.TAKE)))return null;
        node=n;
        return tree;
    }
    public void getAvailableStacks(KeyCounter out){
        var tree=resolve();
        if(tree==null||!TreeLedger.active(node))return;
        for(var page:tree.pages.values())for(int i=0;i<54;i++){
            var s=page.getItem(i);
            if(!s.isEmpty())out.add(AEItemKey.of(s),s.getCount());
        }
    }
    public long insert(AEKey k,long amount,Actionable mode,IActionSource src){
        return move(k,amount,mode,true);
    }
    public long extract(AEKey k,long amount,Actionable mode,IActionSource src){
        return move(k,amount,mode,false);
    }
    private long move(AEKey k,long amount,Actionable mode,boolean put){
        if(amount<=0||!(k instanceof AEItemKey key))return 0;
        var tree=resolve();
        if(tree==null||!TreeLedger.active(node))return 0;
        if(!TreeSeal.permits(tree,(ServerPlayer)getPlayer(),put?TreeSeal.STORE:TreeSeal.TAKE))return 0;
        if(put&&(tree.pageCount()>TreeLedger.pages(node)||key.toStack().is(RouteContent.item("travelling_leaf"))||key.toStack().is(RouteContent.item("life_tree"))))return 0;
        return TreeTransfer.move(tree,TreeLedger.get((ServerLevel)node.getLevel()),TreeLedger.pages(node),
            key.toStack(),amount,mode==Actionable.MODULATE,put);
    }
    static void report(ServerPlayer p,net.minecraftforge.network.simple.SimpleChannel ch){
        if(!(p.containerMenu instanceof MEStorageMenu menu)||!(menu.getHost() instanceof TreeME host))return;
        var t=host.resolve();
        if(t==null){p.closeContainer();return;}
        var n=host.node;
        if(host.address.remote)visit((ServerLevel)n.getLevel(),t);
        int used=0;
        for(var page:t.pages.values())for(int i=0;i<54;i++)if(!page.getItem(i).isEmpty())used++;
        boolean active=TreeLedger.active(n);
        ch.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(()->p),
          new CrownMeter.State(menu.containerId,used,active?54*TreeLedger.pages(n):0,
          active?2*n.getPersistentData().getInt("Growing"):0,active?0:1));
    }
}
