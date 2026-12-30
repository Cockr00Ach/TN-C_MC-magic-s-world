package com.tnc.tnc.life.routes;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** The ledger never enters a block entity update tag or a portable item. */
public final class TreeLedger extends SavedData {
    // Physical ingredients, separate from tree storage. Players never share a live result slot.
    final Map<UUID,SimpleContainer> desks=new HashMap<>();
    SimpleContainer desk(UUID who){
        return desks.computeIfAbsent(who,id->{
            var c=new SimpleContainer(9);
            c.addListener(ignored->setDirty());
            return c;
        });
    }
    final Map<UUID,Tree> trees=new HashMap<>();
    static final class Tree {
        final UUID id,owner;
        final Map<Integer,SimpleContainer> pages=new HashMap<>();
        String level;
        BlockPos pos;
        int revision,team=TreeSeal.DEFAULT;
        boolean sealed,crafting;
        Tree(UUID id,UUID owner,String level,BlockPos pos){this.id=id;this.owner=owner;this.level=level;this.pos=pos;}
        SimpleContainer page(int index,TreeLedger ledger){
            if(index<0||index>=64)throw new IllegalArgumentException();
            return pages.computeIfAbsent(index,k->{
                var c=new SimpleContainer(54);c.addListener(v->ledger.setDirty());return c;
            });
        }
        int pageCount(){
            int count=0;
            for(var entry:pages.entrySet())if(!entry.getValue().isEmpty())count=Math.max(count,entry.getKey()+1);
            return count;
        }
    }
    static TreeLedger get(ServerLevel l){return l.getServer().overworld().getDataStorage().computeIfAbsent(TreeLedger::load,TreeLedger::new,"tnc_life_trees_v1");}
    static TreeLedger load(CompoundTag root){
        var ledger=new TreeLedger();
        for(Tag entry:root.getList("Worktops",Tag.TAG_COMPOUND)){
            var tag=(CompoundTag)entry;
            var c=ledger.desk(tag.getUUID("Player"));
            for(Tag stack:tag.getList("Matrix",Tag.TAG_COMPOUND)){
                var s=(CompoundTag)stack;
                int slot=s.getInt("Index");
                if(slot>=0&&slot<9)c.setItem(slot,ItemStack.of(s));
            }
        }
        for(Tag entry:root.getList("Trees",Tag.TAG_COMPOUND)){
            var t=(CompoundTag)entry;
            var tree=new Tree(t.getUUID("Id"),t.getUUID("Owner"),t.getString("Level"),BlockPos.of(t.getLong("Pos")));
            tree.revision=t.getInt("Rev");
            tree.sealed=t.getBoolean("Sealed");tree.crafting=t.getBoolean("Crafting");
            if(t.contains("TeamMask"))tree.team=t.getInt("TeamMask")&15;
            for(Tag stack:t.getList("Contents",Tag.TAG_COMPOUND)){
                var s=(CompoundTag)stack;int slot=s.getInt("Index");
                tree.page(slot/54,ledger).setItem(slot%54,ItemStack.of(s));
            }
            ledger.trees.put(tree.id,tree);
        }
        return ledger;
    }
    @Override public CompoundTag save(CompoundTag root){
        var tops=new ListTag();
        desks.forEach((id,c)->{
            if(c.isEmpty())return;
            var top=new CompoundTag();top.putUUID("Player",id);
            var items=new ListTag();
            for(int i=0;i<9;i++)if(!c.getItem(i).isEmpty()){
                var item=c.getItem(i).save(new CompoundTag());item.putInt("Index",i);items.add(item);
            }
            top.put("Matrix",items);tops.add(top);
        });
        root.put("Worktops",tops);
        var list=new ListTag();
        for(Tree tree:trees.values()){
            var t=new CompoundTag();t.putUUID("Id",tree.id);t.putUUID("Owner",tree.owner);
            t.putString("Level",tree.level);t.putLong("Pos",tree.pos.asLong());t.putInt("Rev",tree.revision);t.putInt("TeamMask",tree.team);t.putBoolean("Sealed",tree.sealed);t.putBoolean("Crafting",tree.crafting);
            var stacks=new ListTag();
            tree.pages.forEach((page,c)->{
                for(int i=0;i<54;i++)if(!c.getItem(i).isEmpty()){
                    var s=c.getItem(i).save(new CompoundTag());s.putInt("Index",page*54+i);stacks.add(s);
                }
            });
            t.put("Contents",stacks);list.add(t);
        }
        root.put("Trees",list);return root;
    }
    static String level(ServerLevel l){return l.dimension().location().toString();}
    static boolean matches(Tree tree,RouteNodeEntity n){
        return tree!=null&&!tree.sealed&&!n.isRemoved()&&tree.pos.equals(n.getBlockPos())&&tree.owner.equals(n.owner)
            &&n.getLevel() instanceof ServerLevel l&&tree.level.equals(level(l))&&l.hasChunkAt(tree.pos)&&l.getBlockEntity(tree.pos)==n
            &&n.getPersistentData().hasUUID("TreeId")&&tree.id.equals(n.getPersistentData().getUUID("TreeId"));
    }
    static boolean active(RouteNodeEntity n){
        long now=n.getLevel().getGameTime();
        return n.getPersistentData().getLong("RootUntil")>now&&n.getPersistentData().getLong("RootUntil")<=now+20;
    }
    static int pages(RouteNodeEntity n){return n.getPersistentData().getInt("LeafPages");}
    static void grow(RouteNodeEntity n){
        var d=n.getPersistentData();
        int tier=n.mana>=128?64:n.mana>=32?16:n.mana>=8?4:n.mana>=2?1:0;
        if(tier==0||!n.spend(2*tier)){
            d.putInt("Seconds",0);d.putLong("RootUntil",0);n.status="休眠 · 保留库存";return;
        }
        int count=tier==d.getInt("Growing")?d.getInt("Seconds")+1:1;
        d.putInt("Growing",tier);d.putInt("Seconds",Math.min(30,count));
        if(count>=30||tier<pages(n))d.putInt("LeafPages",tier);
        if(pages(n)>0)d.putLong("RootUntil",n.getLevel().getGameTime()+20);
        n.status=count<30?"萌芽 "+count+"/30":"树冠 · "+pages(n)*54+" 格";
    }
    static void tick(ServerLevel l,RouteNodeEntity n){
        var soil=n.getBlockPos().below();
        if(!l.getBlockState(soil).is(RouteContent.SOIL.get())||!DirectionWater.near(l,soil)){
            n.getPersistentData().putInt("Seconds",0);n.getPersistentData().putLong("RootUntil",0);
            n.status="根下需魔法土，土旁放水";return;
        }
        grow(n);
    }
    private static class DirectionWater {
        static boolean near(ServerLevel l,BlockPos p){
            for(var d:net.minecraft.core.Direction.Plane.HORIZONTAL){
                var q=p.relative(d);if(l.hasChunkAt(q)&&l.getFluidState(q).is(net.minecraft.tags.FluidTags.WATER))return true;
            }
            return false;
        }
    }
    static boolean allowed(ServerPlayer p,UUID owner){
        if(owner==null)return false;
        if(owner.equals(p.getUUID()))return true;
        if(!net.minecraftforge.fml.ModList.get().isLoaded("ftbteams"))return false;
        try {
            Object api=Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI").getMethod("api").invoke(null);
            Object mgr=Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API").getMethod("getManager").invoke(api);
            return Boolean.TRUE.equals(Class.forName("dev.ftb.mods.ftbteams.api.TeamManager")
                .getMethod("arePlayersInSameTeam",UUID.class,UUID.class).invoke(mgr,owner,p.getUUID()));
        }catch(ReflectiveOperationException|RuntimeException ignored){return false;}
    }
    static void use(ServerPlayer p,RouteNodeEntity n,InteractionHand hand,net.minecraft.core.Direction faceHit){
        var l=p.serverLevel();var ledger=get(l);var d=n.getPersistentData();var held=p.getItemInHand(hand);
        if(TreeSeal.restore(p,n,held,ledger))return;
        if(held.getItem() instanceof TreeSeal&&n.mayUse(p)&&!p.isSpectator()){
            for(var lost:ledger.trees.values()){
                if(lost.sealed&&lost.owner.equals(p.getUUID())&&lost.level.equals(level(l))&&lost.pos.equals(n.getBlockPos())
                   &&(!d.hasUUID("TreeId")||d.getUUID("TreeId").equals(lost.id))){
                    lost.sealed=false;lost.revision++;d.putUUID("TreeId",lost.id);n.setChanged();ledger.setDirty();
                    p.displayClientMessage(Component.literal("已在原址找回树心，先前封印作废"),true);return;
                }
            }
        }
        boolean leaf=held.is(RouteContent.item("travelling_leaf"));
        if(!d.hasUUID("TreeId")){
            Tree tree=null;
            if(n.owner.equals(p.getUUID())&&leaf&&held.hasTag()&&held.getTag().hasUUID("Tree")){
                tree=ledger.trees.get(held.getTag().getUUID("Tree"));
                if(tree==null||tree.sealed||!tree.owner.equals(p.getUUID())||!tree.level.equals(level(l))||!l.hasChunkAt(tree.pos)
                        ||l.getBlockEntity(tree.pos) instanceof RouteNodeEntity old&&matches(tree,old)){
                    p.displayClientMessage(Component.literal("旧树仍在或尚未加载，不能移植"),true);return;
                }
                tree.pos=n.getBlockPos();tree.revision++;
            }
            if(tree==null){
                tree=new Tree(UUID.randomUUID(),n.owner,level(l),n.getBlockPos());ledger.trees.put(tree.id,tree);
            }
            d.putUUID("TreeId",tree.id);n.setChanged();ledger.setDirty();
        }
        var tree=ledger.trees.get(d.getUUID("TreeId"));
        if(!matches(tree,n)||!TreeSeal.permits(tree,p,TreeSeal.VIEW)){
            p.displayClientMessage(Component.literal(tree!=null&&tree.sealed?"树心已封存，请使用原封印":"树心未授权或已移植"),true);return;
        }
        if(held.getItem() instanceof TreeSeal){TreeSeal.apply(p,n,tree,held,ledger);return;}
        if(held.is(RouteContent.item("tree_desk"))){
            if(!n.mayUse(p)||tree.crafting||!net.minecraftforge.fml.ModList.get().isLoaded("ae2")){
                p.displayClientMessage(Component.literal(tree.crafting?"树下合成已启用":"需要树主操作及 AE2 终端支持"),true);
                return;
            }
            tree.crafting=true;ledger.setDirty();
            if(!p.isCreative())held.shrink(1);
            p.displayClientMessage(Component.literal("树下合成已启用 · 合成格个人独享，仓库仍与队友共享"),true);
            return;
        }
        if(RootPort.configure(p,n,hand))return;
        if(leaf){
            if(p.isShiftKeyDown()&&!TreeSeal.permits(tree,p,TreeSeal.MANAGE))return;
            if(p.isShiftKeyDown()){tree.revision++;ledger.setDirty();}
            held.getOrCreateTag().putUUID("Tree",tree.id);held.getOrCreateTag().putInt("Rev",tree.revision);
            p.displayClientMessage(Component.literal(p.isShiftKeyDown()?"旧叶已失效，当前叶片重新绑定":"随身树叶已绑定"),true);return;
        }
        if(net.minecraftforge.fml.ModList.get().isLoaded("ae2")) TreeME.open(p,tree,false);
        else open(p,n,tree,0,false);
    }
    static void open(ServerPlayer p,RouteNodeEntity n,Tree tree,int index,boolean remote){
        if(!TreeSeal.permits(tree,p,TreeSeal.VIEW))return;
        int limit=pages(n);int total=Math.max(limit,tree.pageCount());
        if(index<0||index>=total){p.displayClientMessage(Component.literal(n.status),true);return;}
        var page=tree.page(index,get(p.serverLevel()));
        var title=Component.literal("生命之树  "+(index+1)+"/"+total+"  "+(active(n)?limit*54+"格":"休眠"));
        p.openMenu(new SimpleMenuProvider((id,inv,player)->new Window(id,inv,page,n,tree,index,remote),title));
    }
    static final class Window extends ChestMenu {
        final RouteNodeEntity n;final Tree tree;final int index,rev;final boolean remote;
        Window(int id,Inventory inv,SimpleContainer c,RouteNodeEntity node,Tree t,int page,boolean far){
            super(MenuType.GENERIC_9x6,id,inv,c,6);n=node;tree=t;index=page;remote=far;rev=tree.revision;
        }
        public boolean stillValid(Player p){
            return p instanceof ServerPlayer sp&&sp.serverLevel()==n.getLevel()&&matches(tree,n)&&n.mayUseOwner(tree.owner)&&TreeSeal.permits(tree,sp,TreeSeal.VIEW)&&rev==tree.revision
              &&(remote?active(n):sp.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(tree.pos))<=64);
        }
        @Override public boolean clickMenuButton(Player p,int button){
            if(!(p instanceof ServerPlayer sp)||!stillValid(p)||!getCarried().isEmpty()||button<0||button>1)return false;
            open(sp,n,tree,index+(button==0?-1:1),remote);
            return true;
        }
        public void clicked(int slot,int button,ClickType type,Player p){
            if(!stillValid(p)||!active(n)||type!=ClickType.PICKUP&&type!=ClickType.QUICK_MOVE){sendAllDataToRemote();return;}
            if(slot<0||slot>=slots.size())return;
            boolean depositing=type==ClickType.QUICK_MOVE?slot>=54:slot<54&&!getCarried().isEmpty();
            if(slot<54||type==ClickType.QUICK_MOVE){
                int action=depositing?TreeSeal.STORE:TreeSeal.TAKE;
                if(depositing&&slot<54&&!getSlot(slot).getItem().isEmpty()
                   &&!ItemStack.isSameItemSameTags(getSlot(slot).getItem(),getCarried()))action|=TreeSeal.TAKE;
                if(!TreeSeal.permits(tree,(ServerPlayer)p,action)){sendAllDataToRemote();return;}
            }
            if(depositing){
                var input=type==ClickType.QUICK_MOVE?getSlot(slot).getItem():getCarried();
                if(tree.pageCount()>pages(n)||index>=pages(n)||input.is(RouteContent.item("travelling_leaf"))||input.is(RouteContent.item("life_tree"))){
                    sendAllDataToRemote();return;
                }
            }
            if(remote&&(slot<54||type==ClickType.QUICK_MOVE)&&!n.spend(2)){sendAllDataToRemote();return;}
            super.clicked(slot,button,type,p);
        }
        public ItemStack quickMoveStack(Player p,int slot){
            if(!stillValid(p)||!active(n)||slot<0||slot>=slots.size())return ItemStack.EMPTY;
            if(!TreeSeal.permits(tree,(ServerPlayer)p,slot<54?TreeSeal.TAKE:TreeSeal.STORE))return ItemStack.EMPTY;
            if(slot>=54&&(tree.pageCount()>pages(n)||index>=pages(n)||getSlot(slot).getItem().is(RouteContent.item("travelling_leaf"))||getSlot(slot).getItem().is(RouteContent.item("life_tree"))))return ItemStack.EMPTY;
            return super.quickMoveStack(p,slot);
        }
    }
    static final class Leaf extends Item {
        Leaf(){super(new Properties().stacksTo(1));}
        @Override public InteractionResultHolder<ItemStack> use(Level l,Player player,InteractionHand hand){
            var held=player.getItemInHand(hand);
            if(player instanceof ServerPlayer p&&held.hasTag()&&held.getTag().hasUUID("Tree")){
                var tree=get(p.serverLevel()).trees.get(held.getTag().getUUID("Tree"));
                if(TreeSeal.permits(tree,p,TreeSeal.VIEW)&&tree.revision==held.getTag().getInt("Rev")&&net.minecraftforge.fml.ModList.get().isLoaded("ae2")){
                    TreeME.open(p,tree,true);
                    return InteractionResultHolder.consume(held);
                }
                if(tree!=null&&tree.owner.equals(p.getUUID())&&tree.revision==held.getTag().getInt("Rev")&&tree.level.equals(level(p.serverLevel()))
                    &&l.hasChunkAt(tree.pos)&&l.getBlockEntity(tree.pos) instanceof RouteNodeEntity n&&matches(tree,n)&&n.mayUse(p)&&active(n))open(p,n,tree,0,true);
                else p.displayClientMessage(Component.literal("树叶失联 · 检查绑定、区块与供魔"),true);
            }
            return InteractionResultHolder.sidedSuccess(held,l.isClientSide);
        }
    }
}
