package com.tnc.tnc.warrior.forge;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/** The material slots and the orders paid out of those slots share one chunk save. */
public class DwarfWorkbenchEntity extends BlockEntity implements WorldlyContainer {
    public static final int SLOTS = 9;
    private static final int[] NO_AUTOMATION = new int[0];
    private static final ResourceLocation SPIRIT_IRON = WarriorForgeContent.id("spirit_iron");
    private static final ResourceLocation RADIANT_GOLD = WarriorForgeContent.id("radiant_gold");
    private final NonNullList<ItemStack> materials = NonNullList.withSize(SLOTS,ItemStack.EMPTY);
    @Nullable private UUID owner;
    private ListTag orders = new ListTag();

    public DwarfWorkbenchEntity(BlockPos pos, BlockState state) {
        super(WarriorForgeContent.DWARF_WORKBENCH_ENTITY,pos,state);
    }

    @Nullable public UUID ownerId() { return owner; }
    @Nullable public UUID workerId() { return ForgeBenchBinding.workerId(this); }
    public BlockPos frontPos() { return worldPosition.relative(getBlockState().getValue(DwarfWorkbenchBlock.FACING)); }
    public ListTag orders() { return orders; }

    public void assignOwner(UUID playerId) {
        if (owner == null) {
            owner = playerId;
            setChanged();
        }
    }

    public boolean movableBy(Player player) {
        return (owner == null || owner.equals(player.getUUID())) && isEmpty() && orders.isEmpty() && workerId() == null;
    }

    @Override public boolean stillValid(Player player) {
        return owner != null && owner.equals(player.getUUID()) && player.isAlive() && !player.isSpectator() && level != null && player.level() == level
                && !isRemoved() && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5) <= 64;
    }

    public static boolean acceptsMaterial(ItemStack stack) {
        if (stack.isEmpty()) return false;
        for (int rank=1; rank<WarriorForgeContent.CORES.length; rank++)
            if (stack.is(WarriorForgeContent.CORES[rank])) return true;
        if (stack.is(Items.IRON_INGOT) || stack.is(WarriorForgeContent.SWORD_GRIP)
                || stack.is(WarriorForgeContent.LONG_GRIP) || stack.is(WarriorForgeContent.MACE_GRIP)) return true;
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return SPIRIT_IRON.equals(id) || RADIANT_GOLD.equals(id);
    }

    @Override public int getContainerSize() { return materials.size(); }
    @Override public boolean isEmpty() { return materials.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return materials.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) {
        var stack = ContainerHelper.removeItem(materials,slot,count);
        if (!stack.isEmpty()) setChanged();
        return stack;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(materials,slot); }
    @Override public void setItem(int slot, ItemStack stack) {
        materials.set(slot,stack);
        setChanged();
    }
    @Override public void clearContent() { materials.clear(); setChanged(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return acceptsMaterial(stack); }

    // A nearby hopper does not have the employer's permission to trade against these slots.
    @Override public int[] getSlotsForFace(Direction side) { return NO_AUTOMATION; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (owner != null) tag.putUUID("Owner",owner);
        ContainerHelper.saveAllItems(tag,materials);
        tag.put("Orders",orders.copy());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        materials.clear();
        ContainerHelper.loadAllItems(tag,materials);
        orders = tag.getList("Orders",Tag.TAG_COMPOUND).copy();
    }
}
