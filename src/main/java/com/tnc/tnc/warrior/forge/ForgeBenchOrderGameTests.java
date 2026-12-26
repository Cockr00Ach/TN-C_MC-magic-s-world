package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.adventure.AdventureGameTests;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeBenchOrderGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=60)
    public static void blueprintGateAndBlankPayments(GameTestHelper h) {
        var shop=shop(h);
        var b=shop.bench;var p=shop.owner;var worker=shop.worker;
        var locked=WarriorForgeContent.id("han_iron_jian");
        ForgeBenchOrders.enqueue(p,b,locked,ForgeMaterial.BASE);
        h.assertTrue(b.orders().isEmpty(),"Unlearned plans cannot be queued");
        ForgeBenchOrders.enqueue(p,b,WarriorForgeContent.id("ring_pommel_dao"),ForgeMaterial.BASE);
        var old=b.orders().getCompound(0);
        old.remove("PlanChecked");
        old.putString("Design",locked.toString());
        b.setItem(0,new ItemStack(Items.IRON_INGOT,4));
        b.setItem(1,new ItemStack(WarriorForgeContent.CORES[2]));
        b.setItem(2,new ItemStack(WarriorForgeContent.SWORD_GRIP));
        ticks(worker,1);
        h.assertTrue(!old.getBoolean("Paid") && ForgeBenchOrders.view(b,p).product().getString().equals("???"),"Legacy unpaid order waits without revealing design");
        ForgeBlueprints.learn(p,ForgeWeaponCatalog.find(locked));
        ForgeBenchOrders.view(b,p);
        ticks(worker,1);
        h.assertTrue(old.getBoolean("Paid") && b.isEmpty(),"Learning enables exactly one full payment");
        old.remove("PlanChecked");
        ticks(worker,1199);
        h.assertTrue(ForgeBenchOrders.view(b,p).ready()==1,"Already-paid order finishes without another charge");
        ForgeBenchOrders.enqueue(p,b,WarriorForgeContent.id("yue_bronze_jian"),ForgeMaterial.BASE,2);
        b.setItem(0,new ItemStack(Items.IRON_INGOT,4));
        b.setItem(1,new ItemStack(WarriorForgeContent.CORES[1]));
        b.setItem(2,new ItemStack(WarriorForgeContent.SWORD_GRIP,2));
        var reserved=ForgeBenchOrders.reserved(b);
        h.assertTrue(reserved.get(WarriorForgeContent.CORES[1])==1 && reserved.get(Items.IRON_INGOT)==4,"Mixed reservation");
        ticks(worker,1);
        h.assertTrue(b.countItem(Items.IRON_INGOT)==4 && b.countItem(WarriorForgeContent.CORES[1])==0,"Blank replaces base iron");
        ticks(worker,1200);
        h.assertTrue(b.isEmpty(),"Next job uses loose metal");
        worker.discard();p.discard();h.succeed();
    }

    private record Setup(DwarfWorkbenchEntity bench, ServerPlayer owner, LivingEntity worker) {}

    private static Setup shop(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(3,2,3));
        level.setBlockAndUpdate(pos,WarriorForgeContent.DWARF_WORKBENCH.defaultBlockState().setValue(DwarfWorkbenchBlock.FACING,Direction.NORTH));
        var bench = (DwarfWorkbenchEntity)level.getBlockEntity(pos);
        level.setBlockAndUpdate(bench.frontPos().below(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(bench.frontPos(),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(bench.frontPos().above(),Blocks.AIR.defaultBlockState());
        var owner = AdventureGameTests.player(h);
        owner.setPos(pos.getX()+2.5,pos.getY(),pos.getZ()+1.5);
        bench.assignOwner(owner.getUUID());
        var type = ForgeRegistries.ENTITY_TYPES.getValue(WarriorForgeContent.id("ore_sorter"));
        if (type==null || !(type.create(level) instanceof LivingEntity worker)) throw new AssertionError("Integrated ore_sorter missing");
        worker.getPersistentData().putUUID("TncForgeEmployer",owner.getUUID());
        worker.getPersistentData().putString("TncForgeTrade","ore_sorter");
        worker.getPersistentData().putInt("TncForgeTemper",2);
        worker.getPersistentData().putInt("TncForgeTalent",3);
        face(bench,worker);
        level.addFreshEntity(worker);
        ForgeBenchBinding.bind(owner,bench,worker.getUUID());
        h.assertTrue(worker.getUUID().equals(bench.workerId()),"Real resident accepted the bench");
        return new Setup(bench,owner,worker);
    }

    private static void face(DwarfWorkbenchEntity b,LivingEntity worker) {
        Vec3 feet=Vec3.atBottomCenterOf(b.frontPos());
        worker.moveTo(feet.x,feet.y,feet.z,0,0); // North side looks south into the table.
    }

    private static void ticks(LivingEntity worker,int count) {
        for (int i=0;i<count;i++) {
            worker.tickCount++;
            ForgeCommission.workingSecond(new LivingEvent.LivingTickEvent(worker));
        }
    }

    @GameTest(template="building_test_empty",timeoutTicks=60)
    public static void batchWaitsForMaterialsAndOnlyCountsStaffedTicks(GameTestHelper h) {
        var shop=shop(h);
        var bench=shop.bench; var p=shop.owner; var worker=shop.worker;
        var id=WarriorForgeContent.id("yue_bronze_jian");
        int metal=ForgePattern.JIAN.iron;
        var stranger=AdventureGameTests.player(h);
        stranger.setPos(p.getX(),p.getY(),p.getZ());
        ForgeBenchOrders.enqueue(stranger,bench,id,ForgeMaterial.BASE,2);
        h.assertTrue(bench.orders().isEmpty(),"Other player cannot enqueue");
        ForgeBenchOrders.enqueue(p,bench,id,ForgeMaterial.BASE,3);
        ticks(worker,30);
        h.assertTrue(bench.orders().size()==3 && !ForgeCommission.wantsWork(worker) && !bench.orders().getCompound(0).getBoolean("Paid")
                        && worker.getPersistentData().getLong("TncForgeWorkedTicks")==0
                        && ForgeBenchOrders.view(bench,p).state().startsWith("待料"),"Unfunded orders are queued and wait without working");
        var firstId=bench.orders().getCompound(0).getUUID("OrderId");
        ForgeBenchOrders.cancelWaiting(stranger,bench,firstId);
        h.assertTrue(bench.orders().size()==3,"Other employer cannot cancel");
        ForgeBenchOrders.cancelWaiting(p,bench,firstId);
        ForgeBenchOrders.cancelWaiting(p,bench,firstId);
        h.assertTrue(bench.orders().size()==2 && bench.isEmpty(),"Cancellation removes just one still unpaid order");
        bench.setItem(0,new ItemStack(Items.IRON_INGOT,metal-1));
        bench.setItem(1,new ItemStack(Items.IRON_INGOT,1));
        bench.setItem(2,new ItemStack(WarriorForgeContent.SWORD_GRIP));
        h.assertTrue(ForgeCommission.wantsWork(worker),"Funding the head order enables travel to work");
        worker.setYRot(180);
        ticks(worker,10);
        h.assertTrue(!bench.orders().getCompound(0).getBoolean("Paid") && bench.countItem(Items.IRON_INGOT)==metal,"Wrong facing cannot spend stock");
        face(bench,worker);
        ticks(worker,20);
        var paid=bench.orders().getCompound(0);
        h.assertTrue(paid.getBoolean("Paid") && bench.isEmpty() && ForgeCommissionClock.progress(paid)>.99
                        && worker.getPersistentData().getLong("TncForgeWorkedTicks")==20,"First staffed second consumes one item cost and advances exactly 20 ticks");
        var saved=bench.saveWithoutMetadata();
        bench.load(saved);
        var id0=bench.orders().getCompound(0).getUUID("OrderId");
        ForgeBenchOrders.cancelWaiting(p,bench,id0);
        h.assertTrue(bench.orders().size()==2 && !bench.orders().getCompound(1).getBoolean("Paid"),"A paid order cannot be cancelled");
        worker.setPos(p.getX()+2,p.getY(),p.getZ());
        ticks(worker,60);
        h.assertTrue(worker.getPersistentData().getLong("TncForgeWorkedTicks")==20 && !worker.getPersistentData().getBoolean("TncForgeBusy"),"Leaving the front pauses work and animation");
        face(bench,worker);
        ticks(worker,1180);
        var ready=ForgeBenchOrders.view(bench,p);
        h.assertTrue(ready.ready()==1 && id0.equals(ready.readyOrder()) && ready.state().startsWith("待料")
                        && !ForgeCommission.wantsWork(worker),"One finished, one waiting for its own materials");
        var snapshot=bench.saveWithoutMetadata();
        ForgeBenchOrders.claim(stranger,bench,id0);
        h.assertTrue(stranger.getInventory().isEmpty(),"No cross-owner payout");
        for (int i=0;i<36;i++) p.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        ForgeBenchOrders.claim(p,bench,id0);
        h.assertTrue(ForgeBenchOrders.view(bench,p).ready()==1,"Full inventory leaves the product on the table");
        p.getInventory().setItem(0,ItemStack.EMPTY);
        ForgeBenchOrders.claim(p,bench,id0);
        var product=p.getInventory().getItem(0);
        h.assertTrue(product.is(ForgeWeaponCatalog.find(id).item()) && product.getTag().getCompound(ForgeWeaponData.KEY).getBoolean("Commissioned"),"Actual commissioned native item is delivered");
        p.getInventory().setItem(1,ItemStack.EMPTY);
        ForgeBenchOrders.claim(p,bench,id0);
        h.assertTrue(p.getInventory().getItem(1).isEmpty() && ForgeBenchOrders.view(bench,p).ready()==0,"Replay cannot pay twice");
        // Simulate the player inventory and its receipt both rolling back to their pre-claim save.
        p.getInventory().setItem(0,ItemStack.EMPTY);
        p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).remove("TncBenchReceipts");
        bench.load(snapshot);
        h.assertTrue(ForgeBenchOrders.view(bench,p).ready()==1,"Unacknowledged product restored after inventory rollback");
        ForgeBenchOrders.claim(p,bench,id0);
        ForgeBenchOrders.settleReceipts(p,bench);
        h.assertTrue(bench.orders().size()==1,"Player file checkpoint releases only the delivered order");
        bench.load(snapshot);
        ForgeBenchOrders.claim(p,bench,id0);
        h.assertTrue(bench.orders().size()==1 && p.getInventory().getItem(1).isEmpty(),"Old world save cannot redeliver after receipt persisted");
        ForgeBenchOrders.cancelWaiting(p,bench,bench.orders().getCompound(0).getUUID("OrderId"));
        ForgeBenchBinding.unbind(p,bench);
        h.assertTrue(bench.workerId()==null && bench.orders().isEmpty(),"A settled, empty bench can release its worker");
        stranger.discard(); p.discard(); worker.discard();
        h.succeed();
    }
}
