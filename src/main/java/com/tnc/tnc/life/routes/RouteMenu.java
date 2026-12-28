package com.tnc.tnc.life.routes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
public final class RouteMenu extends AbstractContainerMenu {
    private long began=-1, last=-1;
    private int pending=-1;
    private final DataSlot offer=DataSlot.standalone();
    private boolean committed;
    public int offer(){return offer.get();}
    private int currentOffer(){
        if(viewer instanceof net.minecraft.server.level.ServerPlayer p && level.getBlockEntity(pos) instanceof RouteNodeEntity n){
            if(!RelicChamber.installed(n))return 0;
            if(RelicChamber.seconds(n)>0)return -RelicChamber.seconds(n);
            return RelicChamber.quote(p);
        }
        return -1;
    }
    private final Player viewer;
    @Override public void broadcastChanges(){
        if(kind()==RouteKind.PULSE_PRESS&&!level.isClientSide&&level.getBlockEntity(pos) instanceof RouteNodeEntity press)
            offer.set(PulsePress.balance(press));
        if(kind()==RouteKind.DIGEST&&!level.isClientSide)offer.set(currentOffer());
        super.broadcastChanges();
    }
    private boolean confirm(Player player,int code){
        if(!(player instanceof net.minecraft.server.level.ServerPlayer sp)||player!=viewer||sp.containerMenu!=this||
           !stillValid(sp)||!(level.getBlockEntity(pos) instanceof RouteNodeEntity n))return false;
        if(code==4){began=-1;committed=false;return true;}
        int amount=switch(code){case 1->0;case 2->1200;case 3->300;default->-1;};
        if(committed||amount<0||currentOffer()!=amount||!getCarried().isEmpty()){began=-1;return false;}
        long now=level.getGameTime();
        if(began<0||last+8<now||pending!=amount){began=now;pending=amount;}
        last=now;
        if(now-began<40)return true;
        committed=true;
        return RelicChamber.commit(sp,n,amount);
    }
    public final BlockPos pos;private final net.minecraft.world.level.Level level;private final Container inventory;private final ContainerData data;
    public RouteMenu(int id,Inventory player,FriendlyByteBuf buf){this(id,player,buf.readBlockPos(),buf.readVarInt());}
    private static ContainerData initialData(int kind){var d=new SimpleContainerData(7);d.set(5,Math.max(0,Math.min(RouteKind.values().length-1,kind)));return d;}
    private RouteMenu(int id,Inventory player,BlockPos pos,int kind){this(id,player,new SimpleContainer(10),initialData(kind),pos);}
    public RouteMenu(int id,Inventory player,RouteNodeEntity be){this(id,player,be.inventory,be.data,be.getBlockPos());}
    private RouteMenu(int id,Inventory player,Container container,ContainerData data,BlockPos pos){super(RouteContent.MENU.get(),id);this.viewer=player.player;this.level=player.player.level();this.pos=pos;this.inventory=container;this.data=data;
        if(kind()==RouteKind.DIGEST){
            offer.set(currentOffer());addDataSlot(offer);
            for(int i=0;i<9;i++)addSlot(new Slot(container,RootWorks.INPUTS[i],17+i*18,60){
                public boolean mayPlace(ItemStack stack){return RootWorks.yieldOf(stack)>0;}
            });
            addSlot(new Slot(container,4,153,85){public boolean mayPlace(ItemStack stack){return false;}});
        }else{
        for(int i=0;i<4;i++)addSlot(new Slot(container,i,20+i*20,60){public boolean mayPlace(ItemStack stack){return kind()!=RouteKind.CHARGER||getContainerSlot()==0&&stack.getItem() instanceof ManaCharged c&&c.manaCapacity()>0;}});addSlot(new Slot(container,4,113,60){public boolean mayPlace(ItemStack stack){return false;}});addSlot(new Slot(container,5,153,60){public boolean mayPlace(ItemStack stack){return false;}});
        }
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(player,c+r*9+9,17+c*18,139+r*18));for(int c=0;c<9;c++)addSlot(new Slot(player,c,17+c*18,197));addDataSlots(data);if(kind()==RouteKind.PULSE_PRESS)addDataSlot(offer);
    }
    public int value(int i){if((i==0||i==1)&&level.getBlockEntity(pos) instanceof RouteNodeEntity n)return i==0?n.mana:n.kind().capacity;return data.get(i);}
    public RouteKind kind(){return RouteKind.values()[Math.max(0,Math.min(RouteKind.values().length-1,value(5)))];}
    @Override public boolean stillValid(Player p){return p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64&&(!(p instanceof net.minecraft.server.level.ServerPlayer sp)||sp.serverLevel().getBlockEntity(pos) instanceof RouteNodeEntity be&&be.inventory==inventory&&be.mayUse(sp));}
    @Override public boolean clickMenuButton(Player p,int id){if(kind()==RouteKind.DIGEST)return confirm(p,id);if(id==0&&p instanceof net.minecraft.server.level.ServerPlayer sp&&stillValid(p)&&sp.serverLevel().getBlockEntity(pos) instanceof RouteNodeEntity be)return be.requestManual(sp);return false;}
    @Override public ItemStack quickMoveStack(Player p,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var stack=slot.getItem();var old=stack.copy();int start=kind()==RouteKind.DIGEST?10:6;if(index<start){if(!moveItemStackTo(stack,start,slots.size(),true))return ItemStack.EMPTY;}else if(!moveItemStackTo(stack,0,kind()==RouteKind.DIGEST?9:kind()==RouteKind.CHARGER?1:4,false))return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();return old;}
}
