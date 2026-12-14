package com.tnc.wonders;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.gametest.*;
import static com.tnc.wonders.Wonders.Kind.*;

@GameTestHolder("tncwonders") @PrefixGameTestTemplate(false)
public final class WonderTests {
    @GameTest(template="empty") public static void den(GameTestHelper h){
        var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,12,2));var m=Fauna.TREASURE_CAT.type.get().create(w);
        m.setPos(Vec3.atBottomCenterOf(p.east()));w.setBlockAndUpdate(p.below(),Blocks.GRASS_BLOCK.defaultBlockState());
        w.setBlockAndUpdate(p,Blocks.CHEST.defaultBlockState());h.assertTrue(!Hollow.deposit(w,m,p),"preserve chest");
        w.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());h.assertTrue(Hollow.deposit(w,m,p),"create den");
        h.assertTrue(w.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity b&&!b.isEmpty(),"loot");
        w.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());h.assertTrue(!Hollow.deposit(w,m,p),"no duplicate loot");h.succeed();
    }
    @GameTest(template="empty") public static void deck(GameTestHelper h){
        var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,12,2));var m=Fauna.OASIS_TURTLE.type.get().create(w);
        m.setPos(Vec3.atBottomCenterOf(p));ShellDeck.follow(m,w);var first=m.tiles.clone();ShellDeck.follow(m,w);
        for(int i=0;i<9;i++){var tile=m.tiles[i];h.assertTrue(tile!=null&&tile==first[i]&&tile.canBeCollidedWith()&&Math.abs(tile.getBoundingBox().maxY-p.getY()-12.96)<.001,"deck "+i);tile.discard();}
        h.succeed();
    }
    @GameTest(template="empty") public static void cavern(GameTestHelper h){
        var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,12,2));
        w.setBlockAndUpdate(p.below(),Blocks.STONE.defaultBlockState());w.setBlockAndUpdate(p,Blocks.CAVE_AIR.defaultBlockState());w.setBlockAndUpdate(p.above(),Blocks.CAVE_AIR.defaultBlockState());for(int i=2;i<=5;i++)w.setBlockAndUpdate(p.above(i),Blocks.STONE.defaultBlockState());
        h.assertTrue(p.equals(WildLife.caveFloor(w,p.above(2))),"floor below ceiling");h.succeed();
    }
    @GameTest(template="empty") public static void caveAirAndBridgeSupport(GameTestHelper h){
        var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,5,2));w.setBlockAndUpdate(p,Blocks.CAVE_AIR.defaultBlockState());
        h.assertTrue(Encounter.temp(w,p,Wonders.LIGHT.get()),"Cave air accepts light");h.assertTrue(w.getBlockState(p).getLightEmission(w,p)==13,"effective light");
        h.assertTrue(!Encounter.temp(w,p,Wonders.LEAF.get()),"occupied position retained");h.succeed();}
    @GameTest(template="empty") public static void protectedOasis(GameTestHelper h){
        var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,8,2));var q=p.east().below();w.setBlockAndUpdate(q.above(),Blocks.AIR.defaultBlockState());w.setBlockAndUpdate(q.below(),Blocks.STONE.defaultBlockState());w.setBlockAndUpdate(q,Blocks.SAND.defaultBlockState());Habitat.Placed.get(w).sand.add(q.asLong());Encounter.oasis(w,p,1);
        h.assertTrue(w.getBlockState(q).is(Blocks.SAND),"protected sand survives");Habitat.Placed.get(w).sand.remove(q.asLong());Encounter.oasis(w,p,1);h.assertTrue(!w.getBlockState(q).is(Blocks.SAND),"natural sand greens");h.succeed();}
    @GameTest(template="empty") public static void faunaTypes(GameTestHelper h){
        var w=h.getLevel();h.assertTrue(Fauna.values().length==19,"all species");
        for(var k:Fauna.values()){var m=k.type.get().create(w);h.assertTrue(m!=null&&m.kind==k&&m.getMaxHealth()>0,k.id);m.show(20);h.assertTrue(m.getEntityData().get(Wildling.SHOW)==1,"sync "+k.id);}
        h.succeed();}
    @GameTest(template="empty") public static void animalWakesLamp(GameTestHelper h){var w=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));w.setBlockAndUpdate(p,Wonders.PLANTS.get(ROCKLAMP).get().defaultBlockState());WildLife.awaken(w,p);h.runAfterDelay(30,()->{h.assertTrue(w.getBlockState(p).getLightEmission(w,p)==14,"light from animal");h.succeed();});}
    @GameTest(template="empty") public static void registryAndPhases(GameTestHelper h){
        for(var k:Wonders.Kind.values()){var b=Wonders.PLANTS.get(k).get();for(int i=0;i<4;i++)h.assertTrue(b.defaultBlockState().setValue(WonderPlant.PHASE,i).getValue(WonderPlant.PHASE)==i,k.id);}
        h.assertTrue(Wonders.PLANTS.size()==27,"twenty-seven species");h.succeed();}
    @GameTest(template="empty") public static void lightAndLatch(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));var b=Wonders.PLANTS.get(ROCKLAMP).get();l.setBlockAndUpdate(p,b.defaultBlockState());h.assertTrue(b.begin(l,p,null,null),"wake");h.assertTrue(!b.begin(l,p,null,null),"no duplicate event");
        h.runAfterDelay(30,()->{var s=l.getBlockState(p);h.assertTrue(s.getLightEmission(l,p)==14,"real torch-level light");h.succeed();});}
    @GameTest(template="empty",timeoutTicks=320) public static void lightTimesOut(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));l.setBlockAndUpdate(p,Wonders.LIGHT.get().defaultBlockState());h.runAfterDelay(175,()->{h.assertTrue(!l.getBlockState(p).is(Wonders.LIGHT.get()),"no persistent light");h.succeed();});}
    @GameTest(template="empty") public static void intactBridge(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(1,3,2));var b=Wonders.PLANTS.get(BRIDGE).get();for(int i=0;i<5;i++)l.setBlockAndUpdate(p.east(i),Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(p,b.defaultBlockState());l.setBlockAndUpdate(p.east(4),b.defaultBlockState());b.begin(l,p,null,null);
        h.runAfterDelay(45,()->{for(int i=1;i<=3;i++)h.assertTrue(l.getBlockState(p.east(i)).is(Wonders.LEAF.get()),"walkable span "+i);h.succeed();});}
    @GameTest(template="empty") public static void noOverwrite(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,3,2));l.setBlockAndUpdate(p,Blocks.CHEST.defaultBlockState());h.assertTrue(!Encounter.temp(l,p,Wonders.LIGHT.get()),"chest preserved");h.succeed();}
    @GameTest(template="empty") public static void gliderNeedsLanding(GameTestHelper h){var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,9,2));for(int i=1;i<=10;i++){l.setBlockAndUpdate(p.east(i),Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(p.east(i).above(),Blocks.AIR.defaultBlockState());l.setBlockAndUpdate(p.east(i).below(),Blocks.AIR.defaultBlockState());}l.setBlockAndUpdate(p.east(6).below(),Blocks.STONE.defaultBlockState());h.assertTrue(p.east(6).equals(Encounter.landing(l,p,new Vec3(1,0,0))),"landing across gap");h.succeed();}
}


