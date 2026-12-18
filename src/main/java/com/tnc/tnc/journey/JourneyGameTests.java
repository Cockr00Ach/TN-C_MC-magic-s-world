package com.tnc.tnc.journey;
import com.tnc.tnc.adventure.*;
import com.tnc.tnc.alchemy.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.*;
import java.util.*;
@GameTestHolder("tncjourney") @PrefixGameTestTemplate(false)
public final class JourneyGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void commissionBookmarkSurvivesReloadAndOnlyItsOwnerCanReplaceIt(GameTestHelper h) {
        var a=AdventureGameTests.player(h);
        var b=AdventureGameTests.player(h);
        var dim=ResourceLocation.parse("minecraft:the_nether");
        var destination=new BlockPos(108,41,-205);
        CommissionTrail.remember(a,"tnc:hadean_guardian",dim,destination.toShortString(),null);
        h.assertTrue(!CommissionTrail.current(a).contains("Pos")&&CommissionTrail.current(b).isEmpty(),"Only A has a pending Nether destination");
        CommissionTrail.remember(a,"tnc:hadean_guardian",dim,"幽焰竞技场",destination);
        CommissionTrail.remember(a,"tnc:hadean_guardian",dim,"幽焰竞技场",null);
        CommissionTrail.clear(a,"tnc:ogre_favor");
        var saved=JourneyData.get(a.server).save(new CompoundTag());
        var loaded=JourneyData.load(saved).player(a.getUUID()).getCompound("CommissionTrail");
        h.assertTrue(loaded.getLong("Pos")==destination.asLong()&&loaded.equals(CommissionTrail.current(a)),
                "Saved position survives reload, changing dimensions, and an unrelated claim");
        CommissionTrail.clear(a,"tnc:hadean_guardian");
        h.assertTrue(CommissionTrail.current(a).isEmpty()&&CommissionTrail.current(b).isEmpty(),"Only a matching completion clears the route");
        h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void delayedWelcomeDisplayRenewsOnlyItsOwnNamingSession(GameTestHelper h)throws Exception{
        var p=AdventureGameTests.player(h);
        var act=JourneyNetwork.class.getDeclaredMethod("act",net.minecraft.server.level.ServerPlayer.class,JourneyNetwork.Action.class);
        act.setAccessible(true);
        act.invoke(null,p,new JourneyNetwork.Action(0,"welcome",""));
        var field=JourneyNetwork.class.getDeclaredField("sessions");field.setAccessible(true);
        @SuppressWarnings("unchecked") var sessions=(Map<UUID,Object>)field.get(null);
        var first=sessions.get(p.getUUID());var type=first.getClass();
        var tokenMethod=type.getDeclaredMethod("token");tokenMethod.setAccessible(true);
        long token=(Long)tokenMethod.invoke(first);
        act.invoke(null,p,new JourneyNetwork.Action(0,"welcome",""));
        h.assertTrue((Long)tokenMethod.invoke(sessions.get(p.getUUID()))==token,"duplicate MCA welcome preserves open form token");
        var constructor=type.getDeclaredConstructor(String.class,long.class,long.class);constructor.setAccessible(true);
        sessions.put(p.getUUID(),constructor.newInstance("profile",token,-1L));
        act.invoke(null,p,new JourneyNetwork.Action(token+1,"welcome_seen",""));
        var untilMethod=type.getDeclaredMethod("until");untilMethod.setAccessible(true);
        h.assertTrue((Long)untilMethod.invoke(sessions.get(p.getUUID()))==-1,"wrong token cannot renew profile");
        act.invoke(null,p,new JourneyNetwork.Action(token,"welcome_seen",""));
        h.assertTrue((Long)untilMethod.invoke(sessions.get(p.getUUID()))>=p.server.overworld().getGameTime()+2399,"display acknowledgement renews expired loading token");
        sessions.put(p.getUUID(),constructor.newInstance("profile",token,-1L));
        act.invoke(null,p,new JourneyNetwork.Action(token+1,"name","错误会话"));
        h.assertTrue(!JourneyData.get(p.server).player(p.getUUID()).getBoolean("Named"),"wrong form cannot rename player");
        act.invoke(null,p,new JourneyNetwork.Action(token,"name","  §  "));
        h.assertTrue(!JourneyData.get(p.server).player(p.getUUID()).getBoolean("Named"),"invalid name preserves unnamed state");
        act.invoke(null,p,new JourneyNetwork.Action(token,"name","星旅者"));
        h.assertTrue(JourneyData.get(p.server).player(p.getUUID()).getBoolean("Named"),"name can be submitted after long loading");
        h.assertTrue((Long)tokenMethod.invoke(sessions.get(p.getUUID()))==token,"success acknowledges original form instead of reopening another profile");
        h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=50) public static void allActualPotionIngredientsAndCommissionTargetsExist(GameTestHelper h){for(var e:Elixir.values())for(String id:e.ingredients)h.assertTrue(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(id))!=null&&net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(id))!=Items.AIR,"Ingredient exists "+id);h.assertTrue(CommissionCatalog.all().size()>=62,"Existing offers and expedition additions loaded");for(var o:CommissionCatalog.all())if(o.kind().equals("kill"))h.assertTrue(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(ResourceLocation.parse(o.target())),"Target exists "+o.target());h.succeed();}
    @GameTest(template="building_test_empty",timeoutTicks=40)
    public static void expeditionArchivesPayOnceAndHideMissingMods(GameTestHelper helper) {
        var player = AdventureGameTests.player(helper);
        var pos = helper.absolutePos(new BlockPos(3, 2, 3));
        var level = helper.getLevel();
        player.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        AdventureService.register(player);
        level.setBlock(pos, AlchemyContent.BOARD.defaultBlockState(), 3);
        CommissionService.openAt(player, pos);
        var ledger = CommissionService.ledger(player);
        var record = new CompoundTag();
        record.putBoolean("Active", true);
        record.putString("Kind", "boss");
        record.putString("Target", "minecraft:wither");
        record.putInt("Goal", 1);
        ledger.put("tnc:wither", record);
        CommissionService.progress(player, "kill", "minecraft:wither");
        helper.assertTrue(record.getInt("Progress") == 0, "ordinary hunt proof cannot close boss archive");
        CommissionService.progress(player, "boss", "minecraft:wither");
        CommissionService.act(player, "claim", "tnc:wither");
        long paid = AdventureService.profile(player).coins();
        CommissionService.act(player, "claim", "tnc:wither");
        CommissionService.act(player, "accept", "tnc:wither");
        helper.assertTrue(!record.getBoolean("Active") && paid > 0
                && AdventureService.profile(player).coins() == paid, "first-clear payout cannot be repeated");
        var cards = CommissionService.snapshot(player).getList("Cards", 10);
        helper.assertTrue(cards.stream().map(t -> (CompoundTag)t).noneMatch(t -> t.getString("Id").equals("tnc:stream"))
                || net.minecraftforge.registries.ForgeRegistries.FLUIDS.containsKey(ResourceLocation.parse("streamsreflowing:stream")),
                "requires registry evidence for optional stream objective");
        helper.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=40)
    public static void deliveryUsesLiveBagAndSettlesOnce(GameTestHelper helper){
        var player=AdventureGameTests.player(helper);
        var level=helper.getLevel();
        var pos=helper.absolutePos(new BlockPos(3,2,3));
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        AdventureService.register(player);
        level.setBlock(pos,AlchemyContent.BOARD.defaultBlockState(),3);
        CommissionService.openAt(player,pos);
        // This saved order predates a datapack change to the current offer's objective.
        var id="tnc:road_watch";
        var record=new CompoundTag();
        record.putBoolean("Active",true);
        record.putString("Kind","delivery");
        record.putString("Target","minecraft:iron_ingot");
        record.putInt("Goal",3);
        record.putInt("Progress",3);
        CommissionService.ledger(player).put(id,record);
        var bag=player.getInventory();
        bag.setItem(0,new ItemStack(Items.IRON_INGOT,2));
        var card=CommissionService.card(player,id,CommissionCatalog.find(id),record,0);
        helper.assertTrue(card.getInt("Progress")==2&&card.getInt("Count")==3,"card shows the actual bag and the accepted amount");
        CommissionService.act(player,"claim",id);
        helper.assertTrue(record.getBoolean("Active")&&bag.getItem(0).getCount()==2
                &&AdventureService.profile(player).commissions()==0,"short delivery consumes nothing");
        bag.setItem(0,new ItemStack(Items.IRON_INGOT,5));
        player.setPos(pos.getX()+20,pos.getY(),pos.getZ());
        CommissionService.act(player,"claim",id);
        helper.assertTrue(bag.getItem(0).getCount()==5,"physical board is required");
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        CommissionService.act(player,"claim",id);
        CommissionService.act(player,"claim",id);
        helper.assertTrue(!record.getBoolean("Active")&&bag.getItem(0).getCount()==2
                &&AdventureService.profile(player).commissions()==1,"three accepted items consumed and reward paid once");
        helper.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=30)
    public static void dailyRotationKeepsIntroAndActivityVariety(GameTestHelper helper){
        var offers=new ArrayList<CommissionCatalog.Offer>();
        String[] types={"kill","structure","observe","delivery"};
        for(int i=0;i<60;i++){
            String kind=types[i%types.length];
            offers.add(new CommissionCatalog.Offer("tnc:rotation_"+i,"fixture","fixture",kind,"minecraft:zombie",
                    1,i<8?1:i<44?5:i<54?10:16,1,1,60,"",false));
        }
        var today=CommissionRotation.draw(offers,0,17);
        var tomorrow=CommissionRotation.draw(offers,0,18);
        var result=offers.stream().filter(offer->today.contains(offer.id())).toList();
        helper.assertTrue(result.size()==16&&!today.equals(tomorrow),"14 regular places and two stretch offers rotate daily");
        helper.assertTrue(result.stream().filter(offer->offer.level()==1).count()==2
                &&result.stream().filter(offer->offer.level()==10).count()==2
                &&result.stream().noneMatch(offer->offer.level()==16),"starter allowance and difficulty bound");
        helper.assertTrue(result.stream().map(CommissionCatalog.Offer::kind).distinct().count()==4,
                "ordinary offers cover different activities");
        helper.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=40)
    public static void shortCommissionsRotateAndUseSeparateSlots(GameTestHelper helper) {
        var pool = CommissionCatalog.all().stream().filter(CommissionCatalog.Offer::quick).toList();
        helper.assertTrue(pool.size()==24, "The complete short-commission catalog loaded");
        var first = CommissionRotation.drawQuick(pool,0);
        var next = CommissionRotation.drawQuick(pool,1);
        helper.assertTrue(first.size()==8 && next.size()==8 && java.util.Collections.disjoint(first,next),
                "The next rotation replaces the previous eight offers");
        helper.assertTrue(pool.stream().filter(offer -> first.contains(offer.id()) && offer.kind().equals("kill")).count()==4,
                "Each rotation offers four hunts and four deliveries");

        var player = AdventureGameTests.player(helper);
        var pos = helper.absolutePos(new BlockPos(3,2,3));
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        AdventureService.register(player);
        helper.getLevel().setBlock(pos,AlchemyContent.BOARD.defaultBlockState(),3);
        helper.assertTrue(CommissionService.openAt(player,pos),"Player opens the physical board");
        var ledger = CommissionService.ledger(player);
        for (int index = 0; index < 3; index++) {
            var longOrder = new CompoundTag();
            longOrder.putBoolean("Active",true);
            ledger.put("tnc:fixture_"+index,longOrder);
        }
        var visible = CommissionService.snapshot(player).getList("Cards",10).stream()
                .map(n -> (CompoundTag)n).filter(n -> n.getBoolean("Quick")).toList();
        var hunt = visible.stream().filter(n -> n.getString("Kind").equals("kill")).findFirst().orElseThrow();
        var delivery = visible.stream().filter(n -> n.getString("Kind").equals("delivery")).findFirst().orElseThrow();
        CommissionService.act(player,"accept",hunt.getString("Id"));
        CommissionService.act(player,"accept",delivery.getString("Id"));
        helper.assertTrue(CommissionService.activeCount(ledger,true)==2 && CommissionService.activeCount(ledger,false)==3,
                "Three long commissions leave both short slots available");
        var third = CommissionService.snapshot(player).getList("Cards",10).stream().map(n -> (CompoundTag)n)
                .filter(n -> n.getBoolean("Quick")&&!n.getBoolean("Active")).findFirst().orElseThrow();
        CommissionService.act(player,"accept",third.getString("Id"));
        helper.assertTrue(CommissionService.activeCount(ledger,true)==2,"A third short commission is refused");

        var huntRecord = ledger.getCompound(hunt.getString("Id"));
        CommissionService.progress(player,"kill",hunt.getString("Target"));
        helper.assertTrue(huntRecord.getInt("Progress")==1,"Accepted short hunts record the requested mob");
        var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(delivery.getString("Target")));
        player.getInventory().setItem(0,new ItemStack(item,delivery.getInt("Count")+2));
        var profile = AdventureService.profile(player);
        long coins = profile.coins();
        int reputation = profile.reputation();
        CommissionService.act(player,"claim",delivery.getString("Id"));
        CommissionService.act(player,"claim",delivery.getString("Id"));
        helper.assertTrue(player.getInventory().getItem(0).getCount()==2 && profile.coins()==coins+delivery.getInt("Coins")
                && profile.reputation()==reputation+1,"Delivery consumes items and pays the reduced reward only once");
        CommissionService.act(player,"accept",delivery.getString("Id"));
        helper.assertTrue(!ledger.getCompound(delivery.getString("Id")).getBoolean("Active"),"Paid order respects cooldown");
        helper.succeed();
    }

    private static AlchemyEntity cauldron(GameTestHelper h){var pos=h.absolutePos(new BlockPos(2,2,2));h.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(pos,AlchemyContent.CAULDRON.defaultBlockState(),3);return (AlchemyEntity)h.getLevel().getBlockEntity(pos);}
    private static void finishCook(GameTestHelper h,AlchemyEntity be){for(int i=0;i<AlchemyEntity.COOK_TICKS;i++){be.temperature=450;AlchemyEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}}
    private static void fill(AlchemyEntity be,Elixir recipe){for(int i=0;i<3;i++)be.inventory.setItem(i,new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(recipe.ingredients.get(i))),2));be.inventory.setItem(5,new ItemStack(Items.GLASS_BOTTLE,2));be.fire=2;be.hasIgnited=true;be.temperature=400;be.water=3;be.burn=1600;}
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void alchemyConsumesExactInputsAndPausesAtBlockedOutput(GameTestHelper h){var be=cauldron(h);fill(be,Elixir.SPRING);for(int i=0;i<Elixir.SPRING.ticks;i++){be.temperature=450;AlchemyEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}h.assertTrue(be.ready.isEmpty()&&be.vortex_sync==100&&be.inventory.getItem(0).getCount()==2,"hot fusion waits for physical sealing without consuming herbs");h.assertTrue(be.seal(null)&&be.ready.isEmpty(),"lid starts post-cooking");finishCook(h,be);h.assertTrue(be.readyQuality==2&&be.ready.equals("spring")&&be.water==2&&be.inventory.getItem(0).getCount()==1&&be.inventory.getItem(5).getCount()==2,"golden-frame seal consumes exactly one batch, bottle only on collection");h.assertTrue(!be.seal(null),"cannot seal twice");h.succeed();}
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void cauldronSaveAndSurvivalDropPreserveOneInventory(GameTestHelper h){var be=cauldron(h);fill(be,Elixir.BLOOM);for(int i=0;i<80;i++)AlchemyEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);var saved=be.saveWithoutMetadata();var restored=new AlchemyEntity(be.getBlockPos(),be.getBlockState());restored.load(saved);h.assertTrue(restored.progress==80&&restored.burn==be.burn&&restored.inventory.getItem(0).getCount()==2,"restart preserves exact progress and inputs");var drops=Block.getDrops(be.getBlockState(),h.getLevel(),be.getBlockPos(),be);h.assertTrue(drops.size()==1&&drops.get(0).is(AlchemyContent.CAULDRON.asItem()),"one packed cauldron drop");var packed=drops.get(0).getTagElement("BlockEntityTag");h.assertTrue(packed!=null&&packed.getInt("Progress")==80&&!packed.getList("Items",10).isEmpty(),"packed loot keeps progress and inventory");h.succeed();}
    @GameTest(template="building_test_empty",timeoutTicks=30) public static void preparationStorageIsPrivateAndSipCannotOverwriteAnOpenMenu(GameTestHelper h){var p=AdventureGameTests.player(h);var q=AdventureGameTests.player(h);var st=new Preparation.Storage(p);st.setItem(27,new ItemStack(AlchemyContent.POTIONS.get(Elixir.BLOOM),2));p.containerMenu=new PreparationMenu(11,p.getInventory(),st,1);p.setHealth(2);Preparation.sip(p);h.assertTrue(new Preparation.Storage(p).getItem(27).getCount()==2&&p.getHealth()==2,"open menu packet cannot consume via stale copy");p.containerMenu=p.inventoryMenu;Preparation.sip(p);h.assertTrue(new Preparation.Storage(p).getItem(27).getCount()==1&&p.getHealth()==10,"one actual carried potion consumed");Preparation.sip(p);h.assertTrue(new Preparation.Storage(p).getItem(27).getCount()==1,"shared cooldown prevents duplicate use");h.assertTrue(new Preparation.Storage(q).getItem(27).isEmpty(),"another player's storage is empty");h.succeed();}
    @GameTest(template="building_test_empty",timeoutTicks=30) public static void commissioningCountsKeepLegacyProgressAcrossMigration(GameTestHelper h){var old=new CompoundTag();old.putInt("NativeBounties",7);var profile=AdventureSavedData.readProfile(old);profile.recordCommission();h.assertTrue(profile.commissions()==8&&profile.reputation()==5,"old seven paper jobs plus one electronic job");h.succeed();}
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void realBoardAcceptProgressClaimAndDuplicateAreAuthoritative(GameTestHelper h)throws Exception{
        var world=h.getLevel().getServer().overworld();var store=world.getDataStorage();var old=com.tnc.tnc.world.SkyIslandSavedData.get(world);var load=old.getClass().getDeclaredMethod("load",CompoundTag.class);load.setAccessible(true);var pos=h.absolutePos(new BlockPos(4,2,4));var t=old.save(new CompoundTag());var origin=pos.subtract(com.tnc.tnc.tavern.TavernUpgrade.BOARD);t.putString("Phase","COMPLETE");t.putBoolean("LayoutReady",true);t.putInt("OriginX",origin.getX());t.putInt("OriginY",origin.getY());t.putInt("OriginZ",origin.getZ());store.set("tnc_sky_island_v5",(net.minecraft.world.level.saveddata.SavedData)load.invoke(null,t));
        try{var p=AdventureGameTests.player(h);p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);AdventureService.register(p);world.setBlock(pos,AlchemyContent.BOARD.defaultBlockState(),3);CommissionService.openAt(p,pos);CommissionService.act(p,"accept","tnc:road_watch");CommissionService.act(p,"accept","tnc:road_watch");var record=CommissionService.ledger(p).getCompound("tnc:road_watch");h.assertTrue(record.getBoolean("Active")&&record.getInt("Progress")==0,"board accepts exactly one job");CommissionService.progress(p,"kill","minecraft:spider");h.assertTrue(record.getInt("Progress")==0,"wrong target not counted");for(int i=0;i<10;i++)CommissionService.progress(p,"kill","minecraft:zombie");h.assertTrue(record.getInt("Progress")==6,"goal capped");CommissionService.act(p,"claim","tnc:road_watch");CommissionService.act(p,"claim","tnc:road_watch");h.assertTrue(AdventureService.profile(p).coins()==75&&AdventureService.profile(p).commissions()==1&&AdventureService.profile(p).hasMilestone("first_contract")&&AdventureService.profile(p).hasMilestone("bounties_1"),"one reward and existing FTB advancements");CommissionService.act(p,"accept","tnc:road_watch");h.assertTrue(!record.getBoolean("Active"),"real-time repeat cooldown");var removed=new CompoundTag();removed.putBoolean("Active",true);removed.putInt("Goal",3);CommissionService.ledger(p).put("removed:old_offer",removed);h.assertTrue(CommissionService.snapshot(p).getList("Cards",10).stream().map(n->(CompoundTag)n).anyMatch(n->n.getString("Id").equals("removed:old_offer")&&n.getBoolean("Unavailable")),"removed data-pack offer stays visible");CommissionService.act(p,"abandon","removed:old_offer");h.assertTrue(!removed.getBoolean("Active"),"removed offer can be abandoned without catalog entry");}finally{store.set("tnc_sky_island_v5",old);}h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=30) public static void actualMcaInitializationNameAndMarriageChecks(GameTestHelper h)throws Exception{h.assertTrue(com.tnc.tnc.home.McaResidents.available(),"Run this suite with actual MCA");var p=AdventureGameTests.player(h);var before=p.position();FamilyLife.initialize(p);var saved=FamilyLife.mca(p);h.assertTrue((Boolean)saved.getClass().getMethod("isEntityDataSet").invoke(saved)&&p.position().equals(before),"MCA initialized without teleport");h.assertTrue(FamilyLife.partner(p)==null,"single NIL UUID is not a spouse");var villager=Class.forName("forge.net.mca.entity.VillagerLike").getMethod("toVillager",saved.getClass()).invoke(null,saved);h.assertTrue(villager.getClass().getMethod("getAgeState").invoke(villager).toString().equals("ADULT"),"actual MCA reconstructed avatar is adult");FamilyLife.name(p,"远行者");h.assertTrue(p.getDisplayName().getString().contains("远行者"),"role name changes visible display");h.succeed();}
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void actualMarriedSpouseAndChildUseHomeMealAndCooldown(GameTestHelper h)throws Exception {
        var p=AdventureGameTests.player(h);FamilyLife.initialize(p);var pos=h.absolutePos(new BlockPos(3,2,3));p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        var npc=com.tnc.tnc.home.McaResidents.create(h.getLevel(),com.tnc.tnc.home.ResidentService.ALL.get(1),pos,UUID.randomUUID());npc.setNoAi(true);h.getLevel().addFreshEntity(npc);
        var state=Class.forName("forge.net.mca.entity.ai.relationship.RelationshipState");var node=FamilyLife.entry(p);var mca=FamilyLife.mca(p);mca.getClass().getMethod("marry",net.minecraft.world.entity.Entity.class).invoke(mca,npc);
        h.assertTrue(npc.getUUID().equals(FamilyLife.partner(p)),"actual MCA marriage is observed");node.getClass().getMethod("setRelationshipState",state).invoke(node,state.getField("ENGAGED").get(null));h.assertTrue(FamilyLife.partner(p)==null,"engagement cannot unlock married content");mca.getClass().getMethod("marry",net.minecraft.world.entity.Entity.class).invoke(mca,npc);
        com.tnc.tnc.home.McaResidents.setHome(npc,pos);h.assertTrue(FamilyLife.home(p,npc),"native MCA home is recognized");var child=com.tnc.tnc.home.McaResidents.create(h.getLevel(),com.tnc.tnc.home.ResidentService.ALL.get(2),pos.north(),UUID.randomUUID());child.setAge(-24000);child.setNoAi(true);h.getLevel().addFreshEntity(child);node.getClass().getMethod("addChild",UUID.class).invoke(node,child.getUUID());h.assertTrue(FamilyLife.children(p)==1&&FamilyLife.presentChildren(p)==1,"actual nearby family child is observed");child.discard();h.assertTrue(FamilyLife.presentChildren(p)==0,"unloaded or departed child cannot speak from the family tree");
        FamilyLife.notice(p,"depart");h.assertTrue(JourneyData.get(p.server).player(p.getUUID()).getBoolean("Family_depart"),"departure waits for real married partner");p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.MUSHROOM_STEW));p.getInventory().setItem(1,new ItemStack(Items.MUSHROOM_STEW));p.getFoodData().setFoodLevel(0);FamilyLife.dinner(p);FamilyLife.dinner(p);h.assertTrue(p.getInventory().countItem(Items.BOWL)==2&&p.getInventory().countItem(Items.MUSHROOM_STEW)==0&&p.getFoodData().getFoodLevel()==8,"two separate soup bowls eaten once; both bowls returned");var record=JourneyData.get(p.server).player(p.getUUID());record.putBoolean("WelcomeShown",true);record.putInt("Away",1000);FamilyLife.tickPlayer(p);h.assertTrue(record.getInt("Away")==0&&!record.getBoolean("Family_miss"),"short return ends the absence clock");FamilyLife.notice(p,"death");p.setHealth(0);FamilyLife.tickPlayer(p);h.assertTrue(record.getBoolean("Family_death"),"death screen cannot consume home greeting");p.setHealth(10);npc.discard();h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void dismantlingAndReplacementCannotLeaveAnOldAlchemyMenuValid(GameTestHelper h){
        var be=cauldron(h);fill(be,Elixir.BLOOM);var p=AdventureGameTests.player(h);p.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+1,be.getBlockPos().getZ()+.5);var menu=new AlchemyMenu(12,p.getInventory(),be);h.assertTrue(menu.stillValid(p),"bound menu starts valid");h.assertTrue(!be.getBlockState().requiresCorrectToolForDrops()&&p.hasCorrectToolForDrops(be.getBlockState()),"survival can harvest a packed cauldron with any tool");var pos=be.getBlockPos();h.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),3);h.getLevel().setBlock(pos,AlchemyContent.CAULDRON.defaultBlockState(),3);h.assertTrue(!menu.stillValid(p),"replacement block cannot authorize stale inventory");h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void preparationBindsShownSegmentAndPartyMembership(GameTestHelper h){
        var p=AdventureGameTests.player(h);var d=com.tnc.tnc.dungeon.DungeonData.get(p.server);var r=new com.tnc.tnc.dungeon.DungeonData.Run(UUID.randomUUID(),p.getUUID(),177,91,com.tnc.tnc.dungeon.DungeonTheme.ASTRAL);d.runs.put(r.id,r);d.profile(p.getUUID()).putUUID("Run",r.id);var pos=com.tnc.tnc.dungeon.DungeonRealm.lobby(r).above();p.teleportTo(p.server.getLevel(com.tnc.tnc.dungeon.DungeonRealm.KEY),pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);var menu=new PreparationMenu(12,p.getInventory(),new Preparation.Storage(p),1);h.assertTrue(menu.stillValid(p),"first segment menu valid");var t=JourneyData.get(p.server).player(p.getUUID());t.putUUID("WantedRun",r.id);t.putInt("WantedFloor",6);h.assertTrue(!menu.stillValid(p),"old displayed segment invalid after leader changes selection");Preparation.ready(p,1);h.assertTrue(!Preparation.ready(p,r,6),"old confirm does not authorize new segment");Preparation.ready(p,6);h.assertTrue(Preparation.ready(p,r,6),"matching displayed segment can confirm");r.members.add(UUID.randomUUID());h.assertTrue(!Preparation.ready(p,r,6),"party change invalidates confirmation");Preparation.clearReady(p);r.closed=true;h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=40) public static void hiddenCacheRequiresSightAndNeverConsumesFullBagEntitlement(GameTestHelper h){
        var p=AdventureGameTests.player(h);var d=com.tnc.tnc.dungeon.DungeonData.get(p.server);var r=new com.tnc.tnc.dungeon.DungeonData.Run(UUID.randomUUID(),p.getUUID(),178,92,com.tnc.tnc.dungeon.DungeonTheme.ASTRAL);r.floor=1;r.state().built=true;r.state().cleared=255;d.runs.put(r.id,r);var record=d.profile(p.getUUID());record.putUUID("Run",r.id);record.putUUID("CursorRun",r.id);record.putInt("LastFloor",1);var room=r.graph().rooms.get(0);record.putInt("LastRoom",room.id());var pos=com.tnc.tnc.dungeon.DungeonRealm.center(r,room).offset(2,1,2);var level=p.server.getLevel(com.tnc.tnc.dungeon.DungeonRealm.KEY);p.teleportTo(level,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,0,0);com.tnc.tnc.dungeon.DungeonRealm.write(()->level.setBlock(pos,AlchemyContent.HIDDEN_CACHE.defaultBlockState(),3));var state=level.getBlockState(pos);var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.UP,pos,false);var key="Hidden:"+room.id()+":"+p.getUUID();
        state.use(level,p,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(!r.state().events.getBoolean(key),"ordinary vision cannot open hidden cache");com.tnc.tnc.mana.sight.ManaSightServer.subscribe(p,true);for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,64));state.use(level,p,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(!r.state().events.getBoolean(key),"full bag retains claim");p.getInventory().setItem(0,ItemStack.EMPTY);p.getInventory().setItem(1,ItemStack.EMPTY);state.use(level,p,net.minecraft.world.InteractionHand.MAIN_HAND,hit);state.use(level,p,net.minecraft.world.InteractionHand.MAIN_HAND,hit);h.assertTrue(r.state().events.getBoolean(key)&&p.getInventory().countItem(AlchemyContent.POTIONS.get(Elixir.SPRING))==1&&p.getInventory().countItem(com.tnc.tnc.dungeon.DungeonRewards.material(r.theme))==2,"sight opens once with real rewards");r.closed=true;h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=50) public static void ritualRequiresWaterMagicAutomaticFusionAndLidCooking(GameTestHelper h){
        var be=cauldron(h);var p=AdventureGameTests.player(h);be.owner=p.getUUID();var herb=new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(Elixir.SPRING.ingredients.get(0))),5);
        h.assertTrue(!be.insert(herb)&&herb.getCount()==5,"dry pot preserves ingredients");be.addWater();h.assertTrue(be.insert(herb)&&herb.getCount()==4&&!be.insert(herb),"one of each ingredient");for(int i=1;i<3;i++)be.insert(new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(Elixir.SPRING.ingredients.get(i)))));
        h.assertTrue(!be.ignite(false)&&be.fire==0,"ordinary flame refused without any fuel slot requirement");var menu=new AlchemyMenu(4,p.getInventory(),be);h.assertTrue(menu.slots.isEmpty()&&!menu.clickMenuButton(p,0),"book cannot craft or ignite");AlchemyEntity.igniteNear(h.getLevel(),be.getBlockPos(),p);
        for(int i=0;i<Elixir.SPRING.ticks;i++){be.temperature=450;AlchemyEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}h.assertTrue(be.vortex_sync==100&&be.progress==Elixir.SPRING.ticks,"automatic fusion with no stirring or salt");h.assertTrue(be.seal(p)&&be.ready.isEmpty()&&be.sealed,"physical lid locks fusion before cooking");finishCook(h,be);h.assertTrue(be.ready.equals("spring")&&be.water==2,"post-cook creates actual liquid");p.getInventory().clearContent();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.GLASS_BOTTLE,2));be.interact(p,net.minecraft.world.InteractionHand.MAIN_HAND);be.interact(p,net.minecraft.world.InteractionHand.MAIN_HAND);h.assertTrue(p.getInventory().countItem(AlchemyContent.POTIONS.get(Elixir.SPRING))==1&&p.getInventory().countItem(Items.GLASS_BOTTLE)==1&&!be.sealed,"one bottle, one dose, lid opens after collection");h.succeed();
    }
    @GameTest(template="building_test_empty",timeoutTicks=50) public static void tossedHerbsAreOwnerBoundAndUnknownItemsRemain(GameTestHelper h){
        var be=cauldron(h);var p=AdventureGameTests.player(h);var q=AdventureGameTests.player(h);p.setPos(be.getBlockPos().getX()+2,be.getBlockPos().getY(),be.getBlockPos().getZ());q.setPos(p.getX()+1,p.getY(),p.getZ());h.getLevel().addNewPlayer(p);h.getLevel().addNewPlayer(q);be.owner=p.getUUID();h.assertTrue(be.addWater(),"fresh pot accepts water");
        var at=net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()).add(0,.2,0);
        var herb=new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(Elixir.SPRING.ingredients.get(0))),4);
        var item=new net.minecraft.world.entity.item.ItemEntity(h.getLevel(),at.x,at.y,at.z,herb);item.setThrower(q.getUUID());h.getLevel().addFreshEntity(item);
        be.absorbDrops(h.getLevel());h.assertTrue(item.getItem().getCount()==4,"stranger cannot inject ingredients");
        item.setThrower(p.getUUID());h.assertTrue(item.getOwner()==p&&be.mayUse(p),"thrower resolves to live authorized player");be.absorbDrops(h.getLevel());h.assertTrue(item.getItem().getCount()==3&&be.inventory.getItem(0).getCount()==1,"owner toss accepts exactly one: remaining="+item.getItem().getCount()+" stored="+be.inventory.getItem(0).getCount());
        var stone=new net.minecraft.world.entity.item.ItemEntity(h.getLevel(),at.x,at.y,at.z,new ItemStack(Items.DIAMOND));stone.setThrower(p.getUUID());h.getLevel().addFreshEntity(stone);be.absorbDrops(h.getLevel());h.assertTrue(stone.isAlive()&&stone.getItem().getCount()==1,"unrelated valuables remain");
        var saved=be.saveWithoutMetadata();saved.putString("Ready","spring");saved.putInt("Water",2);saved.putBoolean("Sealed",true);saved.putInt("CookTicks",60);var copy=new AlchemyEntity(be.getBlockPos(),be.getBlockState());copy.load(saved);h.assertTrue(copy.ready.equals("spring")&&copy.water==2&&copy.sealed&&copy.cookTicks==60,"ritual state survives serialization");h.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=80) public static void actualFireballCollisionIgnitesOpenPot(GameTestHelper h){
        var be=cauldron(h);var p=AdventureGameTests.player(h);h.getLevel().addNewPlayer(p);be.owner=p.getUUID();be.addWater();
        var fire=new com.tnc.tnc.magic.fire.TNFireBoltEntity(com.tnc.tnc.magic.TNOrbEntities.FIRE_BOLT.get(),h.getLevel());
        fire.configure(p,com.tnc.tnc.magic.fire.FireSpellRules.bolt("fireball"),"fireball",net.minecraft.world.phys.Vec3.atCenterOf(be.getBlockPos()).add(0,0,3),new net.minecraft.world.phys.Vec3(0,0,-1));h.getLevel().addFreshEntity(fire);
        h.runAfterDelay(12,()->{h.assertTrue(be.fire==2&&!fire.isAlive(),"real moving fire spell collides and ignites pot");h.succeed();});
    }

    @GameTest(template="building_test_empty",timeoutTicks=40) public static void collaboratorCreatureTypesAndOldProjectileCoexist(GameTestHelper h){
        h.assertTrue(com.tnc.tnc.dungeon.DungeonContent.BOLT!= (Object)com.tnc.tnc.dungeon.DungeonMobRegistration.BOLT.get(),"separate legacy and collaborator projectile registrations");
        for(var species:com.tnc.tnc.dungeon.DungeonSpecies.values()){
            var mob=com.tnc.tnc.dungeon.DungeonMobRegistration.type(species).get().create(h.getLevel());
            h.assertTrue(mob!=null&&mob.getMaxHealth()>0,"collaborator species and attributes exist: "+species.id);
        }h.succeed();
    }
}
