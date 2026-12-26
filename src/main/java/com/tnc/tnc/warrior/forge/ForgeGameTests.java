package com.tnc.tnc.warrior.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.gametest.*;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeGameTests {
    private ForgeGameTests(){}
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void blankCostsRiseAndNeverSpendTheWrongWeapon(GameTestHelper h) {
        var p=player(h);
        var inv=p.getInventory();
        for (int tier=1;tier<=5;tier++) {
            final int rank=tier;
            inv.clearContent();
            h.assertTrue(BlankBenchBlock.metalCount(rank)>BlankBenchBlock.metalCount(rank-1),"Metal cost must rise");
            inv.setItem(0,new ItemStack(BlankBenchBlock.metal(rank),BlankBenchBlock.metalCount(rank)-1));
            if (rank>1) {
                var donor=ForgeWeaponCatalog.ordered().stream().filter(e->e.rank()==rank-1).findFirst().orElseThrow();
                inv.setItem(1,donor.newStack());
                inv.setItem(2,donor.newStack());
            }
            h.assertTrue(BlankBenchBlock.plan(p,rank,1)==null,"Missing metal");
            inv.setItem(3,new ItemStack(BlankBenchBlock.metal(rank)));
            int slot=4;
            for (var t:BlankBenchBlock.trophies(rank)) {
                h.assertTrue(BlankBenchBlock.plan(p,rank,1)==null,"Every boss component required");
                if (t.item()==null || t.item()==Items.AIR) {h.succeed();return;}
                inv.setItem(slot++,new ItemStack(t.item(),t.count()));
            }
            var plan=BlankBenchBlock.plan(p,rank,1);
            h.assertTrue(plan!=null && plan[2]==0 && plan[1]==(rank==1?0:1),"Only the selected weapon is charged");
            h.assertTrue(inv.getItem(3).getCount()==1,"Planning never mutates inventory");
        }
        h.succeed();
    }
    private static ServerPlayer player(GameTestHelper h){return com.tnc.tnc.adventure.AdventureGameTests.player(h);}
    private static WarriorForgeEntity place(GameTestHelper h,BlockPos relative,net.minecraft.world.level.block.Block block){
        h.setBlock(relative,block);return (WarriorForgeEntity)h.getLevel().getBlockEntity(h.absolutePos(relative));
    }
    private static BlockHitResult hit(WarriorForgeEntity be){return new BlockHitResult(Vec3.atCenterOf(be.getBlockPos()).add(0,.3,0),Direction.UP,be.getBlockPos(),false);}
    private static void aim(ServerPlayer p,WarriorForgeEntity be,int zone){
        var pos=be.getBlockPos();var pattern=be.session==null?ForgePattern.JIAN:be.session.pattern;
        var at=WarriorForgeBlock.worldPoint(be.getBlockState(),pos,pattern.zoneCenter(zone,be.session==null?0:be.session.profileStep()),2,.5);
        p.setPos(at.x,at.y,at.z);p.setXRot(90);p.setYRot(0);
    }
    @GameTest(template="building_test_empty", timeoutTicks=30)
    public static void walkingIntoTheAnvilKeepsFeetOnTheFloor(GameTestHelper h) {
        var anvil = place(h,new BlockPos(3,2,3),WarriorForgeContent.ANVIL);
        var pos = anvil.getBlockPos();
        var smith = player(h);
        for (var side : Direction.Plane.HORIZONTAL) {
            double x = pos.getX() + .5 + side.getStepX()*1.20;
            double z = pos.getZ() + .5 + side.getStepZ()*1.20;
            smith.setPos(x,pos.getY(),z);
            smith.setOnGround(true);
            for (int step = 0; step < 12; step++) {
                smith.move(net.minecraft.world.entity.MoverType.SELF,new Vec3(-.12*side.getStepX(),0,-.12*side.getStepZ()));
                h.assertTrue(Math.abs(smith.getY()-pos.getY()) < .001,"No step up at the " + side + " edge");
            }
            h.assertTrue(smith.horizontalCollision, "Anvil stops the smith at its " + side + " edge");
        }
        var shape = anvil.getBlockState().getCollisionShape(h.getLevel(),pos);
        h.assertTrue(shape.toAabbs().size()==1 && shape.max(Direction.Axis.Y)==13/16.0,
                "A single solid side ends at the lower work surface");
        smith.discard();
        h.succeed();
    }

    @GameTest(template="building_test_empty", timeoutTicks=30)
    public static void storedBilletAndFinishedWeaponReturnToTheirMakersOnlyOnce(GameTestHelper h) {
        var smith = java.util.UUID.randomUUID();
        var apprentice = java.util.UUID.randomUUID();
        var weaponId = java.util.UUID.randomUUID();
        var shelf = new AnvilWorkShelf();

        var partial = new ItemStack(WarriorForgeContent.BILLET);
        partial.getOrCreateTag().putUUID("Maker", apprentice);
        partial.getOrCreateTag().putUUID("WorkId", java.util.UUID.randomUUID());
        var shaping = new ForgeSession(ForgePattern.GUANDAO, ForgeMaterial.SPIRIT);
        shaping.stage = ForgeSession.Stage.SHAPING;
        shaping.strokes = 7;
        shaping.deviation[1] = 22;
        partial.getOrCreateTag().put(ForgeJobData.KEY, ForgeJobData.save(shaping));
        var expectedBillet = partial.save(new net.minecraft.nbt.CompoundTag());

        var original = new ItemStack(WarriorForgeContent.BILLET);
        original.getOrCreateTag().putUUID("Maker", smith);
        original.getOrCreateTag().putUUID("WorkId", weaponId);
        var finished = new ItemStack(com.tnc.tnc.TNMod.HAN_IRON_JIAN.get());
        var assembled = new ForgeSession(ForgePattern.JIAN);
        assembled.stage = ForgeSession.Stage.READY;
        ForgeWeaponData.finish(finished, original, assembled);
        finished.setDamageValue(3);
        var expectedWeapon = finished.save(new net.minecraft.nbt.CompoundTag());

        h.assertTrue(shelf.store(apprentice, partial), "Incomplete billet can be stored");
        h.assertTrue(!shelf.store(apprentice, finished.copy()), "Existing claim cannot be overwritten");
        h.assertTrue(shelf.store(smith, finished), "Each maker gets a separate claim");
        var saved = new net.minecraft.nbt.CompoundTag();
        shelf.save(saved);
        var restored = new AnvilWorkShelf();
        restored.load(saved);
        h.assertTrue(restored.size() == 2, "Both claims survive reload");
        h.assertTrue(restored.claim(java.util.UUID.randomUUID()).isEmpty(), "A bystander cannot take a claim");
        var weapon = restored.claim(smith);
        h.assertTrue(expectedWeapon.equals(weapon.save(new net.minecraft.nbt.CompoundTag())),
                "Finished stack keeps the same weapon, custom name, damage and complete craft record");
        h.assertTrue(weapon.getOrCreateTag().getCompound(ForgeWeaponData.KEY).getUUID("WeaponId").equals(weaponId),
                "The original weapon identity is retained");
        h.assertTrue(restored.claim(smith).isEmpty(), "Retrying a claim never awards a second weapon");

        var afterClaim = new net.minecraft.nbt.CompoundTag();
        restored.save(afterClaim);
        var reopened = new AnvilWorkShelf();
        reopened.load(afterClaim);
        h.assertTrue(reopened.size() == 1 && reopened.claim(smith).isEmpty(), "A saved claim is not replayed");
        var billet = reopened.claim(apprentice);
        h.assertTrue(expectedBillet.equals(billet.save(new net.minecraft.nbt.CompoundTag())),
                "Other maker receives the same billet with its material, seven strikes and deviation");
        h.assertTrue(reopened.size() == 0 && reopened.claim(apprentice).isEmpty(), "All claims are exhausted");
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void independentStationsAndRecipesLoad(GameTestHelper h){
        for (var kind:ForgeSpirit.values()) {
            var recipe=h.getLevel().getRecipeManager().byKey(WarriorForgeContent.id("spirit_pearl_"+kind.id)).orElseThrow();
            var pearl=recipe.getResultItem(h.getLevel().registryAccess());
            h.assertTrue(pearl.is(kind.pearl) && pearl.getCount()==1,"One matching pearl "+kind.id);
            h.assertTrue(recipe.getIngredients().size()==9 && recipe.getIngredients().stream().allMatch(
                    ing->ing.getItems().length==1 && ing.test(new ItemStack(kind.shard))),"Nine matching shards "+kind.id);
        }
        for(String id:new String[]{"warrior_hearth","warrior_anvil","warrior_quench_bath","warrior_forge_hammer","warrior_sword_grip","warrior_long_grip","warrior_mace_grip"})
            h.assertTrue(h.getLevel().getRecipeManager().byKey(WarriorForgeContent.id(id)).isPresent(),"Survival recipe "+id);
        var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.ANVIL);
        h.assertTrue(be.kind()==WarriorForgeBlock.Kind.ANVIL,"Own independent anvil entity");h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void fullPhysicalCraftConsumesInputsOnceAndPreservesAllScores(GameTestHelper h){
        var p=player(h);var hearth=place(h,new BlockPos(2,2,2),WarriorForgeContent.HEARTH);
        var anvil=place(h,new BlockPos(4,2,2),WarriorForgeContent.ANVIL);
        var bath=place(h,new BlockPos(6,2,2),WarriorForgeContent.BATH);
        aim(p,hearth,1);p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_INGOT,4));
        hearth.interact(p,hit(hearth));
        h.assertTrue(!hearth.work.isEmpty() && p.getMainHandItem().isEmpty(),"Iron alone starts one billet");
        hearth.interact(p,hit(hearth));
        h.assertTrue(p.getMainHandItem().is(WarriorForgeContent.BILLET) && hearth.work.isEmpty(),"Cold metal can be drawn immediately");
        aim(p,anvil,1);
        h.assertTrue(anvil.accept(p,p.getMainHandItem()),"A cold-drawn blank goes straight onto the anvil");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        var cold=anvil.session;
        for (int i=0;i<cold.limit();i++) {
            for (int t=0;t<9;t++) cold.tick();
            aim(p,anvil,1);
            h.assertTrue(anvil.canHoldHammer(p) && anvil.beginHold(p),"Cold metal accepts a normal right-click hold at strike "+i);
            anvil.release(p,cold.heavyThresholdTicks());
        }
        h.assertTrue(cold.strokes==cold.limit() && cold.heat<80,"Every swing lands on the cooling 80-degree billet");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        anvil.interact(p,hit(anvil));
        aim(p,hearth,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_INGOT,4));
        hearth.interact(p,hit(hearth));
        for(int t=0;t<60;t++) hearth.session.tick();
        h.assertTrue(hearth.session.pumps==0 && hearth.session.heat==ForgeSession.HEARTH_REST_HEAT
                && hearth.session.fireCursor()<.02f,"The unfuelled hearth stays below the fast belt");
        var bellows=place(h,new BlockPos(2,2,3),WarriorForgeContent.BELLOWS);
        aim(p,bellows,1);bellows.interact(p,hit(bellows));
        for(int t=0;t<60 && Math.abs(hearth.session.fireCursor()-ForgeSession.FIRE_TARGET)>ForgeSession.FIRE_PRECISE_HALF;t++)
            hearth.session.tick();
        h.assertTrue(hearth.session.heat>300 && hearth.session.heat<650
                        && Math.abs(hearth.session.fireCursor()-ForgeSession.FIRE_TARGET)<=ForgeSession.FIRE_PRECISE_HALF,
                "One compression can carry the moving cursor into the bright core well before 650 degrees");
        aim(p,hearth,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ForgeSpirit.PHOENIX.pearl,2));
        hearth.interact(p,hit(hearth));
        hearth.interact(p,hit(hearth));
        h.assertTrue(p.getMainHandItem().getCount()==1 && hearth.session.spirit==ForgeSpirit.PHOENIX,
                "Repeated insertion consumes exactly one pearl");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        aim(p,hearth,1);hearth.interact(p,hit(hearth));
        h.assertTrue(p.getMainHandItem().is(WarriorForgeContent.BILLET)&&hearth.work.isEmpty(),"Only one transferable billet");
        aim(p,anvil,1);h.assertTrue(anvil.accept(p,p.getMainHandItem()),"Hot billet placed on anvil");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        var s=anvil.session;
        for(int i=0;i<ForgeSession.STANDARD_STRIKES;i++){
            for(int t=0;t<9;t++)s.tick();
            double x=s.pattern.workStart(s.profileStep())+s.pattern.workLength(s.profileStep())*((i%8+.5)/8);
            var at=WarriorForgeBlock.worldPoint(anvil.getBlockState(),anvil.getBlockPos(),x,2,.5);
            p.setPos(at.x,at.y,at.z);p.setXRot(90);anvil.release(p,s.heavyThresholdTicks());
        }
        h.assertTrue(s.strokes==8 && s.shapeScore==100,"Eight distinct, well-aimed strikes work the full blank");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);anvil.interact(p,hit(anvil));
        aim(p,bath,1);bath.water=10;h.assertTrue(bath.accept(p,p.getMainHandItem()),"Shaped billet reaches bath");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));bath.pose=0;bath.release(p,80);
        h.assertTrue(bath.water==9&&bath.session.quenchScore==100,"Real quench uses exactly one bath charge");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);bath.interact(p,hit(bath));
        var billet=p.getMainHandItem().copy();
        h.assertTrue(!anvil.accept(p,billet),"New blades fit the hafting stand");
        var stand=place(h,new BlockPos(6,2,4),WarriorForgeContent.PRESS);
        aim(p,stand,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.SWORD_GRIP));
        stand.interact(p,hit(stand));
        h.assertTrue(stand.work.is(WarriorForgeContent.SWORD_GRIP),"Grip held in jaws");
        p.setItemInHand(InteractionHand.MAIN_HAND,billet);stand.interact(p,hit(stand));
        var result=p.getMainHandItem();var record=result.getTag().getCompound(ForgeWeaponData.KEY);
        h.assertTrue(ForgeSpirit.weapon(result)==ForgeSpirit.PHOENIX,"Forged sword inherits its infused spirit");
        for (var step : ForgeQuest.values()) {
            var id=WarriorForgeContent.id("smithy/"+step.name().toLowerCase(java.util.Locale.ROOT));
            var advancement=p.server.getAdvancements().getAdvancement(id);
            h.assertTrue(advancement!=null && p.getAdvancements().getOrStartProgress(advancement).isDone()
                    == (step!=ForgeQuest.SUMMON),"Smithy milestone after assembly: "+id);
        }
        h.assertTrue(stand.work.isEmpty() && record.getDouble("S")==100,"Entire worked length carried to finished sword");
        var clientStand = new WarriorForgeEntity(stand.getBlockPos(), stand.getBlockState());
        clientStand.load(stand.getUpdateTag());
        h.assertTrue(clientStand.work.isEmpty() && ItemStack.isSameItemSameTags(clientStand.assemblyDisplay, result)
                        && clientStand.assemblyForm != null && clientStand.assemblyForm.shapeScore == 100,
                "Observers see the actual assembled weapon and billet after immediate delivery");
        h.assertTrue(!stand.saveWithoutMetadata().contains("AssemblyDisplay"),
                "The temporary animation must never persist a second reward");
        h.assertTrue(result.getEnchantmentTags().size()>=2,"Precise lift leaves compatible enchantments");
        h.assertTrue(ForgeWeaponData.needsName(result)==(s.lastBonus==s.bonusCap()),"Only a crowned perfect blade can be named");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void perfectLegacyBilletKeepsItsGradeOnTheNewStand(GameTestHelper h) {
        var smith = player(h);
        var stand = place(h,new BlockPos(2,2,2),WarriorForgeContent.PRESS);
        aim(smith,stand,1);
        var legacy = new ForgeSession(ForgePattern.JIAN);
        legacy.stage = ForgeSession.Stage.ASSEMBLY;
        legacy.quenched = true;
        legacy.heatScore = legacy.hammerScore = legacy.shapeScore = legacy.quenchScore = 100;
        var billet = new ItemStack(WarriorForgeContent.BILLET);
        billet.getOrCreateTag().putUUID("Maker", smith.getUUID());
        var archived = ForgeJobData.save(legacy);
        archived.remove("Design");
        billet.getOrCreateTag().put(ForgeJobData.KEY,archived);
        smith.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.SWORD_GRIP));
        stand.interact(smith,hit(stand));
        smith.setItemInHand(InteractionHand.MAIN_HAND,billet);
        stand.interact(smith,hit(stand));
        var finished = smith.getMainHandItem();
        h.assertTrue(ForgeWeaponData.needsName(finished) && finished.getTag().getCompound(ForgeWeaponData.KEY).getInt("Version")==2,
                "Perfect old work retains its original grade, naming rights and stat formula on the stand");
        smith.discard();
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void designSelectionSurvivesSaveAndPhysicalAssembly(GameTestHelper h) {
        var smith = player(h);
        var hearth = place(h,new BlockPos(2,2,2),WarriorForgeContent.HEARTH);
        aim(smith,hearth,1);
        var id = WarriorForgeContent.id("ring_pommel_dao");
        var pattern = ForgeWeaponCatalog.find(id).pattern();
        h.assertTrue(!hearth.selectDesign(smith,WarriorForgeContent.id("not_registered")),"Unknown design rejected");
        h.assertTrue(hearth.selectDesign(smith,id),"Additional weapon is available");
        hearth.load(hearth.saveWithoutMetadata());
        h.assertTrue(id.equals(hearth.selectedWeaponId()),"Idle hearth remembers its exact selected design");
        var other = player(h);
        aim(other,hearth,1);
        h.assertTrue(hearth.selectDesign(other,WarriorForgeContent.id("iron_jian_mace")),"A second player chooses a different design");
        other.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(material("spirit_iron"),6));
        other.setShiftKeyDown(true);
        hearth.interact(other,hit(hearth));
        other.setShiftKeyDown(false);
        h.assertTrue(WarriorForgeEntity.getCommissionMaterial(other)==ForgeMaterial.RADIANT
                     && WarriorForgeEntity.getCommissionMaterial(smith)==ForgeMaterial.SPIRIT,"Alloy choice belongs to the smith");
        smith.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(material("spirit_iron"),pattern.iron));
        hearth.interact(smith,hit(hearth));
        h.assertTrue(hearth.work.isEmpty() && smith.getMainHandItem().getCount()==pattern.iron,"Missing blank keeps all metal");
        smith.getInventory().setItem(1,new ItemStack(WarriorForgeContent.CORES[2]));
        hearth.interact(smith,hit(hearth));
        h.assertTrue(smith.getInventory().getItem(1).isEmpty(),"Consumed exactly one blank");
        h.assertTrue(id.equals(hearth.session.weaponId()) && hearth.session.material==ForgeMaterial.SPIRIT,
                     "Another player's public selection cannot change my billet or require their alloy payment");
        h.assertTrue(!hearth.selectDesign(other,WarriorForgeContent.id("han_iron_jian")),"Unknown plans cannot be selected");
        ForgeBlueprints.learn(other,ForgeWeaponCatalog.find(WarriorForgeContent.id("han_iron_jian")));
        h.assertTrue(hearth.selectDesign(other, WarriorForgeContent.id("han_iron_jian")) && hearth.session.weaponId().equals(id)
                && WarriorForgeEntity.getCommissionDesign(other).equals(WarriorForgeContent.id("han_iron_jian")),
                "Another owner may plan their next commission while a different billet heats");
        hearth.session.stage = ForgeSession.Stage.ASSEMBLY;
        hearth.session.quenched = true;
        hearth.take(smith);
        var billet = smith.getMainHandItem().copy();
        var stand = place(h,new BlockPos(4,2,2),WarriorForgeContent.PRESS);
        aim(smith,stand,1);
        var grip = pattern == ForgePattern.JIAN ? WarriorForgeContent.SWORD_GRIP :
                pattern == ForgePattern.MACE ? WarriorForgeContent.MACE_GRIP : WarriorForgeContent.LONG_GRIP;
        smith.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(grip));
        stand.interact(smith,hit(stand));
        smith.setItemInHand(InteractionHand.MAIN_HAND,billet);
        stand.interact(smith,hit(stand));
        h.assertTrue(smith.getMainHandItem().is(ForgeWeaponCatalog.find(id).item()),"Assembly delivers the exact selected registry item");
        smith.discard(); other.discard();
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void commissionedOrdersKeepTheirPaymentAndResultAcrossReload(GameTestHelper h) {
        var smith = player(h);
        var worker = new net.minecraft.world.entity.decoration.ArmorStand(h.getLevel(),0,0,0);
        var design = ForgeWeaponCatalog.find(WarriorForgeContent.id("ring_pommel_dao"));
        var hearth = place(h,new BlockPos(2,2,2),WarriorForgeContent.HEARTH);
        aim(smith,hearth,1);
        hearth.selectDesign(smith,design.id());
        var other = player(h);
        aim(other,hearth,1);
        var secondDesign = ForgeWeaponCatalog.find(WarriorForgeContent.id("iron_jian_mace"));
        hearth.selectDesign(other,secondDesign.id());
        var grip = WarriorForgeContent.SWORD_GRIP;
        var ledger = new ForgeCommissionLedger();
        var orders = ledger.queue(worker.getUUID(),smith.getUUID());
        smith.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_INGOT,design.pattern().iron));
        ForgeCommission.orderAtWorkshop(smith,worker,ledger,orders);
        h.assertTrue(smith.getMainHandItem().getCount()==design.pattern().iron && orders.isEmpty(),"No partial debit");
        smith.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(grip));
        ForgeCommission.orderAtWorkshop(smith,worker,ledger,orders);
        h.assertTrue(orders.isEmpty() && smith.getOffhandItem().is(grip) && smith.getMainHandItem().getCount()==design.pattern().iron,"Missing blank cannot consume grip or metal");
        smith.getInventory().setItem(1,new ItemStack(WarriorForgeContent.CORES[2]));
        ForgeCommission.orderAtWorkshop(smith,worker,ledger,orders);
        h.assertTrue(orders.size()==1,"Paid order accepted after another player selected a different design");
        other.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_INGOT,secondDesign.pattern().iron));
        other.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(WarriorForgeContent.MACE_GRIP));
        var otherWorker = new net.minecraft.world.entity.decoration.ArmorStand(h.getLevel(),0,0,0);
        var otherOrders = ledger.queue(otherWorker.getUUID(),other.getUUID());
        other.getInventory().setItem(1,new ItemStack(WarriorForgeContent.CORES[2]));
        ForgeCommission.orderAtWorkshop(other,otherWorker,ledger,otherOrders);
        h.assertTrue(ItemStack.of(otherOrders.getCompound(0).getCompound("Result")).is(secondDesign.item()),
                "Second employer pays for and receives their own submitted design");
        h.assertTrue(smith.getMainHandItem().isEmpty() && smith.getOffhandItem().isEmpty(),"Metal and offhand grip consumed once");
        h.assertTrue(!ForgeCommission.claim(smith,worker,ledger,orders),"Work in progress cannot be claimed");
        for (int i=0;i<60;i++) ForgeCommission.advance(orders);
        var saved = ledger.save(new net.minecraft.nbt.CompoundTag());
        var restored = ForgeCommissionLedger.load(saved);
        var reloaded = restored.queue(worker.getUUID(),smith.getUUID());
        var expected = reloaded.getCompound(0).getCompound("Result").copy();
        for (int slot = 0; slot < 36; slot++) smith.getInventory().setItem(slot,new ItemStack(Items.STONE,64));
        h.assertTrue(!ForgeCommission.claim(smith,worker,restored,reloaded) && reloaded.size()==1,
                "A full inventory and occupied hand leave the finished order untouched");
        smith.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        h.assertTrue(ForgeCommission.claim(smith,worker,restored,reloaded),"Finished order claim");
        h.assertTrue(smith.getMainHandItem().is(design.item()) && expected.equals(smith.getMainHandItem().save(new net.minecraft.nbt.CompoundTag())),
                "Exactly the original sealed result is delivered with its enchantments and work record");
        var record = smith.getMainHandItem().getTag().getCompound(ForgeWeaponData.KEY);
        h.assertTrue(record.getBoolean("Commissioned") && record.getUUID("ForgeWorker").equals(worker.getUUID()),"Commission keeps provenance");
        smith.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var after = ForgeCommissionLedger.load(restored.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(!ForgeCommission.claim(smith,worker,after,after.queue(worker.getUUID(),smith.getUUID())),"Delivered award cannot be recreated");
        smith.discard(); other.discard(); h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void commissionedPerfectWorkStillNeedsTheRareFinalRoll(GameTestHelper h) {
        var smith = player(h);
        var worker = new net.minecraft.world.entity.decoration.ArmorStand(h.getLevel(),0,0,0);
        var design = ForgeWeaponCatalog.find(WarriorForgeContent.id("han_iron_jian"));
        for (int roll = 0; roll < 10; roll++) {
            final int finalRoll = roll;
            var draws = new net.minecraft.world.level.levelgen.LegacyRandomSource(443L) {
                @Override public int nextInt(int bound) {
                    return switch (bound) {
                        case 100,20 -> 0; // Premium and perfectly worked.
                        case 64 -> 63;    // Capped last strike.
                        case 10 -> finalRoll;
                        default -> super.nextInt(bound);
                    };
                }
            };
            var product = ForgeCommission.createProduct(design,ForgeMaterial.BASE,smith,worker,draws);
            var record = product.getTag().getCompound(ForgeWeaponData.KEY);
            var work = ForgeJobData.load(record);
            var expected = roll == 0 ? ForgeQuality.PRIMORDIAL : ForgeQuality.MASTER;
            h.assertTrue(ForgeWeaponData.quality(product) == expected && work.quality() == expected
                            && product.getHoverName().getString().startsWith(expected.title)
                            && ForgeWeaponData.needsName(product) == (roll == 0)
                            && record.getBoolean("DivineRecorded") == (roll == 0)
                            && work.lastBonus == work.bonusCap() - (roll == 0 ? 0 : 1),
                    "Every final roll produces matching grade, name, naming rights and attack bonus: " + roll);
        }
        smith.discard(); h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void coldIncompleteWorkCanBeTakenBackWithoutResettingMistakes(GameTestHelper h){
        var p=player(h);var anvil=place(h,new BlockPos(2,2,2),WarriorForgeContent.ANVIL);aim(p,anvil,1);
        var billet=new ItemStack(WarriorForgeContent.BILLET);billet.getOrCreateTag().putUUID("Maker",p.getUUID());
        var s=new ForgeSession(ForgePattern.JIAN);s.heat=750;s.takeFromFire();s.strike(2,2);s.heat=620;
        billet.getOrCreateTag().put(ForgeJobData.KEY,ForgeJobData.save(s));p.setItemInHand(InteractionHand.MAIN_HAND,billet);anvil.accept(p,billet);
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);anvil.interact(p,hit(anvil));
        h.assertTrue(anvil.work.isEmpty()&&p.getMainHandItem().is(WarriorForgeContent.BILLET),"Cold unfinished work is retrievable");
        var hearth=place(h,new BlockPos(4,2,2),WarriorForgeContent.HEARTH);aim(p,hearth,1);hearth.accept(p,p.getMainHandItem());
        h.assertTrue(hearth.session.heat==750&&hearth.session.strokes==1&&hearth.session.strikeTotal<50,"Reheat recovers heat but preserves earlier strike and error");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void processSaveReloadAndOwnershipNeverCloneTheWorkpiece(GameTestHelper h){
        var p=player(h);var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.ANVIL);aim(p,be,1);
        var s=new ForgeSession(ForgePattern.MACE);s.heat=750;s.takeFromFire();s.strike(2,2);
        be.work=new ItemStack(WarriorForgeContent.BILLET);be.owner=p.getUUID();be.session=s;be.changed();
        var saved=be.saveWithoutMetadata();var restored=new WarriorForgeEntity(be.getBlockPos(),be.getBlockState());restored.load(saved);
        h.assertTrue(restored.owner.equals(p.getUUID())&&restored.session.strokes==1&&restored.session.strikeTotal==s.strikeTotal,"Pause/reload preserves owner and scores");
        var other=java.util.UUID.randomUUID();var stranger=new ItemStack(WarriorForgeContent.BILLET);stranger.getOrCreateTag().putUUID("Maker",other);stranger.getOrCreateTag().put(ForgeJobData.KEY,ForgeJobData.save(s));
        h.assertTrue(!be.accept(p,stranger)&&stranger.getCount()==1,"Occupied/foreign work not consumed");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void normalHammerInteractionReachesItemUseAndOnlyForgedWeaponsChangeDurability(GameTestHelper h){
        var p=player(h);var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.ANVIL);aim(p,be,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        var result=be.getBlockState().use(h.getLevel(),p,InteractionHand.MAIN_HAND,hit(be));
        h.assertTrue(result==net.minecraft.world.InteractionResult.PASS,"Block must not swallow hammer held-use");
        be.owner=p.getUUID();be.work=new ItemStack(WarriorForgeContent.BILLET);
        be.session=new ForgeSession(ForgePattern.JIAN);be.session.heat=750;be.session.takeFromFire();aim(p,be,0);
        var aim=(BlockHitResult)p.pick(5,1,false);
        WarriorForgeContent.HAMMER.useOn(new net.minecraft.world.item.context.UseOnContext(p,InteractionHand.MAIN_HAND,aim));
        h.assertTrue(p.isUsingItem(),"Vanilla item use really starts server-measured hammer hold");
        p.releaseUsingItem();
        h.assertTrue(be.session.strokes==1,"Vanilla release really resolves one light hammer strike");
        var normal=new ItemStack(com.tnc.tnc.TNMod.HAN_IRON_JIAN.get());var forged=normal.copy();var data=new net.minecraft.nbt.CompoundTag();data.putInt("Quality",6);forged.getOrCreateTag().put(ForgeWeaponData.KEY,data);
        h.assertTrue(normal.getMaxDamage()==850&&forged.getMaxDamage()==1360,"Quality durability hook applies only to forged item");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void emptyBathCannotUndoSuccessfulQuenching(GameTestHelper h){
        var p=player(h);var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.BATH);aim(p,be,1);
        be.owner=p.getUUID();be.work=new ItemStack(WarriorForgeContent.BILLET);
        be.session=new ForgeSession(ForgePattern.JIAN);be.session.stage=ForgeSession.Stage.ASSEMBLY;be.session.quenched=true;be.session.quenchScore=97;be.water=0;
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        h.assertTrue(!be.beginHold(p)&&be.session.stage==ForgeSession.Stage.ASSEMBLY&&be.session.quenchScore==97,"Empty bath does not undo existing successful quench");
        p.discard();h.succeed();
    }
    private static Item material(String id) {
        return net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(WarriorForgeContent.id(id));
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void everyFacingKeepsVisibleWorkpieceAndHitZonesAligned(GameTestHelper h){
        var pos=h.absolutePos(new BlockPos(2,2,2));
        for(var facing:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
            var state=WarriorForgeContent.ANVIL.defaultBlockState().setValue(WarriorForgeBlock.FACING,facing);
            for(var pattern:ForgePattern.values())for(int strokes:new int[]{0,6,12})for(int zone=0;zone<3;zone++){
                double local=pattern.zoneCenter(zone,strokes);
                var at=WarriorForgeBlock.worldPoint(state,pos,local,1.19,.5);
                double roundtrip=WarriorForgeBlock.localX(state,pos,at);
                h.assertTrue(Math.abs(roundtrip-local)<.000001,"Facing transform roundtrip: "+facing+" "+pattern);
                h.assertTrue(pattern.zoneAt(roundtrip,strokes)==zone,"The lit target resolves to its real hit region: "+facing+" "+pattern+" "+zone);
            }
        }
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void ordinarySpiritIronNeverSpendsNearbyRadiantGold(GameTestHelper h){
        var p=player(h);var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.HEARTH);aim(p,be,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(material("spirit_iron"),4));
        p.getInventory().setItem(1,new ItemStack(Items.COAL));p.getInventory().setItem(2,new ItemStack(material("radiant_gold"),2));
        be.interact(p,hit(be));
        h.assertTrue(be.session!=null&&be.session.material==ForgeMaterial.SPIRIT,"Spirit source starts the explicitly default middle tier");
        h.assertTrue(p.getInventory().getItem(2).getCount()==2,"Ordinary spirit work never silently takes gold");
        h.assertTrue(p.getMainHandItem().isEmpty() && p.getInventory().getItem(1).is(Items.COAL) && p.getInventory().getItem(1).getCount()==1,"Spirit work uses the metal and leaves carried coal untouched");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void radiantSelectionAndMissingInputsCannotConsumeEarly(GameTestHelper h){
        var p=player(h);var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.HEARTH);aim(p,be,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(material("spirit_iron"),4));
        p.getInventory().setItem(1,new ItemStack(Items.COAL));p.getInventory().setItem(2,new ItemStack(material("radiant_gold")));
        p.setShiftKeyDown(true);be.interact(p,hit(be));p.setShiftKeyDown(false);
        h.assertTrue(be.selectedMaterial==ForgeMaterial.RADIANT&&be.work.isEmpty()&&p.getMainHandItem().getCount()==4,"Choosing a tier does not start work or take items");
        be.interact(p,hit(be));
        h.assertTrue(be.work.isEmpty()&&p.getMainHandItem().getCount()==4&&p.getInventory().getItem(1).getCount()==1&&p.getInventory().getItem(2).getCount()==1,"Insufficient composite gold leaves all inputs untouched");
        p.getInventory().setItem(3,new ItemStack(material("radiant_gold")));be.interact(p,hit(be));
        h.assertTrue(be.session!=null&&be.session.material==ForgeMaterial.RADIANT,"Explicit composite choice starts once every ingredient exists");
        h.assertTrue(p.getInventory().getItem(2).isEmpty() && p.getInventory().getItem(3).isEmpty() && p.getInventory().getItem(1).getCount()==1,"Composite consumes the two gold units only and leaves carried coal untouched");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void baseIronRemainsBaseEvenAfterSelectingCompositeTier(GameTestHelper h){
        var p=player(h);var be=place(h,new BlockPos(2,2,2),WarriorForgeContent.HEARTH);aim(p,be,1);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(material("spirit_iron"),4));
        p.setShiftKeyDown(true);be.interact(p,hit(be));p.setShiftKeyDown(false);
        h.assertTrue(WarriorForgeEntity.getCommissionMaterial(p)==ForgeMaterial.RADIANT,"Smith selected composite personally");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.IRON_INGOT,4));p.getInventory().setItem(1,new ItemStack(Items.COAL));p.getInventory().setItem(2,new ItemStack(material("radiant_gold"),2));
        be.interact(p,hit(be));
        h.assertTrue(be.session!=null&&be.session.material==ForgeMaterial.BASE&&p.getInventory().getItem(2).getCount()==2,"Old iron recipe retains base strength and leaves gold untouched");
        p.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void materialStrengthDoesNotAlterUntaggedOrLegacyWeapons(GameTestHelper h){
        var normal=new ItemStack(com.tnc.tnc.TNMod.HAN_IRON_JIAN.get());var old=normal.copy();
        var legacy=new net.minecraft.nbt.CompoundTag();legacy.putInt("Quality",6);old.getOrCreateTag().put(ForgeWeaponData.KEY,legacy);
        h.assertTrue(normal.getMaxDamage()==850&&old.getMaxDamage()==1360,"Unmarked and old base-tier forged durability stay unchanged");
        var session=new ForgeSession(ForgePattern.JIAN,ForgeMaterial.RADIANT);session.stage=ForgeSession.Stage.READY;
        session.heatScore=session.hammerScore=session.shapeScore=session.quenchScore=session.assemblyScore=100;
        var forged=normal.copy();ForgeWeaponData.finish(forged,new ItemStack(WarriorForgeContent.BILLET),session);
        h.assertTrue(forged.getMaxDamage()==1904,"Material 1.4 and earned quality 1.6 multiply once");
        double before=normal.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().filter(m->m.getOperation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION).mapToDouble(m->m.getAmount()).sum();
        double after=forged.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream().filter(m->m.getOperation()==net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION).mapToDouble(m->m.getAmount()).sum();
        h.assertTrue(Math.abs(after-before*1.30)<.00001,"Material and quality attack add together and affect only weapon contribution");
        h.succeed();
    }
}
