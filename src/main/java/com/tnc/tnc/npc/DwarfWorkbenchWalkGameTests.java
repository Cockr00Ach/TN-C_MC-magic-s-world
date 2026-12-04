package com.tnc.tnc.npc;

import com.tnc.tnc.warrior.forge.*;
import net.minecraft.nbt.CompoundTag;

import com.tnc.tnc.adventure.AdventureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class DwarfWorkbenchWalkGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=240)
    public static void hiredResidentWalksToClearedStationBeforeWorking(GameTestHelper h) {
        var level = h.getLevel();
        var pos = new BlockPos(3,2,5);
        for (int x=1;x<=5;x++) for (int z=1;z<=6;z++) h.setBlock(new BlockPos(x,1,z),Blocks.STONE);
        var state = WarriorForgeContent.DWARF_WORKBENCH.defaultBlockState().setValue(DwarfWorkbenchBlock.FACING,Direction.NORTH);
        h.setBlock(pos,state);
        var bench = (DwarfWorkbenchEntity)level.getBlockEntity(h.absolutePos(pos));
        var owner = AdventureGameTests.player(h);
        owner.setPos(Vec3.atCenterOf(bench.getBlockPos().east(2)));
        bench.assignOwner(owner.getUUID());
        var start=Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(3,2,1)));
        var store=com.tnc.tnc.adventure.AdventureSavedData.get(owner.server);
        var purse=com.tnc.tnc.adventure.AdventureService.profile(owner);
        var citizen=java.util.UUID.randomUUID();
        var traits=new CompoundTag();
        traits.putInt(DwarfTraits.TEMPER,2);
        purse.credit(1800,"工坊实测");
        h.assertTrue(DwarfHiring.buy(store,purse,owner.getUUID(),citizen,DwarfTrade.RIVET_SMITH,"测试修械匠",BlockPos.ZERO,traits),"Real contract required");
        var hiring=store.dwarfContracts.getCompound(citizen.toString());
        DwarfHiring.staffPost(level,citizen,hiring,bench.getBlockPos(),BlockPos.containing(start));
        var smith=(DwarfResident)level.getEntity(hiring.getUUID("Worker"));
        h.assertTrue(smith!=null,"The employed resident was placed");
        ForgeBenchBinding.bind(owner,bench,smith.getUUID());
        h.assertTrue(smith.getUUID().equals(bench.workerId()),"Hiring assignment must reach the physical bench");
        bench.setItem(0,new ItemStack(Items.IRON_INGOT,16));
        bench.setItem(1,new ItemStack(WarriorForgeContent.SWORD_GRIP));
        ForgeBenchOrders.enqueue(owner,bench,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","han_iron_jian"),ForgeMaterial.BASE);
        h.assertTrue(ForgeCommission.wantsWork(smith),"A paid order must give the resident a work destination");
        h.setBlock(pos.north(),Blocks.STONE);
        h.setBlock(pos.north().above(),Blocks.STONE);
        h.runAfterDelay(40,()->{
            h.assertTrue(smith.getPersistentData().getLong("TncForgeWorkedTicks")==0,"No work through an obstruction");
            h.setBlock(pos.north(),Blocks.AIR);
            h.setBlock(pos.north().above(),Blocks.AIR);
        });
        h.succeedWhen(()->{
            h.assertTrue(smith.getPersistentData().getLong("TncForgeWorkedTicks")>=5,"Arrival: removed="+smith.isRemoved()+" feet="+smith.position()+" target="+bench.frontPos()+" yaw="+smith.getYRot()+" wants="+ForgeCommission.wantsWork(smith)+" front="+level.getBlockState(bench.frontPos())+" overhead="+level.getBlockState(bench.frontPos().above())+" horizontalCollision="+smith.horizontalCollision+" navDone="+smith.getNavigation().isDone()+" path="+smith.getNavigation().getPath());
            h.assertTrue(smith.blockPosition().equals(bench.frontPos()) && smith.getPersistentData().getBoolean("TncForgeBusy"),"Work requires arrival and facing the bench");
            ForgeCommission.releaseBench(smith);
            store.dwarfContracts.remove(citizen.toString()); store.setDirty();
            smith.discard();
            owner.discard();
        });
    }
}
