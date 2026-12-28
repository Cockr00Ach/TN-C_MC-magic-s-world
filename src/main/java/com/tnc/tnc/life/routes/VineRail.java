package com.tnc.tnc.life.routes;

import com.tnc.tnc.home.HousingService;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import java.util.UUID;

/** Cargo stays in this block until the next owner actually accepts it. */
public final class VineRail extends DirectionalBlock implements EntityBlock {
    public VineRail(){
        super(Properties.copy(Blocks.OAK_PLANKS).strength(1).noOcclusion().noCollission()
            .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
    public BlockState getStateForPlacement(BlockPlaceContext c){
        return defaultBlockState().setValue(FACING,c.getNearestLookingDirection());
    }
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Cargo(p,s);}
    public void setPlacedBy(Level l,BlockPos p,BlockState s,LivingEntity e,ItemStack stack){
        if(!l.isClientSide && e instanceof Player && l.getBlockEntity(p) instanceof Cargo c){
            c.owner=e.getUUID(); c.setChanged();
        }
    }
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
        return !l.isClientSide && t==RouteContent.VINE_CARGO.get()
            ? (world,p,state,be)->((Cargo)be).advance((ServerLevel)world) : null;
    }
    public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand);
        if(!stack.isEmpty())return InteractionResult.PASS;
        if(l.isClientSide)return InteractionResult.SUCCESS;
        if(!(l.getBlockEntity(p) instanceof Cargo c)||!player.getUUID().equals(c.owner)||
           !RouteAccess.allowed((ServerLevel)l,p,c.owner))return InteractionResult.FAIL;
        if(stack.isEmpty() && player.isShiftKeyDown()){
            if(!c.stack.isEmpty()){player.getInventory().placeItemBackInInventory(c.stack);c.change(ItemStack.EMPTY);}
            else l.setBlock(p,s.setValue(FACING,hit.getDirection()),3);

        }
        player.displayClientMessage(Component.literal("藤轨 · "+l.getBlockState(p).getValue(FACING).getName()+" · ")
          .append(c.stack.isEmpty()?Component.literal("空闲"):c.stack.getHoverName().copy().append(" ×"+c.stack.getCount())),true);
        return InteractionResult.CONSUME;
    }
    public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!s.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof Cargo c&&!c.stack.isEmpty()){
            var held=c.stack;c.stack=ItemStack.EMPTY;
            Containers.dropItemStack(l,p.getX()+.5,p.getY()+.5,p.getZ()+.5,held);
        }
        super.onRemove(s,l,p,next,moving);
    }

    // Only intermediate products travel. Final goods and unrelated by-products stay in the machine.
    static int input(RouteKind k, ItemStack stack){
        if(k==RouteKind.PITCHER && (stack.is(RouteContent.item("wet_iron_grit"))||stack.is(RouteContent.item("wet_gold_grit"))))return 0;
        if(k==RouteKind.DRYER && stack.is(Items.PAPER))return 1;
        if(k==RouteKind.LOOM && stack.is(RouteContent.item("botanical_mana_filament")))return 0;
        return -1;
    }
    static RouteKind destination(RouteKind source){
        return switch(source){
            case JAW -> RouteKind.PITCHER;
            case PAPER_PRESS -> RouteKind.DRYER;
            case EXTRACTOR -> RouteKind.LOOM;
            default -> null;
        };
    }

    public static final class Cargo extends BlockEntity {
        UUID owner;
        ItemStack stack=ItemStack.EMPTY;
        long arrival;
        static final int TRAVEL=12;
        public Cargo(BlockPos p,BlockState s){super(RouteContent.VINE_CARGO.get(),p,s);}
        void change(ItemStack next){
            stack=next;arrival=level.getGameTime();setChanged();
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
        }
        private boolean allowed(ServerLevel l,BlockPos p){
            if(!RouteAccess.allowed(l,p,owner))return false;
            var a=HousingService.ownedAt(l,worldPosition);var b=HousingService.ownedAt(l,p);
            return a==null?b==null:b!=null&&a.id().equals(b.id());
        }
        private IItemHandler port(RouteNodeEntity node,Direction side){
            return node.mayUseOwner(owner)?node.getCapability(ForgeCapabilities.ITEM_HANDLER,side).resolve().orElse(null):null;
        }
        // Walk loaded blocks only, without caching capabilities or force-loading chunks.
        int receivable(ServerLevel l,RouteKind wanted,ItemStack offer){
            Cargo rail=this;
            for(int i=0;i<32;i++){
                var out=rail.getBlockState().getValue(FACING);
                var p=rail.worldPosition.relative(out);
                if(!l.hasChunkAt(p))return 0;
                var target=l.getBlockEntity(p);
                if(!rail.allowed(l,p))return 0;
                if(target instanceof RouteNodeEntity n)return n.kind()==RouteKind.TREE
                    ?RootPort.transfer(l,n,owner,offer,false)
                    :n.kind()==wanted&&input(wanted,offer)>=0&&n.mayUseOwner(owner)?offer.getCount():0;
                if(!(target instanceof Cargo next)||!owner.equals(next.owner)||next==this||
                   next.getBlockState().getValue(FACING)==out.getOpposite())return 0;
                rail=next;
            }
            return 0;
        }
        void advance(ServerLevel l){
            long time=l.getGameTime();
            if((time+worldPosition.asLong())%4!=0||owner==null||(!stack.isEmpty()&&time-arrival<TRAVEL))return;
            Direction out=getBlockState().getValue(FACING);
            boolean pull=stack.isEmpty();
            var p=worldPosition.relative(pull?out.getOpposite():out);
            if(!l.hasChunkAt(p))return;
            var other=l.getBlockEntity(p);
            if(!(other instanceof RouteNodeEntity)&&!(other instanceof Cargo))return;
            if(pull&&other instanceof Cargo)return;
            if(!RouteAccess.allowed(l,worldPosition,owner)||!allowed(l,p))return;
            if(other instanceof Cargo next){
                if(owner.equals(next.owner)&&next.stack.isEmpty()&&next.getBlockState().getValue(FACING)!=out.getOpposite()){
                    next.change(stack);change(ItemStack.EMPTY);
                }
                return;
            }
            var node=(RouteNodeEntity)other;
            if(!pull&&node.kind()==RouteKind.TREE){
                int accepted=RootPort.transfer(l,node,owner,stack,true);
                if(accepted>0)change(stack.copyWithCount(stack.getCount()-accepted));
                return;
            }
            var handler=port(node,pull?out:out.getOpposite());
            if(handler==null)return;
            if(pull){
                RouteKind wanted=destination(node.kind());
                if(wanted==null&&node.kind()!=RouteKind.PITCHER&&node.kind()!=RouteKind.LOOM&&node.kind()!=RouteKind.DRYER)return;
                var offer=handler.extractItem(4,8,true);
                if(offer.isEmpty())return;
                int amount=receivable(l,wanted,offer);
                if(amount<1)return;
                var batch=handler.extractItem(4,amount,false);
                if(!batch.isEmpty())change(batch);
            }else{
                int slot=input(node.kind(),stack);
                if(slot<0)return;
                var rest=handler.insertItem(slot,stack.copy(),false);
                if(rest.getCount()<stack.getCount())change(rest);
            }
        }
        protected void saveAdditional(CompoundTag t){
            super.saveAdditional(t);if(owner!=null)t.putUUID("Owner",owner);
            t.put("Cargo",stack.save(new CompoundTag()));t.putLong("Arrival",arrival);
        }
        public void load(CompoundTag t){
            super.load(t);owner=t.hasUUID("Owner")?t.getUUID("Owner"):null;
            stack=ItemStack.of(t.getCompound("Cargo"));arrival=t.getLong("Arrival");
        }
        public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
        public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    }
}
