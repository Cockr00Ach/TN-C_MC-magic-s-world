package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.adventure.AdventureGameTests;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class BenchMenuGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void workshopMenuAuthenticatesOwnerAndSynchronizesRealSlots(GameTestHelper h) {
        BlockPos pos=new BlockPos(2,2,2);
        h.setBlock(pos,WarriorForgeContent.DWARF_WORKBENCH);
        var bench=(DwarfWorkbenchEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var owner=AdventureGameTests.player(h);
        var visitor=AdventureGameTests.player(h);
        var at=bench.getBlockPos();
        owner.setPos(at.getX()+.5,at.getY()+1,at.getZ()+.5);
        visitor.setPos(owner.getX(),owner.getY(),owner.getZ());
        bench.assignOwner(owner.getUUID());
        BenchMenu.open(visitor,bench);
        h.assertTrue(visitor.containerMenu==visitor.inventoryMenu,"Another player cannot open the material store");
        BenchMenu.open(owner,bench);
        h.assertTrue(owner.containerMenu instanceof BenchMenu,"Owner opens native menu");
        var menu=(BenchMenu)owner.containerMenu;
        owner.getInventory().setItem(0,new ItemStack(Items.COBBLESTONE,7));
        h.assertTrue(menu.quickMoveStack(owner,36).isEmpty() && bench.isEmpty(),"Reject irrelevant materials on shift-click");
        owner.getInventory().setItem(0,new ItemStack(Items.IRON_INGOT,9));
        h.assertTrue(!menu.quickMoveStack(owner,36).isEmpty() && bench.getItem(0).getCount()==9,"Actual inventory enters bench");
        h.assertTrue(menu.quickMoveStack(visitor,0).isEmpty(),"Other players cannot withdraw slots");
        var request=new BenchNetwork.Action(menu.containerId,menu.session,0,null,BenchNetwork.Kind.UNBIND,null,null,ForgeMaterial.BASE,1);
        menu.accept(owner,request);
        var refusal=menu.state().feedback().getString();
        h.assertTrue(!refusal.isEmpty(),"Menu shows server response");
        menu.quickMoveStack(owner,0);
        h.assertTrue(bench.isEmpty() && owner.getInventory().countItem(Items.IRON_INGOT)==9,"All stored items return exactly once");
        menu.accept(owner,request);
        h.assertTrue(menu.state().feedback().getString().equals(refusal),"Replayed request cannot execute after inventory changed");
        var valid=new BenchNetwork.Action(menu.containerId,menu.session,1,null,BenchNetwork.Kind.UNBIND,null,null,ForgeMaterial.BASE,1);
        owner.setPos(at.getX()+20,at.getY(),at.getZ());
        menu.accept(owner,valid);
        h.assertTrue(menu.state().feedback().getString().equals(refusal),"Out-of-reach actions cannot change the bench");
        owner.setPos(at.getX()+.5,at.getY()+1,at.getZ()+.5);
        menu.accept(owner,valid);
        h.assertTrue(!menu.state().feedback().getString().equals(refusal),"Next legitimate action succeeds");
        owner.discard();visitor.discard();
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void bulkQueueUsesActualStockAndIdentifiesTheOrderToCancel(GameTestHelper h) {
        var pos=new BlockPos(2,2,2);
        h.setBlock(pos,WarriorForgeContent.DWARF_WORKBENCH);
        var bench=(DwarfWorkbenchEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        var owner=AdventureGameTests.player(h);
        owner.setPos(net.minecraft.world.phys.Vec3.atCenterOf(bench.getBlockPos().east()));
        bench.assignOwner(owner.getUUID());
        var type=net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(WarriorForgeContent.id("rivet_smith"));
        var smith=(net.minecraft.world.entity.Mob)type.create(h.getLevel());
        smith.setPos(owner.position());
        smith.getPersistentData().putUUID("TncForgeEmployer",owner.getUUID());
        smith.getPersistentData().putString("TncForgeTrade","rivet_smith");
        h.getLevel().addFreshEntity(smith);
        BenchMenu.open(owner,bench);
        var menu=(BenchMenu)owner.containerMenu;
        menu.accept(owner,new BenchNetwork.Action(menu.containerId,menu.session,0,null,BenchNetwork.Kind.BIND,
                smith.getUUID(),null,ForgeMaterial.BASE,1));
        h.assertTrue(smith.getUUID().equals(menu.state().bound()),"Menu binds the chosen employed worker");
        bench.setItem(0,new ItemStack(Items.IRON_INGOT,12));
        bench.setItem(1,new ItemStack(WarriorForgeContent.SWORD_GRIP,2));
        var design=ForgeWeaponCatalog.find(WarriorForgeContent.id(ForgePattern.JIAN.item));
        var estimate=menu.estimate(design,ForgeMaterial.BASE,3);
        h.assertTrue(estimate.possible()==2 && estimate.shortage().startsWith("1 "),"Preview shows 2/3 and one missing grip");
        var submit=new BenchNetwork.Action(menu.containerId,menu.session,1,smith.getUUID(),BenchNetwork.Kind.ORDER,
                null,design.id(),ForgeMaterial.BASE,3);
        menu.accept(owner,submit);
        menu.accept(owner,submit);
        h.assertTrue(bench.orders().size()==3 && bench.countItem(WarriorForgeContent.SWORD_GRIP)==2,
                "Exactly three queued, with material drawn only at actual start");
        h.assertTrue(menu.estimate(design,ForgeMaterial.BASE,1).possible()==0,
                "Queue preview reserves stock for all preceding jobs");
        var first=menu.state().cancelOrder();
        menu.accept(owner,new BenchNetwork.Action(menu.containerId,menu.session,2,smith.getUUID(),BenchNetwork.Kind.CANCEL,
                first,null,ForgeMaterial.BASE,1));
        menu.accept(owner,new BenchNetwork.Action(menu.containerId,menu.session,3,smith.getUUID(),BenchNetwork.Kind.CANCEL,
                first,null,ForgeMaterial.BASE,1));
        h.assertTrue(bench.orders().size()==2 && !first.equals(menu.state().cancelOrder()),
                "Late cancellation cannot remove the next job");
        menu.accept(owner,new BenchNetwork.Action(menu.containerId,menu.session,4,smith.getUUID(),BenchNetwork.Kind.ORDER,
                null,design.id(),ForgeMaterial.BASE,65));
        h.assertTrue(bench.orders().size()==2,"Oversize batch rejected");
        ForgeCommission.releaseBench(smith);
        smith.discard();owner.discard();
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void workshopMessagesPreserveSessionWorkerQueueAndReceipt(GameTestHelper h) {
        var session=UUID.randomUUID();var worker=UUID.randomUUID();var order=UUID.randomUUID();
        var request=new BenchNetwork.Action(52,session,7,worker,BenchNetwork.Kind.CLAIM,order,null,ForgeMaterial.SPIRIT,3);
        var state=new BenchNetwork.State(52,session,worker,Component.literal("铁匠"),
                List.of(new BenchNetwork.Worker(UUID.randomUUID(),Component.literal("工人"))),
                Component.literal("汉式铁剑"),15,2,1,"正在敲打",order,UUID.randomUUID(),java.util.Map.of(WarriorForgeContent.id("spirit_iron"),15),Component.empty());
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            request.encode(buf);
            h.assertTrue(request.equals(BenchNetwork.Action.decode(buf)),"Server action round-trip");
            state.encode(buf);
            h.assertTrue(state.equals(BenchNetwork.State.decode(buf)) && buf.readableBytes()==0,"GUI snapshot round-trip");
        } finally { buf.release(); }
        h.succeed();
    }
}
