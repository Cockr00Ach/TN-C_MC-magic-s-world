package com.tnc.tnc.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class DwarfSettlementGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void hireHasOneOwnerOnePaymentAndAStableWorker(GameTestHelper helper) {
        var player=net.minecraftforge.common.util.FakePlayerFactory.get(helper.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"DwarfContract"));
        var store=com.tnc.tnc.adventure.AdventureSavedData.get(player.server);
        var purse=com.tnc.tnc.adventure.AdventureService.profile(player);
        var citizen=java.util.UUID.randomUUID();
        var trade=DwarfTrade.RIVET_SMITH;
        var post=new BlockPos(-4,1,2);
        var traits=new CompoundTag();
        traits.putInt(DwarfTraits.TALENT,1);
        traits.putInt(DwarfTraits.TEMPER,2);
        var secondPurse=new com.tnc.tnc.adventure.AdventureProfile();
        secondPurse.credit(1800,"测试本金");
        try {
            helper.assertTrue(!DwarfHiring.buy(store,purse,player.getUUID(),citizen,trade,"修械匠",post,traits),
                    "An unpaid contract must never reserve a worker");
            purse.credit(1842,"测试本金");
            helper.assertTrue(DwarfHiring.buy(store,purse,player.getUUID(),citizen,trade,"修械匠",post,traits)
                    && purse.coins()==42,"Buyout must charge exactly 1,800 copper");
            helper.assertTrue(!DwarfHiring.buy(store,secondPurse,java.util.UUID.randomUUID(),citizen,trade,"重签",post,traits)
                    && secondPurse.coins()==1800,"Another player cannot hire or pay for the same resident");
            var saved=store.save(new CompoundTag());
            var restored=com.tnc.tnc.adventure.AdventureSavedData.load(saved).save(new CompoundTag());
            var contract=restored.getCompound("DwarfContracts").getCompound(citizen.toString());
            helper.assertTrue(contract.getUUID("Worker").equals(DwarfHiring.forgeIdentity(citizen))
                    && contract.getUUID("Owner").equals(player.getUUID()) && contract.getLong("PostOffset")==post.asLong(),
                    "Reload must preserve employee, owner and service bay");
            boolean walletSaved=false;
            for (var entry:restored.getList("Players",Tag.TAG_COMPOUND)) {
                var account=(CompoundTag)entry;
                if (account.getUUID("UUID").equals(player.getUUID())) walletSaved=account.getLong("Coins")==42;
            }
            helper.assertTrue(walletSaved,"Wallet and contract must commit to the same world record");
            var level=helper.getLevel();
            var floor=helper.absolutePos(new BlockPos(4,1,3));
            var station=floor.above();
            DwarfHiring.staffPost(level,citizen,contract,floor,station);
            DwarfHiring.staffPost(level,citizen,contract,floor,station);
            var worker=(DwarfResident)level.getEntity(contract.getUUID("Worker"));
            helper.assertTrue(worker!=null && DwarfHiring.hasContract(store,worker) && worker.trade()==trade
                    && worker.getName().getString().equals("修械匠"),"The same named worker must arrive and keep the contract");
            var aisle=net.minecraft.world.phys.Vec3.atBottomCenterOf(station.east(3));
            worker.setPos(aisle);
            DwarfHiring.staffPost(level,citizen,contract,floor,station);
            helper.assertTrue(worker.position().equals(aisle),
                    "Restaffing must let the employee walk to the bench instead of teleporting them to the post");
            var visitor=net.minecraftforge.common.util.FakePlayerFactory.get(level,
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"OtherCustomer"));
            visitor.setPos(worker.position()); visitor.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT,16));
            var target=new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific(visitor,
                    net.minecraft.world.InteractionHand.MAIN_HAND,worker,net.minecraft.world.phys.Vec3.ZERO);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(target);
            helper.assertTrue(target.isCanceled() && target.getCancellationResult()==net.minecraft.world.InteractionResult.PASS,
                    "A precise hit must continue to the business interaction instead of capturing the worker");
            var click=new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(visitor,
                    net.minecraft.world.InteractionHand.MAIN_HAND,worker);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(click);
            helper.assertTrue(click.isCanceled() && click.getCancellationResult()==net.minecraft.world.InteractionResult.CONSUME
                    && visitor.getMainHandItem().getCount()==16,"A stranger must never pay or collect for this worker");
            player.setPos(worker.position());
            DwarfHiring.talk(player,worker);
            DwarfHiring.action(player,worker.getUUID(),"dismiss");
            var returned=level.getEntity(citizen);
            helper.assertTrue(!DwarfHiring.signed(store,citizen) && worker.isRemoved()
                    && returned instanceof DwarfResident && returned.getPersistentData().getInt(DwarfTraits.TALENT)==1
                    && returned.getPersistentData().getInt(DwarfTraits.TEMPER)==2 && purse.coins()==42,
                    "Dismissing an idle worker must restore one free citizen with the same traits and no refund");
            returned.discard();
            helper.succeed();
        } finally {
            store.dwarfContracts.remove(citizen.toString());
            store.setDirty();
        }
    }

    @GameTest(template="building_test_empty",timeoutTicks=60)
    public static void householdKeepsWorldSpaceBedAfterStructurePlacement(GameTestHelper helper) {
        var level=helper.getLevel();
        var key=ResourceLocation.fromNamespaceAndPath("tnc","dwarf_village");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.STRUCTURE).containsKey(key),
                "Missing natural dwarf village structure");
        for (int i=0;i<3;i++) {
            var template=level.getStructureManager().getOrCreate(ResourceLocation.fromNamespaceAndPath("tnc","clan/village_"+i));
            helper.assertTrue(template.save(new CompoundTag()).getList("entities",Tag.TAG_COMPOUND).size()==6,
                    "Each cavern village needs six households");
        }
        var template=level.getStructureManager().getOrCreate(ResourceLocation.fromNamespaceAndPath("tnc","clan/village_0"));
        var resident=template.save(new CompoundTag()).getList("entities",Tag.TAG_COMPOUND).getCompound(0);
        var at=resident.getList("blockPos",Tag.TAG_INT);
        var dest=helper.absolutePos(new BlockPos(3,3,3));
        var origin=dest.offset(-at.getInt(0),-at.getInt(1),-at.getInt(2));
        var bed=dest.offset(BlockPos.of(resident.getCompound("nbt").getLong("BedOffset")));
        var work=dest.offset(BlockPos.of(resident.getCompound("nbt").getLong("WorkOffset")));
        var clip=new BoundingBox(dest.getX()-1,dest.getY()-1,dest.getZ()-1,dest.getX()+1,dest.getY()+2,dest.getZ()+1);
        template.placeInWorld(level,origin,origin,new StructurePlaceSettings().setBoundingBox(clip)
                .setKnownShape(true).setIgnoreEntities(false),level.random,2);
        helper.runAfterDelay(8,()->{
            var people=level.getEntitiesOfClass(DwarfResident.class,new AABB(dest).inflate(2));
            helper.assertTrue(people.size()==1,"Expected only the resident inside the chunk clip");
            var saved=people.get(0).saveWithoutId(new CompoundTag());
            helper.assertTrue(saved.contains("ClanBed",Tag.TAG_LONG) && BlockPos.of(saved.getLong("ClanBed")).equals(bed),
                    "Bed offset did not resolve at the generated village");
            helper.assertTrue(BlockPos.of(saved.getLong("ClanWork")).equals(work),"Incorrect work position");
            helper.succeed();
        });
    }
}
