package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.adventure.AdventureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class DwarfWorkbenchBlockGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void benchProtectsItsMaterialsAndPersistsOrdersTogether(GameTestHelper h) {
        var owner = AdventureGameTests.player(h);
        var visitor = AdventureGameTests.player(h);
        var block = WarriorForgeContent.DWARF_WORKBENCH;
        var state = block.defaultBlockState().setValue(DwarfWorkbenchBlock.FACING,Direction.EAST);
        var p = new BlockPos(2,2,2);
        h.setBlock(p,state);
        var pos = h.absolutePos(p);
        var level = h.getLevel();
        var bench = (DwarfWorkbenchEntity)level.getBlockEntity(pos);
        owner.setPos(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5);
        visitor.setPos(owner.position());
        block.setPlacedBy(level,pos,state,owner,new ItemStack(block));
        h.assertTrue(bench.stillValid(owner) && !bench.stillValid(visitor),"Only the employer opens the bench");
        h.assertTrue(bench.frontPos().equals(pos.relative(bench.getBlockState().getValue(DwarfWorkbenchBlock.FACING)))
                && state.rotate(Rotation.CLOCKWISE_90).getValue(DwarfWorkbenchBlock.FACING)==Direction.SOUTH,
                "Workers stand at the rotated face");

        bench.setItem(0,new ItemStack(Items.IRON_INGOT,7));
        var order = new CompoundTag();
        order.putInt("Receipt",31);
        bench.orders().add(order);
        var copy = new DwarfWorkbenchEntity(pos,state);
        copy.load(bench.saveWithFullMetadata());
        h.assertTrue(copy.getItem(0).getCount()==7 && copy.orders().getCompound(0).getInt("Receipt")==31
                && owner.getUUID().equals(copy.ownerId()),"One snapshot restores the slots, queue and owner");
        h.assertTrue(!block.onDestroyedByPlayer(state,level,pos,owner,true,Fluids.EMPTY.defaultFluidState())
                && level.getBlockEntity(pos)==bench,"Paid stock and orders prevent dismantling");
        for (var face : Direction.values()) {
            h.assertTrue(bench.getSlotsForFace(face).length==0 && !bench.canTakeItemThroughFace(0,bench.getItem(0),face),
                    "Hoppers cannot take another player's material");
        }
        bench.clearContent();
        h.assertTrue(!bench.movableBy(owner),"An unclaimed order alone protects the bench");
        bench.orders().clear();
        h.assertTrue(!bench.movableBy(visitor) && bench.movableBy(owner),"Only an empty and unbound bench can be moved by its owner");
        var recipe = level.getRecipeManager().byKey(WarriorForgeContent.id("dwarf_workbench"));
        h.assertTrue(recipe.isPresent() && recipe.get().getResultItem(level.registryAccess()).is(block.asItem()),
                "Normal crafting recipe produces the registered bench");
        h.succeed();
    }
}
