package com.tnc.tnc.life.routes;
import com.tnc.tnc.adventure.AdventureGameTests;
import com.tnc.tnc.life.pasture.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraftforge.gametest.*;
@GameTestHolder("tncroute") @PrefixGameTestTemplate(false)
public final class RouteGameTests {
    @GameTest(template="empty",batch="realm")
    public static void realmPortsAndSupply(GameTestHelper h){
        var l=h.getLevel();var p=AdventureGameTests.player(h);
        var root=node(h,RouteKind.WORLD_ROOT,new BlockPos(2,2,2),p.getUUID());
        var junction=node(h,RouteKind.ROOT_JUNCTION,new BlockPos(3,2,2),p.getUUID());
        var a=node(h,RouteKind.ROOT_SATELLITE,new BlockPos(1,2,1),p.getUUID());
        var b=node(h,RouteKind.ROOT_SATELLITE,new BlockPos(1,2,3),p.getUUID());
        var cable=node(h,RouteKind.CRYSTAL_WIRE,new BlockPos(4,2,2),p.getUUID());
        var back=node(h,RouteKind.CRYSTAL_WIRE,new BlockPos(3,2,3),p.getUUID());
        h.assertTrue(RouteConnections.compatible(l,junction.getBlockPos(),cable.getBlockPos()),"east port");
        h.assertTrue(!RouteConnections.compatible(l,junction.getBlockPos(),back.getBlockPos()),"no phantom south port");
        root.getPersistentData().putLong("ArmA",a.getBlockPos().asLong());
        root.getPersistentData().putLong("ArmB",b.getBlockPos().asLong());
        for(var arm:java.util.List.of(a,b))arm.getPersistentData().putLong("ParentRoot",root.getBlockPos().asLong());
        junction.mana=24000;
        for(int i=0;i<94;i++)RealmRoots.ready(l,root,true);
        h.assertTrue(a.mana==12000&&b.mana==12000&&junction.mana==0&&RealmRoots.ready(l,root,false),"conserved split");
        b.owner=java.util.UUID.randomUUID();
        h.assertTrue(!RealmRoots.ready(l,root,false),"reject foreign endpoint");
        h.succeed();
    }
    @GameTest(template="empty",batch="realm")
    public static void realmSlimeCapture(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var slime=net.minecraft.world.entity.EntityType.SLIME.create(h.getLevel());
        slime.setSize(2,true);slime.setPos(p.position());slime.setHealth(1);
        var vial=new ItemStack(RouteContent.item("capture_shrink_elixir"));
        var cage=new ItemStack(RouteContent.item("ecology_restraint_cage"));
        h.assertTrue(!com.tnc.tnc.arcana.ArcanaCages.capture(p,slime,cage),"requires shrink potion");
        h.assertTrue(com.tnc.tnc.arcana.ArcanaEcology.applyAnimal(p,slime,"capture_shrink_elixir",vial),"shrink");
        h.assertTrue(com.tnc.tnc.arcana.ArcanaCages.capture(p,slime,cage),"capture");
        h.succeed();
    }
    @GameTest(template="empty",batch="realm")
    public static void realmPermanentSave(GameTestHelper h){
        var site=new BlockPos(120,60,64);var state=new RealmRoots();
        state.sunCharge=StarEngine.LIMIT;state.testSite=site;
        h.assertTrue(!state.light(site),"no proof");
        state.qualified=true;state.sunCharge=StarEngine.COST-1;
        h.assertTrue(!state.light(site)&&state.sunCharge==StarEngine.COST-1,"short by one M");
        state.sunCharge=StarEngine.LIMIT;
        var data=RealmRoots.read(state.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(data.sunCharge==8000000000L&&!data.light(site.above()),"long persistence, wrong anchor");
        h.assertTrue(data.light(site)&&data.sunCharge==7988000000L,"one ignition");
        var saved=data.save(new net.minecraft.nbt.CompoundTag());
        var reload=RealmRoots.read(saved);
        h.assertTrue(saved.getBoolean("Restored")&&!reload.light(site)&&reload.sunCharge==7988000000L,"saved, no double payment");
        var other=new RealmRoots();
        h.assertTrue(!other.qualified&&other.sunCharge==0&&!other.light(site),"other realm unaffected");
        h.succeed();
    }
    @GameTest(template="empty",batch="realm")
    public static void realmForgeAccounting(GameTestHelper h){
        var l=h.getLevel();var id=AdventureGameTests.player(h).getUUID();
        var press=node(h,RouteKind.PULSE_PRESS,new BlockPos(2,2,2),id);
        var hood=node(h,RouteKind.HOOD,new BlockPos(3,2,2),id);
        press.inventory.setItem(0,new ItemStack(RouteContent.item("star_marrow")));
        press.inventory.setItem(1,new ItemStack(RouteContent.item("pulse_core")));
        for(int i=0;i<30;i++){press.receive(150);RouteWork.tick(l,press);}
        h.assertTrue(press.inventory.getItem(4).isEmpty(),"old reserves cannot replace fresh monster power");
        hood.receive(1600);RealmRoots.born(l,hood,1600,false);
        h.assertTrue(hood.mana==1600,"plant energy cannot fill monster quota");
        RealmRoots.born(l,hood,1600,true);
        h.assertTrue(hood.mana==100,"siphon only missing amount");
        RouteWork.tick(l,press);
        h.assertTrue(press.inventory.getItem(4).is(RouteContent.item("fiend_core"))&&press.inventory.getItem(4).getCount()==2,"two cores");
        h.assertTrue(press.inventory.getItem(0).isEmpty()&&press.inventory.getItem(1).isEmpty()&&press.mana==0,"ingredients and energy consumed");
        RouteWork.tick(l,press);
        h.assertTrue(press.inventory.getItem(4).getCount()==2,"no duplicate");
        h.succeed();
    }
    @GameTest(template="empty",batch="realm")
    public static void realmRegistered(GameTestHelper h){
        for(String id:"return_pinion lightning_rail wind_brake star_aegis fiend_core lunar_crown solar_heart eclipse_lens stellar_pinion dawn_spark root_junction root_satellite deep_bank world_root artificial_sun ember_briar blink_vine".split(" "))
            h.assertTrue(RouteContent.item(id)!=Items.AIR&&RouteContent.item(id)!=null,id);
        for(String id:"solar_heart lunar_crown eclipse_lens deep_bank stellar_pinion artificial_sun dawn_spark root_junction root_satellite".split(" "))
            h.assertTrue(h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("tnc:hearth/"+id)).isPresent(),"recipe "+id);
        h.assertTrue(StarEngine.LIMIT>Integer.MAX_VALUE&&StarEngine.COST==12000000L,"long capacity");
        h.succeed();
    }
    @GameTest(template="empty",batch="realm")
    public static void realmCondense(GameTestHelper h){
        var p=AdventureGameTests.player(h);var n=node(h,RouteKind.DEEP_BANK,new BlockPos(2,2,2),p.getUUID());

        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,new ItemStack(RouteContent.item("fiend_core")));
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,new ItemStack(RouteContent.item("eclipse_lens")));
        p.getInventory().add(new ItemStack(RouteContent.item("star_marrow"),2));
        n.mana=23999;StarEngine.use(p,n,hand);
        h.assertTrue(n.mana==23999&&!p.getMainHandItem().isEmpty()&&!p.getOffhandItem().isEmpty(),"partial power is safe");
        n.mana++;StarEngine.use(p,n,hand);
        h.assertTrue(n.mana==0&&p.getInventory().countItem(RouteContent.item("world_root"))==1,"root delivered");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void memoryBloom(GameTestHelper h){
        var l=h.getLevel();var p=AdventureGameTests.player(h);
        var key=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnclens","memory_bloom");
        var block=net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(key);
        var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(key);
        var recipe=l.getRecipeManager().byKey(key).orElseThrow();
        h.assertTrue(block!=null&&block!=Blocks.AIR&&block.asItem()==item&&recipe.getResultItem(l.registryAccess()).is(item),"flower registry and recipe");
        var pos=h.absolutePos(new BlockPos(2,2,2));
        l.setBlock(pos.below(),Blocks.STONE.defaultBlockState(),3);
        l.setBlock(pos,block.defaultBlockState(),3);
        block.setPlacedBy(l,pos,l.getBlockState(pos),p,new ItemStack(item));
        var root=l.getBlockEntity(pos);
        var saved=root.saveWithoutMetadata();
        h.assertTrue(saved.getUUID("Planter").equals(p.getUUID()),"planter");
        root.load(saved);
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.UP,pos,false);
        var other=AdventureGameTests.player(h);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        h.assertTrue(l.getBlockState(pos).use(l,other,hand,hit)==net.minecraft.world.InteractionResult.FAIL,"foreign access");
        p.setShiftKeyDown(true);p.setYRot(90);
        l.getBlockState(pos).use(l,p,hand,hit);
        h.assertTrue(l.getBlockState(pos).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)==p.getDirection(),"rotate");
        l.removeBlock(pos.below(),false);
        h.assertTrue(l.getBlockState(pos).isAir(),"unsupported bloom");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void jawUpgrade(GameTestHelper h){
        var p=AdventureGameTests.player(h);var l=h.getLevel();
        var vat=node(h,RouteKind.BLEND,new BlockPos(1,2,2),p.getUUID());
        int slot=0;
        for(String key:"jaw_sample vine_sinew resonance_gel".split(" "))
            vat.inventory.setItem(slot++,new ItemStack(RouteContent.item(key)));
        vat.mana=80;
        for(int i=0;i<8;i++)RootWorks.tick(l,vat);
        h.assertTrue(vat.mana==0&&vat.inventory.getItem(4).is(RouteContent.item("mutant_thorn"))&&vat.inventory.getItem(4).getCount()==2,"thorn culture");
        var jaw=node(h,RouteKind.JAW,new BlockPos(3,2,2),p.getUUID());
        JawWinch.adjust(p,jaw);
        jaw.mana=36;jaw.inventory.setItem(0,new ItemStack(Items.RAW_GOLD,2));
        JawWinch.adjust(p,jaw);
        for(int i=0;i<4;i++)RootWorks.tick(l,jaw);
        h.assertTrue(JawWinch.mode(jaw)==1&&jaw.mana==0&&jaw.inventory.getItem(4).getCount()==3&&jaw.inventory.getItem(5).isEmpty(),"hard jaw cost and yield");
        jaw.inventory.removeItemNoUpdate(4);JawWinch.adjust(p,jaw);
        jaw.load(jaw.saveWithoutMetadata());
        jaw.mana=24;jaw.inventory.setItem(0,new ItemStack(Items.RAW_IRON,2));
        jaw.inventory.setItem(5,new ItemStack(Items.DIRT));
        for(int i=0;i<6;i++)RootWorks.tick(l,jaw);
        h.assertTrue(jaw.mana==24&&jaw.inventory.getItem(0).getCount()==2,"blocked byproduct");
        jaw.inventory.removeItemNoUpdate(5);
        for(int i=0;i<6;i++)RootWorks.tick(l,jaw);
        h.assertTrue(jaw.mana==0&&jaw.inventory.getItem(4).getCount()==3&&jaw.inventory.getItem(5).is(RouteContent.item("warm_slag")),"soft jaw bonus");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void sealTransfer(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var l=h.getLevel();
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        var first=node(h,RouteKind.TREE,new BlockPos(1,2,2),p.getUUID());
        var second=node(h,RouteKind.TREE,new BlockPos(3,2,2),p.getUUID());
        var seal=new ItemStack(RouteContent.item("tree_seal"));
        p.setItemInHand(hand,seal);
        seal.getOrCreateTag().putInt("Policy",2);
        TreeLedger.use(p,first,hand,Direction.UP);
        var ledger=TreeLedger.get(l);
        var id=first.getPersistentData().getUUID("TreeId");
        var tree=ledger.trees.get(id);
        h.assertTrue(tree.team==3&&TreeSeal.permits(tree,p,TreeSeal.TAKE),"owner retains full control");
        tree.page(0,ledger).setItem(0,new ItemStack(Items.DIAMOND,7));
        seal.getOrCreateTag().putInt("Policy",6);
        TreeLedger.use(p,first,hand,Direction.UP);
        var copy=seal.copy();
        var saved=TreeLedger.load(ledger.save(new net.minecraft.nbt.CompoundTag())).trees.get(id);
        h.assertTrue(saved.sealed&&saved.team==3&&!TreeSeal.permits(tree,p,TreeSeal.VIEW)&&!TreeLedger.matches(tree,first),"seal persistence");
        TreeLedger.use(p,second,hand,Direction.UP);
        h.assertTrue(TreeLedger.matches(tree,second)&&!TreeLedger.matches(tree,first)&&tree.page(0,ledger).getItem(0).getCount()==7,"single relocation");
        p.setItemInHand(hand,copy);
        TreeLedger.use(p,first,hand,Direction.UP);
        h.assertTrue(TreeLedger.matches(tree,second)&&!TreeLedger.matches(tree,first),"replayed transfer");
        p.setItemInHand(hand,seal);
        seal.getOrCreateTag().putInt("Policy",6);
        TreeLedger.use(p,second,hand,Direction.UP);
        p.setItemInHand(hand,new ItemStack(RouteContent.item("tree_seal")));
        TreeLedger.use(p,second,hand,Direction.UP);
        h.assertTrue(TreeLedger.matches(tree,second),"owner recovers lost seal");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void rootIntake(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var id=p.getUUID();var l=h.getLevel();
        var n=node(h,RouteKind.TREE,new BlockPos(3,2,2),id);
        var a=node(h,RouteKind.LOOM,new BlockPos(1,2,2),id);
        var link=a.getBlockPos().east();
        l.setBlock(link,RouteContent.VINE_RAIL.get().defaultBlockState().setValue(VineRail.FACING,Direction.EAST),3);
        var rail=(VineRail.Cargo)l.getBlockEntity(link);rail.owner=id;
        var cloth=new ItemStack(RouteContent.item("mist_cloth"),8);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(RouteContent.item("root_port")));
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND,cloth.copy());
        TreeLedger.use(p,n,net.minecraft.world.InteractionHand.MAIN_HAND,Direction.WEST);
        h.assertTrue(p.getMainHandItem().isEmpty()&&p.getOffhandItem().getCount()==8,"install without eating sample");
        h.assertTrue(rail.receivable(l,null,cloth)==0,"outage bypass");
        l.setBlock(n.getBlockPos().below(),RouteContent.SOIL.get().defaultBlockState(),3);
        l.setBlock(n.getBlockPos().below().east(),Blocks.WATER.defaultBlockState(),3);
        for(int i=0;i<30;i++){n.mana=2;TreeLedger.grow(n);}
        n.mana=6;
        var ledger=TreeLedger.get(l);
        var tree=ledger.trees.get(n.getPersistentData().getUUID("TreeId"));
        var inv=tree.page(0,ledger);
        for(int i=0;i<54;i++)inv.setItem(i,cloth.copyWithCount(64));
        h.assertTrue(rail.receivable(l,null,cloth)==0,"full warehouse");
        inv.setItem(0,cloth.copyWithCount(62));
        h.assertTrue(rail.receivable(l,null,cloth)==2&&inv.getItem(0).getCount()==62,"simulate partial capacity");
        h.assertTrue(RootPort.transfer(l,n,java.util.UUID.randomUUID(),cloth,true)==0&&rail.receivable(l,null,new ItemStack(Items.DIRT))==0,"foreign or wrong cargo");
        a.inventory.setItem(4,cloth);
        h.runAfterDelay(19,()->{
            h.assertTrue(inv.getItem(0).getCount()==64&&rail.stack.isEmpty()&&a.inventory.getItem(4).getCount()==6,"partial vine delivery");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void motherCase(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var main=net.minecraft.world.InteractionHand.MAIN_HAND;
        var off=net.minecraft.world.InteractionHand.OFF_HAND;
        var box=new ItemStack(RouteContent.item("mother_case"));
        var parent=new ItemStack(RouteContent.item("thorn_tyrant_vine"));
        var id=java.util.UUID.randomUUID();
        parent.getOrCreateTag().putUUID("RootedOwner",p.getUUID());
        parent.getOrCreateTag().putUUID("PlantID",id);
        parent.getOrCreateTag().putInt("PlantMana",2);
        p.setItemInHand(main,box);p.setItemInHand(off,parent);
        box.use(h.getLevel(),p,main);
        h.assertTrue(p.getOffhandItem().isEmpty(),"parent not moved to case");
        var dish=new ItemStack(RouteContent.item("vine_culture"));
        dish.getOrCreateTag().putInt("Sprout",1);
        p.tickCount=20;
        dish.inventoryTick(h.getLevel(),p,1,false);
        h.assertTrue(dish.getTag().getInt("Sprout")==2,"dish failed to draw from case");
        var restored=ItemStack.of(box.save(new net.minecraft.nbt.CompoundTag()));
        p.setItemInHand(main,ItemStack.EMPTY);
        var other=AdventureGameTests.player(h);
        other.setItemInHand(main,restored);other.setShiftKeyDown(true);
        restored.use(h.getLevel(),other,main);
        h.assertTrue(other.getOffhandItem().isEmpty()&&com.tnc.tnc.arcana.MotherCase.source(other)==null,"foreign parent unlocked");
        other.setItemInHand(main,ItemStack.EMPTY);p.setItemInHand(main,restored);p.setShiftKeyDown(true);
        restored.use(h.getLevel(),p,main);
        var returned=p.getOffhandItem().getTag();
        h.assertTrue(returned!=null&&returned.getUUID("PlantID").equals(id)&&returned.getInt("PlantMana")==1,"lost lineage or incorrect charge");
        h.assertTrue(com.tnc.tnc.arcana.MotherCase.source(p)==null,"case retained source");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void starRelease(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var n=node(h,RouteKind.DIGEST,new BlockPos(2,2,2),p.getUUID());
        var inv=p.getInventory().items;
        inv.set(0,new ItemStack(Items.NETHER_STAR));
        for(String key:"resonance_gel mist_cloth radiant_gold foldleaf_film".split(" "))
            p.getInventory().add(new ItemStack(RouteContent.item(key)));
        h.assertTrue(!RelicChamber.commit(p,n,0),"incomplete payment");
        p.getInventory().add(new ItemStack(RouteContent.item("radiant_gold")));
        h.assertTrue(RelicChamber.commit(p,n,0)&&!RelicChamber.commit(p,n,1200),"must keep final star");
        inv.set(0,new ItemStack(Items.NETHER_STAR,3));
        h.assertTrue(RelicChamber.commit(p,n,1200)&&!RelicChamber.commit(p,n,300),"pending release");
        n.mana=1999;
        RelicChamber.release(n);
        h.assertTrue(n.mana==1999&&RelicChamber.seconds(n)==150,"must not waste overflow");
        n.mana=0;
        for(int i=0;i<150;i++)RelicChamber.release(n);
        h.assertTrue(n.mana==1200&&RelicChamber.quote(p)==300&&RelicChamber.commit(p,n,300),"first star payout");
        for(int i=0;i<150;i++)RelicChamber.release(n);
        h.assertTrue(n.mana==1500&&inv.get(0).getCount()==1,"second star payout");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void digestionGrace(GameTestHelper h){
        var p=AdventureGameTests.player(h);
        var n=node(h,RouteKind.DIGEST,new BlockPos(2,2,2),p.getUUID());
        var m=new RouteMenu(3,p.getInventory(),n);
        h.assertTrue(m.slots.size()==46&&!m.getSlot(0).mayPlace(new ItemStack(Items.NETHER_STAR)),"nine protected inputs");
        var named=new ItemStack(Items.BONE);
        named.setHoverName(net.minecraft.network.chat.Component.literal("keep"));
        n.inventory.setItem(0,named);
        n.inventory.setItem(9,new ItemStack(Items.BONE,4));
        RootWorks.digestAt(n,0);
        RootWorks.digestAt(n,199);
        h.assertTrue(n.mana==0,"premature digestion");
        n.inventory.setItem(9,new ItemStack(Items.BONE,4));
        RootWorks.digestAt(n,200);
        RootWorks.digestAt(n,399);
        h.assertTrue(n.mana==0,"replacement inherited timer");
        RootWorks.digestAt(n,400);
        h.assertTrue(n.mana==8&&n.inventory.getItem(9).getCount()==2&&n.inventory.getItem(0)==named,"protected name or rate");
        var tag=n.saveWithoutMetadata();
        n.load(tag);
        RootWorks.digestAt(n,900);
        h.assertTrue(n.mana==8&&n.inventory.getItem(9).getCount()==2,"reload must preserve queue");
        n.inventory.removeItemNoUpdate(9);
        RootWorks.digestAt(n,1200);
        h.assertTrue(n.mana==8,"cancelled stack paid");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void firstForge(GameTestHelper h){
        var p=AdventureGameTests.player(h);var l=h.getLevel();
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        var saw=node(h,RouteKind.SAWMILL,new BlockPos(2,2,2),p.getUUID());
        var all=com.tnc.tnc.adventure.ElementWands.ALL.stream().filter(w->w.tier()==1).toList();
        h.assertTrue(all.size()==7&&all.stream().allMatch(w->w.materials().equals(com.tnc.tnc.adventure.ElementWands.APPRENTICE)&&w.materials().size()==4),"all seven starter designs");
        var wax=node(h,RouteKind.WAX,new BlockPos(3,2,2),p.getUUID());
        for(String key:java.util.List.of("hand_mill","dew_broom","spring_idol","trial_chime","wax_press","night_ward","mana_crock","blood_font","heat_rack"))
            h.assertTrue(l.getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","hearth/"+key)).isPresent(),"missing "+key);
        p.setItemInHand(hand,new ItemStack(RouteContent.item("cloudy_flask")));
        p.getMainHandItem().getOrCreateTag().putInt("Cloudy",12);
        Hearth.use(p,wax,hand);
        h.assertTrue(wax.mana==0,"dirty power blocked");
        Hearth.use(p,saw,hand);
        h.assertTrue(saw.mana==12&&p.getMainHandItem().is(Items.GLASS_BOTTLE),"bottle conservation");
        saw.inventory.setItem(0,new ItemStack(RouteContent.item("arcwood_blank")));
        for(int i=0;i<4;i++)RouteWork.tick(l,saw);
        h.assertTrue(saw.mana==0&&saw.inventory.getItem(0).isEmpty(),"saw completes");
        h.assertTrue(Hearth.yieldOf(new ItemStack(Items.ROTTEN_FLESH))==4&&Hearth.yieldOf(new ItemStack(Items.DIAMOND))==0,"mill whitelist");
        h.succeed();
    }
    private static class TreeCheck {
        static void deposit(GameTestHelper h,AbstractContainerMenu local,net.minecraft.server.level.ServerPlayer p){
            var store=((appeng.menu.me.common.MEStorageMenu)local).getHost().getInventory();
            var key=appeng.api.stacks.AEItemKey.of(Items.DIAMOND);
            var source=appeng.api.networking.security.IActionSource.ofPlayer(p);
            h.assertTrue(store.insert(key,17,appeng.api.config.Actionable.MODULATE,source)==17,"direct deposit");
        }
        static void withdraw(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,RouteNodeEntity n){
            var store=((appeng.menu.me.common.MEStorageMenu)p.containerMenu).getHost().getInventory();
            var key=appeng.api.stacks.AEItemKey.of(Items.DIAMOND);
            var source=appeng.api.networking.security.IActionSource.ofPlayer(p);
            var act=appeng.api.config.Actionable.MODULATE;
            h.assertTrue(store.extract(key,3,act,source)==3,"leaf shares inventory");
            n.mana=0;TreeLedger.grow(n);
            h.assertTrue(store.extract(key,14,act,source)==0&&store.insert(key,1,act,source)==0,"outage");
            n.mana=8;TreeLedger.grow(n);
            h.assertTrue(store.extract(key,99,act,source)==14,"resume");
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            h.assertTrue(store.insert(key,1,act,source)==0,"leaf removed");
        }
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void pulsePressCycle(GameTestHelper h){
        var l=h.getLevel();var owner=AdventureGameTests.player(h).getUUID();
        var press=node(h,RouteKind.PULSE_PRESS,new BlockPos(2,2,2),owner);
        for(var dir:net.minecraft.core.Direction.values()){
            var at=press.getBlockPos().relative(dir);
            l.setBlockAndUpdate(at,RouteContent.NODES.get(RouteKind.WIRE.id).get().defaultBlockState());
            h.assertTrue(RouteConnections.compatible(l,at,press.getBlockPos())==(dir.getStepX()!=0||dir.getStepY()<0),"socket "+dir);
            l.removeBlock(at,false);
        }
        var pad=node(h,RouteKind.RESONANCE,new BlockPos(3,2,2),owner);
        var src=node(h,RouteKind.ANIMAL_COLLECTOR,new BlockPos(1,2,2),owner);
        var pool=node(h,RouteKind.POOL,new BlockPos(1,2,3),owner);
        h.assertTrue(press.receive(2400)==1800,"leave space for animal power");
        src.receive(200);
        h.assertTrue(com.tnc.tnc.arcana.ArcanaEnergy.move(src,press,200)==0,"manual collector charge must not count");
        src.extract(200);
        for(int i=0;i<3;i++){
            src.receive(200);PulsePress.mark(src,200);
            com.tnc.tnc.arcana.ArcanaEnergy.move(src,pool,200);
            h.assertTrue(PulsePress.balance(src)==0,"origin cannot duplicate");
        }
        pool.load(pool.saveWithFullMetadata());
        h.assertTrue(PulsePress.balance(pool)==600,"storage persistence");
        com.tnc.tnc.arcana.ArcanaEnergy.move(pool,press,600);
        h.assertTrue(press.mana==2400&&PulsePress.balance(press)==600&&pool.mana==0,"mixed power");
        var inv=press.inventory;
        inv.setItem(0,new ItemStack(RouteContent.item("radiant_gold"),2));
        inv.setItem(1,new ItemStack(RouteContent.item("foldleaf_film")));
        inv.setItem(2,new ItemStack(RouteContent.item("dewgrass_thread"),2));
        PulsePress.tick(l,press);
        h.assertTrue(press.progress==0,"uncalibrated");
        pad.getPersistentData().putBoolean("PulseCalibrated",true);
        for(int i=0;i<6;i++)PulsePress.tick(l,press);
        inv.setItem(4,new ItemStack(Items.DIRT));
        PulsePress.tick(l,press);
        h.assertTrue(press.mana==2400&&inv.getItem(0).getCount()==2&&press.progress==6,"blocked output");
        inv.removeItemNoUpdate(4);PulsePress.tick(l,press);
        h.assertTrue(press.mana==0&&PulsePress.balance(press)==0&&inv.getItem(4).is(RouteContent.item("pulse_core"))
            &&inv.getItem(4).getCount()==3&&inv.getItem(2).isEmpty(),"atomic forging");
        h.succeed();
    }

    @GameTest(template="empty",batch="vine_ports")
    public static void rootQuestIcons(GameTestHelper h){
        for(String key:java.util.List.of(
                "minecraft:bucket",
                "minecraft:fern",
                "minecraft:shears",
                "tnc:acid_sac",
                "tnc:amber_varnish",
                "tnc:botanical_mana_filament",
                "tnc:dew_collector",
                "tnc:dewgrass_thread",
                "tnc:digest_pool",
                "tnc:ember_glaze",
                "tnc:flowing_mana_bucket",
                "tnc:frenzy_vine",
                "tnc:guard_nest",
                "tnc:ironwood_winch",
                "tnc:jaw_crusher",
                "tnc:jaw_flower",
                "tnc:jaw_sample",
                "tnc:jaw_winch",
                "tnc:life_tree",
                "tnc:living_alloy",
                "tnc:magic_soil_source",
                "tnc:mana_basin",
                "tnc:mana_bottle",
                "tnc:mana_extractor",
                "tnc:mana_infuser",
                "tnc:mana_meter",
                "tnc:mana_mirror",
                "tnc:mana_pulp_press",
                "tnc:mana_spring",
                "tnc:mana_thread",
                "tnc:mother_case",
                "tnc:mutant_thorn",
                "tnc:ore_dew",
                "tnc:pattern_scroll",
                "tnc:pod_bud",
                "tnc:pure_gold_crystal",
                "tnc:pure_iron_crystal",
                "tnc:reflux_dew",
                "tnc:resonance_gel",
                "tnc:root_port",
                "tnc:root_vat",
                "tnc:rune_vellum",
                "tnc:sap_still",
                "tnc:singing_foil",
                "tnc:thermal_pitcher",
                "tnc:thorn_mortar",
                "tnc:travelling_leaf",
                "tnc:tree_desk",
                "tnc:tree_seal",
                "tnc:verdant_branch",
                "tnc:verdant_vein_seed",
                "tnc:vine_culture",
                "tnc:vine_rail",
                "tnc:warm_slag",
                "tnc:wet_gold_grit",
                "tnc:wet_iron_grit",
                "tnclens:memory_bloom")){
            h.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(
                new net.minecraft.resources.ResourceLocation(key)), "Missing Rootworks icon "+key);
        }
        h.succeed();
    }

    @GameTest(template="empty",batch="vine_ports")
    public static void guardNest(GameTestHelper h){
        var l=h.getLevel();var p=AdventureGameTests.player(h);
        var nest=node(h,RouteKind.NEST,new BlockPos(1,2,2),p.getUUID());
        var pod=node(h,RouteKind.MORTAR,new BlockPos(2,2,2),p.getUUID());
        RouteNetwork.add(l,pod.getBlockPos());
        var z=net.minecraft.world.entity.EntityType.ZOMBIE.create(l);
        z.setPos(net.minecraft.world.phys.Vec3.atBottomCenterOf(pod.getBlockPos().east(5)));
        z.getPersistentData().putUUID("CageOwner",p.getUUID());
        h.assertTrue(!GardenGuard.hostile(l,nest,z)&&!GardenGuard.hostile(l,nest,p),"captives and players protected");
        z.getPersistentData().remove("CageOwner");
        h.assertTrue(GardenGuard.hostile(l,nest,z)&&l.addFreshEntity(z),"wild zombie must qualify");
        var roof=pod.getBlockPos().above();
        l.setBlock(roof,Blocks.STONE.defaultBlockState(),3);
        nest.mana=6;GardenGuard.run(l,nest);
        h.assertTrue(pod.flight==null&&nest.mana==6,"blocked shot spent power");
        l.removeBlock(roof,false);
        GardenGuard.run(l,nest);
        h.assertTrue(pod.flight!=null&&nest.mana==0,"one paid shot");
        float hp=z.getHealth();
        var f=pod.flight;
        pod.flight=new GardenGuard.Flight(f.start(),f.end(),f.target(),l.getGameTime()-12);
        GardenGuard.advance(l,pod);
        h.assertTrue(z.getHealth()<hp&&pod.flight==null,"impact");
        z.discard();
        for(int i=0;i<5;i++){
            var next=node(h,RouteKind.MORTAR,new BlockPos(i+1,2,3),p.getUUID());
            RouteNetwork.add(l,next.getBlockPos());
        }
        h.assertTrue(GardenGuard.linked(l,nest).size()==4,"capacity");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void treeDesk(GameTestHelper h){
        if(!net.minecraftforge.fml.ModList.get().isLoaded("ae2")){h.succeed();return;}
        var p=AdventureGameTests.player(h);var l=h.getLevel();var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        var n=node(h,RouteKind.TREE,new BlockPos(2,2,2),p.getUUID());
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()));
        for(int i=0;i<30;i++){n.mana=8;TreeLedger.grow(n);}
        p.setItemInHand(hand,new ItemStack(RouteContent.item("tree_desk")));
        TreeLedger.use(p,n,hand,Direction.UP);
        TreeLedger.use(p,n,hand,Direction.UP);
        h.assertTrue(p.containerMenu instanceof appeng.menu.me.items.CraftingTermMenu,"direct crafting menu");
        var menu=(appeng.menu.me.items.CraftingTermMenu)p.containerMenu;
        var matrix=menu.getCraftingMatrix();
        matrix.setItemDirect(0,new ItemStack(Items.OAK_LOG));
        menu.slotsChanged(matrix.toContainer());menu.broadcastChanges();
        h.assertTrue(menu.getCurrentRecipe()!=null,"log recipe");
        var ledger=TreeLedger.get(l);
        var restored=TreeLedger.load(ledger.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(restored.desk(p.getUUID()).getItem(0).is(Items.OAK_LOG)&&restored.desk(java.util.UUID.randomUUID()).isEmpty(),"private persistent matrix");
        var host=(TreeME)menu.getHost();
        n.mana=0;TreeLedger.grow(n);
        h.assertTrue(host.resolve()==null,"desk outage");
        p.closeContainer();h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void directTree(GameTestHelper h){
        if(!net.minecraftforge.fml.ModList.get().isLoaded("ae2")){h.succeed();return;}
        var p=AdventureGameTests.player(h);
        var n=node(h,RouteKind.TREE,new BlockPos(2,2,2),p.getUUID());
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()));
        for(int i=0;i<30;i++){n.mana=8;TreeLedger.grow(n);}
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        TreeLedger.use(p,n,hand,Direction.UP);
        var local=p.containerMenu;
        h.assertTrue(local!=p.inventoryMenu,"tree opens without bus");
        local.broadcastChanges();
        TreeCheck.deposit(h,local,p);
        p.closeContainer();
        p.setItemInHand(hand,new ItemStack(RouteContent.item("travelling_leaf")));
        TreeLedger.use(p,n,hand,Direction.UP);
        p.setPos(p.position().add(32,0,0));
        p.setServerLevel(p.server.getLevel(net.minecraft.world.level.Level.NETHER));
        p.getMainHandItem().use(p.serverLevel(),p,hand);
        h.assertTrue(p.containerMenu!=p.inventoryMenu&&p.containerMenu.getType()==local.getType(),"leaf opens same terminal");
        p.containerMenu.broadcastChanges();
        TreeCheck.withdraw(h,p,n);
        p.closeContainer();h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void rootsClearance(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var l=h.getLevel();
        for(var k:java.util.List.of(RouteKind.JAW,RouteKind.PITCHER,RouteKind.BLEND,RouteKind.STILL,RouteKind.DIGEST,RouteKind.SPRING,RouteKind.TREE)){
            var n=node(h,k,new BlockPos(2,2,2),owner);
            for(var d:Direction.values())for(var t:java.util.List.of(RouteKind.WIRE,RouteKind.GOLD_WIRE,RouteKind.CRYSTAL_WIRE)){
                var wire=node(h,t,new BlockPos(2,2,2).relative(d),owner);
                boolean blocked=d==Direction.UP&&(k==RouteKind.JAW||k==RouteKind.PITCHER||k==RouteKind.DIGEST||k==RouteKind.SPRING);
                h.assertTrue(RouteConnections.connects(l,n.getBlockPos(),wire.getBlockPos())!=blocked&&RouteConnections.connects(l,wire.getBlockPos(),n.getBlockPos())!=blocked,"wire clearance "+k+d+t);
                l.removeBlock(wire.getBlockPos(),false);
            }
            l.removeBlock(n.getBlockPos(),false);
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void treeArchive(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();var l=h.getLevel();
        var n=node(h,RouteKind.TREE,new BlockPos(2,2,2),id);
        for(int rate:new int[]{2,8,32,128}){
            for(int i=0;i<30;i++){n.mana=rate;TreeLedger.grow(n);}
            h.assertTrue(TreeLedger.pages(n)==rate/2&&TreeLedger.active(n)&&n.mana==0,"power tier "+rate);
        }
        var ledger=new TreeLedger();
        var tree=new TreeLedger.Tree(java.util.UUID.randomUUID(),id,TreeLedger.level(l),n.getBlockPos());
        ledger.trees.put(tree.id,tree);
        var stack=new ItemStack(Items.DIAMOND,7);stack.getOrCreateTag().putString("mark","moon");
        tree.page(63,ledger).setItem(53,stack);
        n.mana=2;TreeLedger.grow(n);TreeLedger.grow(n);
        h.assertTrue(!TreeLedger.active(n)&&TreeLedger.pages(n)==1,"lost power and downgrade");
        var reload=TreeLedger.load(ledger.save(new net.minecraft.nbt.CompoundTag()));
        var test=reload.trees.get(tree.id);
        var iron=new ItemStack(Items.IRON_INGOT);
        h.assertTrue(TreeTransfer.move(test,reload,1,iron,Long.MAX_VALUE,false,true)==3456&&!test.pages.containsKey(0),"simulate");
        h.assertTrue(TreeTransfer.move(test,reload,1,iron,3500,true,true)==3456,"bounded insert");
        h.assertTrue(TreeTransfer.move(test,reload,1,iron,4000,true,false)==3456,"extract");
        h.assertTrue(TreeTransfer.move(test,reload,1,iron,1,true,false)==0,"second terminal");
        h.assertTrue(TreeTransfer.move(test,reload,1,new ItemStack(Items.DIAMOND),7,false,false)==0,"NBT");
        h.assertTrue(TreeTransfer.move(test,reload,1,stack,7,false,false)==7,"overflow");
        var saved=reload.trees.get(tree.id).page(63,reload).getItem(53);
        h.assertTrue(ItemStack.matches(saved,stack),"last slot must survive and retain metadata");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=80) public static void roundRobinValveFeedsBothConsumers(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var source=node(h,RouteKind.POOL,new BlockPos(1,2,1),owner);source.mana=16;
        var valve=node(h,RouteKind.VALVE,new BlockPos(2,2,1),owner);valve.priority=2;
        var wire=node(h,RouteKind.WIRE,new BlockPos(3,2,1),owner);
        var lamp=node(h,RouteKind.LAMP,new BlockPos(4,2,1),owner);var machine=node(h,RouteKind.SAWMILL,new BlockPos(2,2,2),owner);
        for(var n:java.util.List.of(source,valve,wire,lamp,machine))RouteNetwork.add(h.getLevel(),n.getBlockPos());
        RouteNetwork.tickNetwork(h.getLevel());RouteNetwork.tickNetwork(h.getLevel());
        h.assertTrue(source.mana>=8,"repeated same-second settlement must share the same eight-mana source budget");
        h.runAfterDelay(21,()->RouteNetwork.tickNetwork(h.getLevel()));
        h.runAfterDelay(41,()->{h.assertTrue(lamp.mana>0&&machine.mana>0,"round-robin balances source="+source.mana+", lamp="+lamp.mana+", machine="+machine.mana+", registered="+RouteNetwork.positions(h.getLevel()).contains(source.getBlockPos()));h.succeed();});
    }

    @GameTest(template="empty",timeoutTicks=100) public static void heldCaptureAndCopiedCageReleaseOnlyOnce(GameTestHelper h){var p=AdventureGameTests.player(h);p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.moveTo(h.absolutePos(new BlockPos(2,2,2)),0,0);var a=PastureRegistry.TYPES.get("starfelt_hare").create(h.getLevel());a.setNoAi(true);a.setNoGravity(true);a.moveTo(h.absolutePos(new BlockPos(3,2,2)),0,0);h.getLevel().addFreshEntity(a);var cage=new ItemStack(RouteContent.item("pasture_cage"));p.getInventory().setItem(0,cage);p.getInventory().selected=0;var item=(PastureCageItem)cage.getItem();h.assertTrue(item.capture(p,cage,a).consumesAction(),"capture starts with correct cage");h.runAfterDelay(61,()->{item.onUseTick(h.getLevel(),p,cage,139);h.assertTrue(a.isRemoved()&&cage.hasTag()&&cage.getTag().hasUUID("Ticket"),"held capture seals actual animal after three seconds");var copy=cage.copy();var target=h.absolutePos(new BlockPos(4,1,4));h.getLevel().setBlock(target,Blocks.STONE.defaultBlockState(),3);var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(target),Direction.UP,target,false);var context=new net.minecraft.world.item.context.UseOnContext(p,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(item.useOn(context).consumesAction(),"first release succeeds");p.getInventory().setItem(0,copy);h.assertTrue(!item.useOn(context).consumesAction(),"copied cage cannot release same ticket again");h.succeed();});}
    @GameTest(template="empty",timeoutTicks=40) public static void storageReserveIsRetained(GameTestHelper h){var owner=AdventureGameTests.player(h).getUUID();var source=node(h,RouteKind.POOL,new BlockPos(1,2,1),owner);var sink=node(h,RouteKind.SAWMILL,new BlockPos(2,2,1),owner);source.mana=254;source.reserve=250;RouteNetwork.add(h.getLevel(),source.getBlockPos());RouteNetwork.add(h.getLevel(),sink.getBlockPos());RouteNetwork.tickNetwork(h.getLevel());h.assertTrue(source.mana==250&&sink.mana==4,"only surplus over the retained quota is distributed");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void buildingRulerPlacesFiveUsingRealMaterials(GameTestHelper h){var p=AdventureGameTests.player(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var anchor=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(anchor,Blocks.STONE.defaultBlockState(),3);p.moveTo(anchor.getX()+.5,anchor.getY()+2,anchor.getZ()+.5,0,0);var ruler=new ItemStack(RouteContent.item("mana_building_ruler"));p.getInventory().setItem(0,ruler);p.getInventory().setItem(1,new ItemStack(Items.STONE,5));p.getInventory().selected=0;RouteChargeLedger.get(h.getLevel()).deposit(ruler,600,30);var context=new net.minecraft.world.item.context.UseOnContext(p,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(anchor),Direction.UP,anchor,false));((RouteAccessory)ruler.getItem()).useOn(context);int placed=0;for(int i=0;i<5;i++)if(h.getLevel().getBlockState(anchor.above().relative(p.getDirection(),i)).is(Blocks.STONE))placed++;h.assertTrue(placed==5&&p.getInventory().getItem(1).isEmpty()&&RouteChargeLedger.get(h.getLevel()).amount(ruler)==15,"five blocks, five actual materials, fifteen mana");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void filledBottleMovesToOutputWithoutCopying(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.INFUSER,new BlockPos(2,2,2),p.getUUID());var bottle=new ItemStack(PastureRegistry.item("mana_bottle"));PastureBottleLedger.get(h.getLevel()).deposit(bottle,100,92);n.inventory.setItem(0,bottle);n.mana=30;RouteNodeEntity.operate(h.getLevel(),n);var output=n.inventory.getItem(4);h.assertTrue(n.mana==22&&n.inventory.getItem(0).isEmpty()&&PastureBottleLedger.get(h.getLevel()).amount(output)==100,"refilling transfers the same identity and eight actual mana");h.assertTrue(PastureBottleLedger.get(h.getLevel()).withdraw(output,100)==100&&PastureBottleLedger.get(h.getLevel()).withdraw(output.copy(),100)==0,"copy cannot spend a full bottle twice");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void incubatorUsesOwnedRealEggAndFractionalMana(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.INCUBATOR,new BlockPos(2,2,2),p.getUUID());var egg=new ItemStack(RouteContent.item("fertile_pasture_egg"));egg.getOrCreateTag().putUUID("EggOwner",p.getUUID());egg.getOrCreateTag().putString("Species","mirrorwing_moth");n.inventory.setItem(0,egg);n.mana=10;for(int i=0;i<20;i++)RouteNodeEntity.operate(h.getLevel(),n);h.assertTrue(n.mana==7&&egg.getTag().getInt("Incubation")==500,"twenty seconds use three mana and advance twenty-five ticks each");h.assertTrue(egg.getCount()==1,"partial incubation never creates or consumes an egg");egg.getOrCreateTag().putUUID("EggOwner",java.util.UUID.randomUUID());RouteNodeEntity.operate(h.getLevel(),n);h.assertTrue(n.mana==7&&egg.getTag().getInt("Incubation")==500,"foreign egg cannot be processed");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void chargerDoesNotChargeGunModule(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.CHARGER,new BlockPos(2,2,2),p.getUUID());var gun=new ItemStack(RouteContent.item("mech_spellgun"));n.inventory.setItem(0,gun);n.mana=50;RouteNodeEntity.operate(h.getLevel(),n);h.assertTrue(n.mana==50&&RouteChargeLedger.get(h.getLevel()).amount(gun)==0,"module runs on worn mech rather than a useless hidden battery");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void netherWoodSawingProducesOnlyPlanks(GameTestHelper h){
        var n=node(h,RouteKind.SAWMILL,new BlockPos(2,2,2),AdventureGameTests.player(h).getUUID());n.mana=96;
        var inputs=java.util.List.of(Items.CRIMSON_STEM,Items.CRIMSON_HYPHAE,Items.STRIPPED_CRIMSON_STEM,Items.STRIPPED_CRIMSON_HYPHAE,Items.WARPED_STEM,Items.WARPED_HYPHAE,Items.STRIPPED_WARPED_STEM,Items.STRIPPED_WARPED_HYPHAE);
        for(int i=0;i<inputs.size();i++){
            n.inventory.setItem(0,new ItemStack(inputs.get(i)));n.inventory.setItem(4,ItemStack.EMPTY);
            for(int second=0;second<4;second++)RouteWork.tick(h.getLevel(),n);
            var output=n.inventory.getItem(4);var expected=i<4?Items.CRIMSON_PLANKS:Items.WARPED_PLANKS;
            h.assertTrue(n.inventory.getItem(0).isEmpty()&&output.is(expected)&&output.getCount()==6&&n.mana==96-(i+1)*12,"Nether wood variant "+i+" must consume one log and twelve mana to produce six actual planks");
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100) public static void manaActuallyFlowsAcrossFloorAndDown(GameTestHelper h){
        var at=h.absolutePos(new BlockPos(3,3,3));
        for(var p:BlockPos.betweenClosed(at.offset(-3,-1,-3),at.offset(3,-1,3)))h.getLevel().setBlock(p,Blocks.STONE.defaultBlockState(),3);
        h.getLevel().setBlock(at.east(2).below(),Blocks.AIR.defaultBlockState(),3);
        h.getLevel().setBlock(at,RouteContent.MANA_LIQUID.get().defaultBlockState(),3);
        h.runAfterDelay(60,()->{h.assertTrue(h.getLevel().getFluidState(at.east()).getFluidType()==RouteContent.MANA_TYPE.get(),"mana must flow horizontally, not remain a single source");h.assertTrue(h.getLevel().getFluidState(at.east(2).below()).getFluidType()==RouteContent.MANA_TYPE.get(),"mana must fall through a lower opening");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=40) public static void existingMagicPlantsSurviveNewSoil(GameTestHelper h){
        var p=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(p.below(),RouteContent.SOIL.get().defaultBlockState(),3);
        for(var block:com.tnc.tnc.life.botanical.BotanicalContent.BLOCKS.values())h.assertTrue(block.defaultBlockState().canSurvive(h.getLevel(),p),"all existing cultivated botanical species must accept magic soil: "+block);
        var vein=com.tnc.tnc.life.ecology.EcologyContent.VERDANT;
        h.assertTrue(vein.defaultBlockState().canSurvive(h.getLevel(),p),"verdant vein must accept magic soil");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100,batch="route_owned_fluid") public static void manaFlowsWithinOwnedGardenButStopsAtBorder(GameTestHelper h){
        var level=h.getLevel();var plot=com.tnc.tnc.home.PlotCatalog.ALL.stream().filter(p->p.kind()==com.tnc.tnc.home.PlotCatalog.Kind.FIELD).findFirst().orElseThrow();
        var housing=com.tnc.tnc.adventure.AdventureSavedData.get(level.getServer()).housing;boolean existed=housing.contains(plot.id());var before=housing.getCompound(plot.id()).copy();var record=before.copy();housing.put(plot.id(),record);
        var at=h.absolutePos(new BlockPos(3,40,3));var owner=java.util.UUID.randomUUID();
        var local=new BlockPos(plot.max().getX()-1,plot.min().getY()+1,plot.min().getZ()+3);
        record.putUUID("Owner",owner);record.putLong("Origin",at.subtract(local).asLong());record.remove("Preparing");
        // This elevated fixture lies outside the tiny template. Clear old falling gravel
        // and cap it; its global housing record must not race other default-batch tests.
        for(var p:BlockPos.betweenClosed(at.offset(-3,-1,-3),at.offset(4,-1,3))){level.getChunkAt(p);level.setBlock(p,Blocks.STONE.defaultBlockState(),3);for(int y=1;y<=4;y++)level.setBlock(p.above(y),Blocks.AIR.defaultBlockState(),3);level.setBlock(p.above(5),Blocks.GLASS.defaultBlockState(),3);}
        // The test platform may be below a natural aquifer. Seal the sides too:
        // external vanilla water must not be mistaken for escaping mana.
        for(int x=-3;x<=4;x++)for(int z=-3;z<=3;z++)if(x==-3||x==4||Math.abs(z)==3)
            for(int y=0;y<4;y++)level.setBlock(at.offset(x,y,z),Blocks.GLASS.defaultBlockState(),3);
        level.setBlock(at,RouteContent.MANA_LIQUID.get().defaultBlockState(),3);
        h.assertTrue(com.tnc.tnc.home.HousingService.ownedAt(level,at.east())!=null,"fixture must attach ownership record");
        h.runAfterDelay(60,()->{try{
            h.assertTrue(level.getFluidState(at.east()).getFluidType()==RouteContent.MANA_TYPE.get(),"purchased farm must permit internal flow; source="+level.getBlockState(at)+", east="+level.getBlockState(at.east())+", ticking="+level.isPositionEntityTicking(at)+", mixinAllows="+ManaFluid.allowedInOwnedGarden(level,at.east(),Direction.EAST,level.getFluidState(at)));
            h.assertTrue(level.getFluidState(at.east(2)).isEmpty(),"mana must stop at the property boundary; outside="+level.getBlockState(at.east(2))+", type="+level.getFluidState(at.east(2)).getFluidType());h.succeed();
        }finally{if(existed)housing.put(plot.id(),before);else housing.remove(plot.id());}});
    }
    @GameTest(template="empty",timeoutTicks=40) public static void growthDustMaturesButDoesNotCreateMana(GameTestHelper h){
        var p=AdventureGameTests.player(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var at=h.absolutePos(new BlockPos(3,2,3));
        h.getLevel().setBlock(at.below(),RouteContent.SOIL.get().defaultBlockState(),3);h.getLevel().setBlock(at.east().below(),RouteContent.MANA_LIQUID.get().defaultBlockState(),3);
        h.getLevel().setBlock(at,RouteContent.PLANTS.get("dream_compost").get().defaultBlockState(),3);
        var plant=(RoutePlantEntity)h.getLevel().getBlockEntity(at);plant.owner=p.getUUID();
        var dust=new ItemStack(RouteContent.item("beast_bone_meal"),4);p.getInventory().setItem(0,dust);p.getInventory().selected=0;
        var context=new net.minecraft.world.item.context.UseOnContext(p,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at),Direction.UP,at,false));
        var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at),Direction.UP,at,false);for(int i=0;i<3;i++)h.assertTrue(p.gameMode.useItemOn(p,h.getLevel(),dust,net.minecraft.world.InteractionHand.MAIN_HAND,hit).consumesAction(),"normal right click reaches the growth item before the plant status UI");
        h.assertTrue(plant.growth==18000&&plant.mana==0&&dust.getCount()==1,"three doses mature the root without creating stored energy");
        p.gameMode.useItemOn(p,h.getLevel(),dust,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(dust.getCount()==1,"already mature plants do not consume growth dust");
        h.getLevel().setBlock(at,com.tnc.tnc.life.botanical.BotanicalContent.BLOCKS.get("dawn_disk").defaultBlockState(),3);
        var dawn=(com.tnc.tnc.life.botanical.BotanicalPlantEntity)h.getLevel().getBlockEntity(at);dawn.owner=p.getUUID();dust.setCount(4);
        for(int i=0;i<3;i++)p.gameMode.useItemOn(p,h.getLevel(),dust,net.minecraft.world.InteractionHand.MAIN_HAND,hit);
        h.assertTrue(dawn.growth==dawn.species().firstTicks&&!dawn.ready,"growth dust must not fabricate dawn, sprite or sleep event flags");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40) public static void wildSpecimensKeepSupportedProperties(GameTestHelper h){RouteWildSpecimensGameTests.everySpecialSpecimenUsesItsOwnSupportedStateProperties(h);}
    @GameTest(template="empty",timeoutTicks=40) public static void wildSkyVinePlacesWithoutCrash(GameTestHelper h){RouteWildSpecimensGameTests.actualSkyVineGenerationOnDirtDoesNotCrashTheServerTick(h);}

    @GameTest(template="empty",timeoutTicks=40) public static void crystalFiberRejectsThirdBranch(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var a=node(h,RouteKind.POOL,new BlockPos(1,2,2),owner);a.mana=100;
        var fiber=node(h,RouteKind.WIRE,new BlockPos(2,2,2),owner);var b=node(h,RouteKind.SAWMILL,new BlockPos(3,2,2),owner);
        var branch=node(h,RouteKind.LAMP,new BlockPos(2,2,3),owner);for(var n:java.util.List.of(a,fiber,b,branch))RouteNetwork.add(h.getLevel(),n.getBlockPos());
        RouteNetwork.tickNetwork(h.getLevel());h.assertTrue(b.mana>0&&branch.mana==0,"third socket must not be visible OR secretly conduct mana");
        var state=h.getLevel().getBlockState(fiber.getBlockPos());h.assertTrue(RouteWireBlock.ARMS.values().stream().filter(state::getValue).count()==2,"fiber has exactly two endpoints");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40) public static void crystalFiberTurnsAndClimbsIntoMachine(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var a=node(h,RouteKind.POOL,new BlockPos(1,2,1),owner);a.mana=100;
        var x=node(h,RouteKind.WIRE,new BlockPos(2,2,1),owner);var y=node(h,RouteKind.WIRE,new BlockPos(2,3,1),owner);var sink=node(h,RouteKind.SAWMILL,new BlockPos(2,3,2),owner);
        for(var n:java.util.List.of(a,x,y,sink))RouteNetwork.add(h.getLevel(),n.getBlockPos());RouteNetwork.tickNetwork(h.getLevel());
        h.assertTrue(sink.mana>0&&a.mana+sink.mana==100,"vertical and corner route reaches the machine and conserves mana");
        h.assertTrue(RouteConnections.connects(h.getLevel(),x.getBlockPos(),y.getBlockPos())&&RouteConnections.connects(h.getLevel(),y.getBlockPos(),x.getBlockPos()),"both ends agree on the vertical link");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=40) public static void crystalFiberReconnectsAfterEndpointRemoved(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var a=node(h,RouteKind.POOL,new BlockPos(1,2,2),owner);var wire=node(h,RouteKind.WIRE,new BlockPos(2,2,2),owner);var old=node(h,RouteKind.SAWMILL,new BlockPos(3,2,2),owner);var replacement=node(h,RouteKind.LAMP,new BlockPos(2,2,3),owner);
        h.getLevel().setBlock(old.getBlockPos(),Blocks.AIR.defaultBlockState(),3);a.mana=50;for(var n:java.util.List.of(a,wire,replacement))RouteNetwork.add(h.getLevel(),n.getBlockPos());RouteNetwork.tickNetwork(h.getLevel());h.assertTrue(replacement.mana>0,"freed second endpoint reconnects to a nearby replacement");h.succeed();
    }

    private static RouteNodeEntity node(GameTestHelper h,RouteKind kind,BlockPos local,java.util.UUID owner){var p=h.absolutePos(local);h.getLevel().setBlock(p,RouteContent.NODES.get(kind.id).get().defaultBlockState(),3);var n=(RouteNodeEntity)h.getLevel().getBlockEntity(p);n.owner=owner;if(n.getBlockState().getBlock() instanceof RouteWireBlock w)w.refresh(h.getLevel(),p);for(var d:Direction.values())if(h.getLevel().getBlockState(p.relative(d)).getBlock() instanceof RouteWireBlock w)w.refresh(h.getLevel(),p.relative(d));return n;}
    private static ItemStack full(GameTestHelper h){var b=new ItemStack(PastureRegistry.item("mana_bottle"));PastureBottleLedger.get(h.getLevel()).deposit(b,100,100);return b;}
    private static CraftingMenu crafting(GameTestHelper h,net.minecraft.server.level.ServerPlayer p,ItemStack b){var menu=new CraftingMenu(1,p.getInventory(),ContainerLevelAccess.create(h.getLevel(),h.absolutePos(new BlockPos(2,1,2))));for(int i=1;i<=9;i++)menu.getSlot(i).set(i==5?b:new ItemStack(Items.DIRT,2));p.containerMenu=menu;menu.slotsChanged(menu.getSlot(1).container);return menu;}
    @GameTest(template="empty",timeoutTicks=40) public static void normalTakeDebitsAndReturnsBottle(GameTestHelper h){var p=AdventureGameTests.player(h);var bottle=full(h);var menu=crafting(h,p,bottle);h.assertTrue(menu.getSlot(0).hasItem(),"full bottle produces soil source");menu.clicked(0,0,ClickType.PICKUP,p);h.assertTrue(menu.getCarried().is(RouteContent.SOIL_SOURCE.get().asItem()),"pickup gets actual source");h.assertTrue(PastureBottleLedger.get(h.getLevel()).amount(bottle)==0,"one real 100M debit");h.assertTrue(menu.getSlot(5).getItem().getItem() instanceof ManaBottleItem,"empty bottle remains");h.assertTrue(menu.getSlot(0).getItem().isEmpty(),"stale recipe disappears");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void shiftTakeCannotCraftTwice(GameTestHelper h){var p=AdventureGameTests.player(h);var bottle=full(h);var menu=crafting(h,p,bottle);menu.clicked(0,0,ClickType.QUICK_MOVE,p);h.assertTrue(PastureBottleLedger.get(h.getLevel()).amount(bottle)==0,"shift debits even after result count becomes zero");int count=0;for(var s:p.getInventory().items)if(s.is(RouteContent.SOIL_SOURCE.get().asItem()))count+=s.getCount();h.assertTrue(count==1,"stacked dirt cannot create another source from empty bottle");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void clonedBottlesCannotMerge(GameTestHelper h){var p=AdventureGameTests.player(h);var menu=new CraftingMenu(1,p.getInventory(),ContainerLevelAccess.create(h.getLevel(),h.absolutePos(new BlockPos(2,1,2))));var bottle=full(h);for(int i=1;i<=4;i++)menu.getSlot(i).set(bottle.copy());menu.getSlot(5).set(new ItemStack(Items.BUCKET));menu.slotsChanged(menu.getSlot(1).container);h.assertTrue(menu.getSlot(0).getItem().isEmpty(),"one ledger copied four times is not 400 mana");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void chargerConservesMana(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.CHARGER,new BlockPos(2,2,2),p.getUUID());var s=new ItemStack(RouteContent.item("dew_ward_charm"));n.inventory.setItem(0,s);n.mana=50;RouteNodeEntity.operate(h.getLevel(),n);h.assertTrue(n.mana==34&&RouteChargeLedger.get(h.getLevel()).amount(s)==16,"16 in equals 16 out");RouteChargeLedger.get(h.getLevel()).deposit(s,300,300);RouteNodeEntity.operate(h.getLevel(),n);h.assertTrue(n.mana==34,"full accessory does not consume energy");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void harvestPreservesSeparateDrops(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.HARVESTER,new BlockPos(2,2,2),p.getUUID());var result=RouteWork.simulateOutputs(n,java.util.List.of(new ItemStack(Items.WHEAT,2),new ItemStack(Items.WHEAT_SEEDS,3)));h.assertTrue(result!=null&&result[0].is(Items.WHEAT)&&result[1].is(Items.WHEAT_SEEDS),"distinct seeds remain distinct seeds");n.inventory.setItem(4,new ItemStack(Items.WHEAT,64));n.inventory.setItem(5,new ItemStack(Items.WHEAT_SEEDS,64));h.assertTrue(RouteWork.simulateOutputs(n,java.util.List.of(new ItemStack(Items.WHEAT)))==null,"full outputs reject before charging");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void sourceConvertsDirtOnly(GameTestHelper h){var p=AdventureGameTests.player(h);var at=h.absolutePos(new BlockPos(3,2,3));h.getLevel().setBlock(at,RouteContent.SOIL_SOURCE.get().defaultBlockState(),3);h.getLevel().setBlock(at.east(),Blocks.DIRT.defaultBlockState(),3);h.getLevel().setBlock(at.west(),Blocks.OAK_PLANKS.defaultBlockState(),3);var s=(MagicSoilEntity)h.getLevel().getBlockEntity(at);s.owner=p.getUUID();s.next=0;MagicSoilEntity.tick(h.getLevel(),at,s);h.assertTrue(MagicSoilBlock.isSoil(h.getLevel().getBlockState(at.east())),"dirt becomes magical");h.assertTrue(h.getLevel().getBlockState(at.west()).is(Blocks.OAK_PLANKS),"building survives");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void infusionChargesExactly100(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.INFUSER,new BlockPos(2,2,2),p.getUUID());n.inventory.setItem(0,new ItemStack(Items.GLASS_BOTTLE,2));n.mana=100;RouteNodeEntity.operate(h.getLevel(),n);h.assertTrue(n.mana==0&&n.inventory.getItem(0).getCount()==1&&PastureBottleLedger.get(h.getLevel()).amount(n.inventory.getItem(4))==100,"one real bottle with exact conserved balance");h.succeed();}
    @GameTest(template="empty",timeoutTicks=80) public static void manaFlowDoesNotUprootPlants(GameTestHelper h){var at=h.absolutePos(new BlockPos(3,2,3));var plant=RouteContent.PLANTS.get(NewPlantKind.COMPOST.id).get();h.getLevel().setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);h.getLevel().setBlock(at.east().below(),RouteContent.SOIL.get().defaultBlockState(),3);h.getLevel().setBlock(at.east(),plant.defaultBlockState(),3);h.assertTrue(h.getLevel().getBlockState(at.east()).canSurvive(h.getLevel(),at.east()),"fixture plant must survive before mana is placed");h.getLevel().setBlock(at,RouteContent.MANA_LIQUID.get().defaultBlockState(),3);h.runAfterDelay(30,()->{h.assertTrue(h.getLevel().getBlockState(at.east()).is(plant),"mana stream must not destroy irrigated magical plant");h.assertTrue(MagicSoilBlock.irrigated(h.getLevel(),at.east().below()),"the surviving plant is actually irrigated");h.succeed();});}
    @GameTest(template="empty",timeoutTicks=40) public static void cageTiersAndCalmWindow(GameTestHelper h){h.assertTrue(PastureCageItem.tierFor("dewbound_whale")==3&&PastureCageItem.tierFor("drumbelly_otter")==2,"special beasts require the right cage");var a=PastureRegistry.TYPES.get("prismatic_antelope").create(h.getLevel());a.calmFor(200);h.assertTrue(a.isCalmed(),"ten-second calm covers eight-second capture");a.discard();h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void catalogueUsesRegisteredOwnItems(GameTestHelper h){try(var stream=RouteGameTests.class.getResourceAsStream("/data/tnc/life_routes/catalogue.json")){var root=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();h.assertTrue(root.getAsJsonArray("magic").size()==38&&root.getAsJsonArray("animals").size()==26,"complete species catalogue");for(String retired:java.util.List.of("mana_generator","mana_battery","mana_work_lamp","mana_paper_press","verdant_mana_cable"))h.assertTrue(h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc",retired)).isEmpty(),"retired FE recipe must not return: "+retired);for(String hidden:RetiredLifeContent.IDS){var item=RouteContent.item(hidden);h.assertTrue(item!=null&&item!=Items.AIR,"retired ID must be registered: "+hidden);h.assertTrue(new ItemStack(item).is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c","hidden_from_recipe_viewers"))),"EMI hidden tag must actually load: "+hidden);}for(var list:java.util.List.of("magic","animals","machines"))for(var entry:root.getAsJsonArray(list)){var e=entry.getAsJsonObject();for(var key:java.util.List.of("seed","product","id")){if(!e.has(key)||list.equals("animals")&&key.equals("id"))continue;String name=e.get(key).getAsString();if(name.equals("stored_mana")||list.equals("magic")&&key.equals("id"))continue;var item=RouteContent.item(name);h.assertTrue(item!=null&&item!=Items.AIR,"catalogue missing registered item: "+name);}}h.succeed();}catch(java.io.IOException e){throw new RuntimeException(e);}}
    @GameTest(template="empty",timeoutTicks=40) public static void sharedWireBudgetAndMirrorsConserve(GameTestHelper h){var owner=AdventureGameTests.player(h).getUUID();var a=node(h,RouteKind.MIRROR,new BlockPos(1,2,1),owner);var b=node(h,RouteKind.MIRROR,new BlockPos(2,2,1),owner);var sink=node(h,RouteKind.SAWMILL,new BlockPos(3,2,1),owner);a.mana=196;b.mana=200;RouteNetwork.add(h.getLevel(),a.getBlockPos());RouteNetwork.add(h.getLevel(),b.getBlockPos());RouteNetwork.add(h.getLevel(),sink.getBlockPos());RouteNetwork.tickNetwork(h.getLevel());h.assertTrue(sink.mana>0,"consumer receives despite nearly-full adjacent relay buffers");h.assertTrue(a.mana+b.mana+sink.mana==396,"relay transfer conserves mana");h.assertTrue(sink.mana<=4,"shared mirror path has one four-per-second budget");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void bucketCannotReplaceCultivatedPlant(GameTestHelper h){var p=AdventureGameTests.player(h);var at=h.absolutePos(new BlockPos(2,2,2));var crop=RouteContent.PLANTS.get("dream_compost").get();h.getLevel().setBlock(at.below(),RouteContent.SOIL.get().defaultBlockState(),3);h.getLevel().setBlock(at,crop.defaultBlockState(),3);boolean placed=((ManaBucketItem)RouteContent.MANA_BUCKET.get()).emptyContents(p,h.getLevel(),at,null);h.assertTrue(!placed&&h.getLevel().getBlockState(at).is(crop),"direct bucket placement preserves crops too");h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void animalChargeAndDrawShareRealBalance(GameTestHelper h){var p=AdventureGameTests.player(h);var a=PastureRegistry.TYPES.get("dewbound_whale").create(h.getLevel());a.moveTo(h.absolutePos(new BlockPos(2,2,2)),0,0);var data=new net.minecraft.nbt.CompoundTag();a.saveWithoutId(data);data.putUUID("PastureOwner",p.getUUID());a.readAdditionalSaveData(data);h.assertTrue(a.receiveNetworkMana(p.getUUID(),100)==32,"whale receives at most 32 each second");h.assertTrue(a.receiveNetworkMana(p.getUUID(),100)==0,"multiple ports cannot duplicate receiving bandwidth");h.assertTrue(a.drawNetworkMana(p.getUUID(),100,false)==32&&a.storedResource()==0,"same received balance can be recovered once");h.assertTrue(a.drawNetworkMana(p.getUUID(),100,false)==0,"no duplicate discharge");a.discard();h.succeed();}
    @GameTest(template="empty",timeoutTicks=40) public static void craftingFourIndependentBottlesProducesBucket(GameTestHelper h){var p=AdventureGameTests.player(h);var menu=new CraftingMenu(1,p.getInventory(),ContainerLevelAccess.create(h.getLevel(),h.absolutePos(new BlockPos(2,1,2))));p.containerMenu=menu;var bottles=new java.util.ArrayList<ItemStack>();for(int i=1;i<=4;i++){var b=full(h);bottles.add(b);menu.getSlot(i).set(b);}menu.getSlot(5).set(new ItemStack(Items.BUCKET));menu.slotsChanged(menu.getSlot(1).container);h.assertTrue(menu.getSlot(0).getItem().is(RouteContent.MANA_BUCKET.get()),"four independent balances make fluid bucket");menu.clicked(0,0,ClickType.PICKUP,p);h.assertTrue(menu.getCarried().is(RouteContent.MANA_BUCKET.get()),"actual crafted bucket");h.assertTrue(bottles.stream().allMatch(b->PastureBottleLedger.get(h.getLevel()).amount(b)==0),"all four balances debited exactly once");h.succeed();}

    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void pairedMirrorsTransmitDiagonallyAndKeepTotalMana(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var source=node(h,RouteKind.POOL,new BlockPos(1,2,1),owner);source.mana=100;
        var a=node(h,RouteKind.MIRROR,new BlockPos(2,2,1),owner);var b=node(h,RouteKind.MIRROR,new BlockPos(8,4,5),owner);var sink=node(h,RouteKind.SAWMILL,new BlockPos(9,4,5),owner);
        h.assertTrue(RouteMirrorLinks.link(h.getLevel(),a.getBlockPos(),b.getBlockPos(),owner).isEmpty(),"diagonal/vertical pair is accepted");
        RouteNetwork.tickNetwork(h.getLevel());h.assertTrue(sink.mana==4,"mirror path actually transfers four mana");h.assertTrue(source.mana+a.mana+b.mana+sink.mana==100,"remote optical path conserves source balance");
        var saved=a.saveWithoutMetadata();var restored=new RouteNodeEntity(a.getBlockPos(),a.getBlockState());restored.load(saved);h.assertTrue(b.getBlockPos().equals(restored.mirrorTarget),"pair survives save/load");h.succeed();
    }
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void mirrorWallStopsTransferAndClearingItRestoresLink(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var a=node(h,RouteKind.MIRROR,new BlockPos(1,2,1),owner);var b=node(h,RouteKind.MIRROR,new BlockPos(9,2,1),owner);
        h.assertTrue(RouteMirrorLinks.link(h.getLevel(),a.getBlockPos(),b.getBlockPos(),owner).isEmpty(),"clear optical path pairs");
        var wall=h.absolutePos(new BlockPos(5,2,1));h.getLevel().setBlock(wall,Blocks.STONE.defaultBlockState(),3);h.assertTrue(RouteMirrorLinks.remote(h.getLevel(),a)==null,"solid wall blocks remote path");
        h.getLevel().setBlock(wall,Blocks.AIR.defaultBlockState(),3);h.assertTrue(b.getBlockPos().equals(RouteMirrorLinks.remote(h.getLevel(),a)),"clearing wall restores existing pair without re-pairing");
        RouteMirrorLinks.unlink(h.getLevel(),a);h.assertTrue(a.mirrorTarget==null&&b.mirrorTarget==null,"unlink clears both endpoints");h.succeed();
    }
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void mirrorCannotPairForeignOrOneWayEndpoints(GameTestHelper h){
        var owner=AdventureGameTests.player(h).getUUID();var a=node(h,RouteKind.MIRROR,new BlockPos(1,2,1),owner);var b=node(h,RouteKind.MIRROR,new BlockPos(8,2,1),java.util.UUID.randomUUID());
        h.assertTrue(!RouteMirrorLinks.link(h.getLevel(),a.getBlockPos(),b.getBlockPos(),owner).isEmpty(),"foreign pair rejected");
        a.mirrorTarget=b.getBlockPos();h.assertTrue(RouteMirrorLinks.remote(h.getLevel(),a)==null,"forged one-way or foreign link never transmits");h.succeed();
    }
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void normalBottleClickReachesMachineWithoutSneaking(GameTestHelper h){var p=AdventureGameTests.player(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var n=node(h,RouteKind.CHARGER,new BlockPos(3,2,3),p.getUUID());var bottle=new ItemStack(PastureRegistry.item("mana_bottle"));PastureBottleLedger.get(h.getLevel()).deposit(bottle,100,100);p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,bottle);p.setPos(n.getBlockPos().getX()+.5,n.getBlockPos().getY()+1,n.getBlockPos().getZ()+.5);var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()),Direction.UP,n.getBlockPos(),false);p.gameMode.useItemOn(p,h.getLevel(),bottle,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(n.mana==25&&PastureBottleLedger.get(h.getLevel()).amount(bottle)==75,"normal rightclick transfers real bottled mana instead of opening GUI");h.succeed();}
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void chargerReceivesNetworkAndChargesSuitAt128(GameTestHelper h){var p=AdventureGameTests.player(h);var source=node(h,RouteKind.VAULT,new BlockPos(2,2,2),p.getUUID());var charger=node(h,RouteKind.CHARGER,new BlockPos(3,2,2),p.getUUID());source.mana=1000;var armor=new ItemStack(RouteContent.item("mana_mech"));charger.inventory.setItem(0,armor);RouteNetwork.tickNetwork(h.getLevel());h.assertTrue(charger.mana==128&&source.mana==872,"adjacent high-tier storage transfers128 real mana");RouteNodeEntity.operate(h.getLevel(),charger);h.assertTrue(RouteChargeLedger.get(h.getLevel()).amount(armor)==128&&charger.mana==0,"charger transfers128 into suit");RouteNodeEntity.operate(h.getLevel(),charger);h.assertTrue(RouteChargeLedger.get(h.getLevel()).amount(armor)==128,"empty machine cannot invent charge");h.succeed();}
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void chargerShiftClickRejectsJunkAndUsesOnlyChargingSlot(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.CHARGER,new BlockPos(2,2,2),p.getUUID());var menu=new RouteMenu(1,p.getInventory(),n);p.getInventory().setItem(9,new ItemStack(Items.DIRT,5));menu.quickMoveStack(p,6);h.assertTrue(n.inventory.isEmpty(),"charger rejects junk rather than filling the charging slot");p.getInventory().setItem(9,new ItemStack(RouteContent.item("mana_mech")));menu.quickMoveStack(p,6);h.assertTrue(n.inventory.getItem(0).is(RouteContent.item("mana_mech")),"shiftclick sends suit into active slot");h.succeed();}
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void chargerMenuKnowsKindBeforeDataSync(GameTestHelper h){var p=AdventureGameTests.player(h);var b=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());b.writeBlockPos(h.absolutePos(new BlockPos(2,2,2)));b.writeVarInt(RouteKind.CHARGER.ordinal());var menu=new RouteMenu(2,p.getInventory(),b);h.assertTrue(menu.kind()==RouteKind.CHARGER,"screen init must not mistake every machine for infuser");b.release();h.succeed();}
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void playerCanInjectIntoChargerWithoutFreeOrRepeatedMana(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.CHARGER,new BlockPos(2,2,2),p.getUUID());p.setPos(n.getBlockPos().getX()+.5,n.getBlockPos().getY()+1,n.getBlockPos().getZ()+.5);var stone=com.tnc.tnc.magic.MagicStone.getOrNull(p);stone.setMaxMana(100);stone.setMana(50);int before=stone.getMana();var menu=new RouteMenu(2,p.getInventory(),n);h.assertTrue(menu.clickMenuButton(p,0),"charger accepts player injection button");h.assertTrue(n.injectManual(p)==5&&stone.getMana()==before-5&&n.mana==5,"exactly five real personal mana enters charger");h.assertTrue(n.injectManual(p)==0&&stone.getMana()==before-5,"same-tick repeats cannot accelerate injection");h.succeed();}
    @GameTest(template="mirror_test_empty",timeoutTicks=60) public static void creativePrismUsesRealLedgerAndCannotWorkInSurvivalOrOnForeignNodes(GameTestHelper h){var p=AdventureGameTests.player(h);var n=node(h,RouteKind.CHARGER,new BlockPos(2,2,2),p.getUUID());var armor=new ItemStack(RouteContent.item("mana_mech"));n.inventory.setItem(0,armor);var tool=new ItemStack(RouteContent.item("creative_mana_prism"));p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,tool);var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(n.getBlockPos()),Direction.UP,n.getBlockPos(),false);var ctx=new net.minecraft.world.item.context.UseOnContext(p,net.minecraft.world.InteractionHand.MAIN_HAND,hit);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);tool.getItem().useOn(ctx);h.assertTrue(n.mana==0&&RouteChargeLedger.get(h.getLevel()).amount(armor)==0,"survival cannot mint test mana");p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);tool.getItem().useOn(ctx);h.assertTrue(n.mana==800&&RouteChargeLedger.get(h.getLevel()).amount(armor)==12000,"creative test fills buffer and authoritative gear balance");var copy=armor.copy();RouteChargeLedger.get(h.getLevel()).spend(copy,100);h.assertTrue(RouteChargeLedger.get(h.getLevel()).amount(armor)==11900,"test-filled copies still share a ledger");n.owner=java.util.UUID.randomUUID();n.mana=0;tool.getItem().useOn(ctx);h.assertTrue(n.mana==0,"test prism cannot fill another player's node");h.succeed();}

    @GameTest(template="empty",timeoutTicks=80,batch="vine_ports")
    public static void vineBackpressure(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();
        var l=h.getLevel();
        var a=node(h,RouteKind.PAPER_PRESS,new BlockPos(1,2,2),id);
        var b=node(h,RouteKind.DRYER,new BlockPos(3,2,2),id);
        var pos=a.getBlockPos().east();
        l.setBlock(pos,RouteContent.VINE_RAIL.get().defaultBlockState().setValue(VineRail.FACING,Direction.EAST),3);
        var c=(VineRail.Cargo)l.getBlockEntity(pos);c.owner=id;
        a.inventory.setItem(4,new ItemStack(Items.PAPER,8));
        b.inventory.setItem(1,new ItemStack(Items.PAPER,62));
        h.runAfterDelay(24,()->{
            h.assertTrue(b.inventory.getItem(0).isEmpty()&&b.inventory.getItem(1).getCount()==64,"paper must only enter slot 1");
            h.assertTrue(c.stack.getCount()==6&&a.inventory.getItem(4).isEmpty(),"partial transfer lost cargo");
            var saved=c.saveWithoutMetadata();
            var copy=new VineRail.Cargo(pos,c.getBlockState());copy.load(saved);
            h.assertTrue(copy.stack.getCount()==6&&id.equals(copy.owner),"cargo save");
            b.owner=java.util.UUID.randomUUID();b.inventory.clearContent();
        });
        h.runAfterDelay(44,()->{
            h.assertTrue(c.stack.getCount()==6&&b.inventory.isEmpty(),"cross-owner transfer");
            b.owner=id;
        });
        h.runAfterDelay(56,()->{
            h.assertTrue(c.stack.isEmpty()&&b.inventory.getItem(1).getCount()==6,"resume");
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=120,batch="vine_ports")
    public static void vineLoomLine(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();
        var l=h.getLevel();
        var a=node(h,RouteKind.EXTRACTOR,new BlockPos(1,2,2),id);
        var b=node(h,RouteKind.LOOM,new BlockPos(3,3,2),id);
        var first=a.getBlockPos().east();
        l.setBlock(first,RouteContent.VINE_RAIL.get().defaultBlockState().setValue(VineRail.FACING,Direction.EAST),3);
        ((VineRail.Cargo)l.getBlockEntity(first)).owner=id;
        var turn=first.east();
        l.setBlock(turn,RouteContent.VINE_RAIL.get().defaultBlockState().setValue(VineRail.FACING,Direction.UP),3);
        ((VineRail.Cargo)l.getBlockEntity(turn)).owner=id;
        a.inventory.setItem(0,new ItemStack(RouteContent.item("mist_cotton_fiber"),2));
        a.mana=30;
        for(int i=0;i<6;i++)RouteNodeEntity.operate(l,a);
        h.assertTrue(a.mana==0&&a.inventory.getItem(4).getCount()==2,"extractor output");
        h.runAfterDelay(42,()->{
            h.assertTrue(b.inventory.getItem(0).getCount()==2&&b.inventory.getItem(4).isEmpty(),"unpowered loom must hold input");
            b.mana=30;
            for(int i=0;i<6;i++)RouteNodeEntity.operate(l,b);
            h.assertTrue(b.mana==0&&b.inventory.getItem(0).isEmpty()&&b.inventory.getItem(4).is(RouteContent.item("mist_cloth")),"loom failed");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40,batch="vine_ports")
    public static void vineRejectAndBreak(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();
        var l=h.getLevel();
        var a=node(h,RouteKind.PAPER_PRESS,new BlockPos(1,2,2),id);
        var pos=a.getBlockPos().east();
        l.setBlock(pos,RouteContent.VINE_RAIL.get().defaultBlockState().setValue(VineRail.FACING,Direction.EAST),3);
        var c=(VineRail.Cargo)l.getBlockEntity(pos);c.owner=id;
        l.setBlock(pos.east(),Blocks.FURNACE.defaultBlockState(),3);
        a.inventory.setItem(4,new ItemStack(Items.PAPER,3));
        h.runAfterDelay(8,()->{
            h.assertTrue(a.inventory.getItem(4).getCount()==3&&c.stack.isEmpty(),"furnace must not draw paper");
            node(h,RouteKind.DRYER,new BlockPos(3,2,2),id);
        });
        h.runAfterDelay(15,()->{
            h.assertTrue(c.stack.getCount()==3,"missing batch");
            l.removeBlock(pos,false);
            var drops=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(.5));
            int paper=drops.stream().filter(e->e.getItem().is(Items.PAPER)).mapToInt(e->e.getItem().getCount()).sum();
            h.assertTrue(paper==3&&a.inventory.getItem(4).isEmpty(),"bad drop count");
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=100,batch="vine_ports")
    public static void livingOreLine(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();var l=h.getLevel();
        var jaw=node(h,RouteKind.JAW,new BlockPos(1,2,2),id);
        var pot=node(h,RouteKind.PITCHER,new BlockPos(3,2,2),id);
        var rail=jaw.getBlockPos().east();
        l.setBlock(rail,RouteContent.VINE_RAIL.get().defaultBlockState().setValue(VineRail.FACING,Direction.EAST),3);
        ((VineRail.Cargo)l.getBlockEntity(rail)).owner=id;
        jaw.mana=24;jaw.inventory.setItem(0,new ItemStack(Items.RAW_IRON,2));
        for(int i=0;i<6;i++)RouteNodeEntity.operate(l,jaw);
        h.assertTrue(jaw.mana==0&&jaw.inventory.getItem(4).getCount()==3,"jaw output and cost");
        h.runAfterDelay(34,()->{
            var inv=pot.inventory;
            h.assertTrue(inv.getItem(0).is(RouteContent.item("wet_iron_grit"))&&inv.getItem(0).getCount()==3,"rail delivers iron");
            pot.mana=48;inv.setItem(1,new ItemStack(RouteContent.item("ore_dew")));
            RootWorks.tick(l,pot);h.assertTrue(pot.progress==0,"missing heat");
            l.setBlock(pot.getBlockPos().below(),Blocks.MAGMA_BLOCK.defaultBlockState(),3);
            RootWorks.tick(l,pot);h.assertTrue(pot.progress==0,"missing water");
            l.setBlock(pot.getBlockPos().south(),Blocks.WATER.defaultBlockState(),3);
            for(int i=0;i<11;i++)RootWorks.tick(l,pot);
            inv.setItem(5,new ItemStack(Items.STONE));RootWorks.tick(l,pot);
            h.assertTrue(pot.progress==11&&pot.mana==48&&inv.getItem(0).getCount()==3,"blocked byproduct pauses");
            inv.setItem(5,ItemStack.EMPTY);RootWorks.tick(l,pot);
            h.assertTrue(pot.mana==0&&inv.getItem(1).isEmpty()&&inv.getItem(4).is(RouteContent.item("pure_iron_crystal"))&&inv.getItem(4).getCount()==3&&inv.getItem(5).getCount()==1,"crystals plus slag");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void livingGoldCycle(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();var l=h.getLevel();
        var p=node(h,RouteKind.PITCHER,new BlockPos(2,2,2),id);
        l.setBlock(p.getBlockPos().below(),Blocks.MAGMA_BLOCK.defaultBlockState(),3);
        l.setBlock(p.getBlockPos().south(),Blocks.WATER.defaultBlockState(),3);
        p.mana=192;
        var inv=p.inventory;
        inv.setItem(0,new ItemStack(RouteContent.item("wet_gold_grit"),12));
        inv.setItem(1,new ItemStack(RouteContent.item("ore_dew"),4));
        inv.setItem(3,new ItemStack(RouteContent.item("acid_sac")));
        for(int i=0;i<48;i++)RootWorks.tick(l,p);
        h.assertTrue(p.mana==48&&inv.getItem(4).getCount()==9&&inv.getItem(0).getCount()==3,"loop must wait for 16 extra M");
        p.mana+=16;
        for(int i=0;i<12;i++)RootWorks.tick(l,p);
        h.assertTrue(inv.getItem(4).is(RouteContent.item("pure_gold_crystal"))&&inv.getItem(4).getCount()==12&&inv.getItem(1).getCount()==1&&p.mana==0,"fourth batch recycles acid");
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void livingDewSupply(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();var l=h.getLevel();
        var p=node(h,RouteKind.BLEND,new BlockPos(2,2,2),id);
        p.mana=240;
        p.inventory.setItem(0,new ItemStack(RouteContent.item("amber_varnish"),2));
        p.inventory.setItem(1,new ItemStack(RouteContent.item("botanical_mana_filament"),2));
        RootWorks.tick(l,p);h.assertTrue(p.progress==0,"ordinary mana cannot start gel");
        p.getPersistentData().putInt("DewCharge",240);
        for(int i=0;i<12;i++)RootWorks.tick(l,p);
        h.assertTrue(p.inventory.getItem(4).getCount()==4&&p.mana==0&&p.getPersistentData().getInt("DewCharge")==0,"gel batch");
        h.succeed();
    }

    @GameTest(template="empty",batch="vine_ports")
    public static void rootRecipeAudit(GameTestHelper h){
        for(String id:"life_tree travelling_leaf loom_filament arcwood_blank sealed_tile pattern_scroll root_vat ironwood_winch jaw_crusher thermal_pitcher acid_sac living_alloy singing_foil digest_pool mana_spring sap_still vine_culture smelt_gold smelt_iron".split(" "))
            h.assertTrue(h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tnc","rootworks/"+id)).isPresent(),"missing "+id);
        for(String id:"elixir_flow paper_bark page_fern_fiber botanical_mana_filament hearth_pepper_fruit honey_powder verdant_branch dewgrass_thread".split(" "))
            h.assertTrue(RouteContent.item(id)!=null&&RouteContent.item(id)!=Items.AIR,"missing item "+id);
        h.succeed();
    }
    @GameTest(template="empty",batch="vine_ports")
    public static void rootPlantPower(GameTestHelper h){
        var id=AdventureGameTests.player(h).getUUID();var l=h.getLevel();
        var a=node(h,RouteKind.COLLECTOR,new BlockPos(1,2,2),id);
        var wire=node(h,RouteKind.WIRE,new BlockPos(2,2,2),id);
        var vat=node(h,RouteKind.BLEND,new BlockPos(3,2,2),id);
        a.mana=100;
        for(var n:java.util.List.of(a,wire,vat))RouteNetwork.add(l,n.getBlockPos());
        RouteNetwork.tickNetwork(l);
        h.assertTrue(vat.mana>0&&vat.mana==vat.getPersistentData().getInt("DewCharge")&&a.mana+vat.mana==100,"direct dew transfer");
        h.succeed();
    }
}
