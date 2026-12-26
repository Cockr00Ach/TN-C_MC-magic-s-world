package com.tnc.tnc.warrior.forge;

import java.util.List;
import java.util.HashMap;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

public final class BenchMenu extends AbstractContainerMenu {
    public static final int SLOT_X = 39, MATERIAL_Y = 120, INVENTORY_Y = 153, HOTBAR_Y = 211;
    private static final int MATERIAL_SLOTS = 9;
    private final Player viewer;
    @Nullable private final DwarfWorkbenchEntity bench;
    final UUID session;
    private long nextSequence;
    private int poll;
    @Nullable private BenchNetwork.State last;
    private Component feedback = Component.empty();
    private List<BenchNetwork.Worker> candidates = List.of();

    public static void open(ServerPlayer player, DwarfWorkbenchEntity bench) {
        if (!bench.stillValid(player) || !player.isAlive() || player.isSpectator()) return;
        UUID session = UUID.randomUUID();
        NetworkHooks.openScreen(player,new SimpleMenuProvider((id, inventory, p) ->
                new BenchMenu(id,inventory,bench,bench,session),Component.literal("矮人工坊工作台")),buf -> buf.writeUUID(session));
    }

    BenchMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id,inventory,new SimpleContainer(MATERIAL_SLOTS),null,buf.readUUID());
    }

    private BenchMenu(int id, Inventory inventory, Container materials, @Nullable DwarfWorkbenchEntity bench, UUID session) {
        super(BenchNetwork.MENU,id);
        this.bench = bench;
        this.viewer = inventory.player;
        this.session = session;
        checkContainerSize(materials,MATERIAL_SLOTS);
        for (int i = 0; i < MATERIAL_SLOTS; i++) {
            addSlot(new Slot(materials,i,SLOT_X+i*18,MATERIAL_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return DwarfWorkbenchEntity.acceptsMaterial(stack); }
            });
        }
        for (int row = 0; row < 3; row++) for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory,9+row*9+i,SLOT_X+i*18,INVENTORY_Y+18*row));
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory,i,SLOT_X+i*18,HOTBAR_Y));
    }

    @Override public boolean stillValid(Player player) {
        return player == viewer && player.isAlive() && !player.isSpectator() && (bench == null || bench.stillValid(player));
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index >= MATERIAL_SLOTS && !DwarfWorkbenchEntity.acceptsMaterial(stack)) return ItemStack.EMPTY;
        if (!(index < MATERIAL_SLOTS ? moveItemStackTo(stack,MATERIAL_SLOTS,slots.size(),true)
                : moveItemStackTo(stack,0,MATERIAL_SLOTS,false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player,stack);
        return before;
    }

    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if (bench != null && viewer instanceof ServerPlayer player && player.containerMenu == this
                && stillValid(player) && poll++ % 10 == 0) sync(player, last == null || poll % 80 == 1);
    }

    private void sync(ServerPlayer player, boolean refreshCandidates) {
        UUID bound = ForgeBenchBinding.workerId(bench);
        if (bound != null) candidates = List.of();
        else if (refreshCandidates || last == null || last.bound() != null) {
            candidates = ForgeBenchBinding.candidates(player,bench).stream()
                    .map(worker -> new BenchNetwork.Worker(worker.getUUID(),worker.getDisplayName().copy())).toList();
        }
        var orders = ForgeBenchOrders.view(bench,player);
        var worker = bound == null ? null : player.serverLevel().getEntity(bound);
        Component name = worker == null ? Component.empty() : worker.getDisplayName().copy();
        if (bound != null && name.getString().isEmpty()) name = last != null && bound.equals(last.bound())
                ? last.workerName() : Component.literal("工匠 " + bound.toString().substring(0,8));
        var reserved = new HashMap<ResourceLocation,Integer>();
        ForgeBenchOrders.reserved(bench).forEach((item,count) -> reserved.put(
                net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item),count));
        var state = new BenchNetwork.State(containerId,session,bound,name,candidates,orders.product(),
                (int)Math.floor(orders.seconds()),orders.waiting(),orders.ready(),orders.state(),orders.readyOrder(),orders.cancelOrder(),reserved,feedback);
        if (!state.equals(last)) {
            last = state;
            BenchNetwork.send(player,state);
        }
    }

    void accept(ServerPlayer player, BenchNetwork.Action action) {
        if (bench == null || action.container() != containerId || !session.equals(action.session()) || !stillValid(player)
                || player.containerMenu != this || action.sequence() != nextSequence) return;
        nextSequence++;
        if (!Objects.equals(action.expectedWorker(),ForgeBenchBinding.workerId(bench))) {
            feedback = Component.literal("工位绑定已变更，请重新选择");
        } else {
            feedback = switch (action.kind()) {
                case BIND -> action.target() == null ? Component.literal("请选择工匠")
                        : ForgeBenchBinding.bind(player,bench,action.target());
                case UNBIND -> ForgeBenchBinding.unbind(player,bench);
                case ORDER -> action.design() == null || ForgeWeaponCatalog.find(action.design()) == null
                        ? Component.literal("图样不可用") : action.quantity()<1 || action.quantity()>64 ? Component.literal("每批可排 1～64 件")
                        : ForgeBenchOrders.enqueue(player,bench,action.design(),action.material(),action.quantity());
                case CLAIM -> action.target() == null ? Component.literal("暂无可领成品")
                        : ForgeBenchOrders.claim(player,bench,action.target());
                case CANCEL -> action.target() == null ? Component.literal("没有可撤回的待工单")
                        : ForgeBenchOrders.cancelWaiting(player,bench,action.target());
                case REFRESH -> Component.empty();
            };
        }
        sync(player,true);
    }

    public void request(BenchNetwork.Kind kind, @Nullable UUID target, @Nullable ResourceLocation design, ForgeMaterial material) {
        request(kind,target,design,material,1);
    }

    public void request(BenchNetwork.Kind kind, @Nullable UUID target, @Nullable ResourceLocation design,
                        ForgeMaterial material, int quantity) {
        if (last != null) BenchNetwork.request(new BenchNetwork.Action(containerId,session,nextSequence++,last.bound(),kind,target,design,material,quantity));
    }

    public void update(BenchNetwork.State state) {
        if (state.container() == containerId && session.equals(state.session())) last = state;
    }

    public record Estimate(int possible, String recipe, String shortage) {}

    public Estimate estimate(ForgeWeaponCatalog.Entry design, ForgeMaterial material, int quantity) {
        var recipe = new java.util.StringJoiner(" + ");
        var shortage = new java.util.StringJoiner("、");
        int possible = quantity;
        int blanks=0;
        if(design.rank()==1 && material==ForgeMaterial.BASE){
            var basic=WarriorForgeContent.CORES[1];
            for(int i=0;i<MATERIAL_SLOTS;i++){
                var stack=getSlot(i).getItem();
                if(stack.is(basic))blanks+=stack.getCount();
            }
            if(last!=null)blanks=Math.max(0,blanks-last.reserved().getOrDefault(WarriorForgeContent.id("weapon_blank_1"),0));
        }
        for (var ingredient : ForgeBenchOrders.requirements(design.id(),material).entrySet()) {
            var item = ingredient.getKey();
            int cost = ingredient.getValue(), inSlots = 0;
            for (int i=0;i<MATERIAL_SLOTS;i++) {
                ItemStack stack = getSlot(i).getItem();
                if (stack.is(item)) inSlots += stack.getCount();
            }
            var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item);
            int ahead = last == null ? 0 : last.reserved().getOrDefault(id,0);
            int available = Math.max(0,inSlots-ahead);
            boolean iron=item==net.minecraft.world.item.Items.IRON_INGOT && design.rank()==1;
            int covered=iron?Math.min(blanks,quantity):0;
            int shortBy = covered==quantity?0:Math.max(0,(quantity-covered)*cost+ahead-inSlots);
            possible = Math.min(possible,covered+available/cost);
            String name = item.getDescription().getString();
            recipe.add(cost+" "+name+(iron?"或一级胚×1":""));
            if (shortBy>0) shortage.add(shortBy+" "+name);
        }
        return new Estimate(possible,recipe.toString(),shortage.toString());
    }

    @Nullable public BenchNetwork.State state() { return last; }
}
