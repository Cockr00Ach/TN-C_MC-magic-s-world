package com.tnc.tnc.adventure;

import com.tnc.tnc.alchemy.AlchemyContent;
import com.tnc.tnc.journey.CommissionService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncjourney")
@PrefixGameTestTemplate(false)
public final class TavernCommissionWallGameTests {
    @GameTest(template="building_test_empty",timeoutTicks=50)
    public static void previousWallMovesAndTableStepsBecomeFloor(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(6, 3, 5));
        var origin = center.subtract(TavernCommissionWall.LOCAL_CENTER);
        var oldPanels = TavernCommissionWall.panels(origin.offset(TavernCommissionWall.PREVIOUS_CENTER));
        var movedPanels = TavernCommissionWall.panels(center);
        var chair = origin.offset(438, 89, 293);
        var table = origin.offset(438, 90, 292);
        for (var panel : movedPanels) {
            level.setBlock(panel.pos(), Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(panel.pos().relative(TavernCommissionWall.FACING), Blocks.AIR.defaultBlockState(), 3);
            if (panel.number() <= 5) level.setBlock(panel.pos().below(), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
        }
        for (var panel : oldPanels) level.setBlock(panel.pos(), panel.state(), 3);
        level.setBlock(chair, Blocks.SPRUCE_STAIRS.defaultBlockState(), 3);
        level.setBlock(table, Blocks.SPRUCE_STAIRS.defaultBlockState()
                .setValue(net.minecraft.world.level.block.StairBlock.HALF,
                        net.minecraft.world.level.block.state.properties.Half.TOP), 3);
        helper.assertTrue(TavernCommissionWall.place(level, origin, true), "Managed tabletop may be removed from the approach");
        helper.assertTrue(level.getBlockState(table).isAir() && level.getBlockState(chair).is(Blocks.STRIPPED_SPRUCE_WOOD),
                "Table is removed and the former stair is a full floor tile");
        helper.assertTrue(movedPanels.stream().allMatch(panel -> level.getBlockState(panel.pos()) == panel.state()),
                "New panels cover the overlap and attach at the shifted position");
        helper.assertTrue(oldPanels.stream().filter(old -> movedPanels.stream().noneMatch(panel -> panel.pos().equals(old.pos())))
                .allMatch(panel -> level.getBlockState(panel.pos()).isAir()), "No old panels remain in the east-west passage");
        helper.succeed();
    }

    @GameTest(template="building_test_empty",timeoutTicks=50)
    public static void occupiedWallLeavesOldBoardAndEveryOtherTileUntouched(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(3,3,3));
        var panels = TavernCommissionWall.panels(center);
        var origin = center.subtract(TavernCommissionWall.LOCAL_CENTER);
        var former = center.offset(0,0,3);
        var records = new CompoundTag();
        var store = new AdventureSavedData();
        var obstruction = panels.get(panels.size()-1).pos();
        level.setBlock(former,AlchemyContent.BOARD.defaultBlockState(),3);
        for (var panel : panels) {
            level.setBlock(panel.pos(),Blocks.AIR.defaultBlockState(),3);
            level.setBlock(panel.pos().relative(TavernCommissionWall.FACING),Blocks.AIR.defaultBlockState(),3);
            if (panel.number()<=5) level.setBlock(panel.pos().below(),Blocks.OAK_PLANKS.defaultBlockState(),3);
        }
        level.setBlock(obstruction,Blocks.BARREL.defaultBlockState(),3);
        helper.assertTrue(!TownServices.migrateCommissionWall(level,origin,former,records,store),"Obstruction prevents migration");
        helper.assertTrue(level.getBlockState(former).is(AlchemyContent.BOARD)
                &&level.getBlockState(obstruction).is(Blocks.BARREL)
                &&panels.stream().filter(p -> !p.pos().equals(obstruction)).allMatch(p -> level.getBlockState(p.pos()).isAir()),
                "No other panel or original board changes during a refused migration");
        level.setBlock(obstruction,Blocks.AIR.defaultBlockState(),3);
        helper.assertTrue(TownServices.migrateCommissionWall(level,origin,former,records,store),"All twelve panels install once the passage is clear");
        helper.assertTrue(records.getBoolean(TavernCommissionWall.INSTALLED)&&level.getBlockState(former).isAir()
                &&panels.stream().allMatch(p -> level.getBlockState(p.pos())==p.state()),"New board installed and old board retired");
        var player = AdventureGameTests.player(helper);
        player.setPos(center.getX()+.5,center.getY()-1,center.getZ()-1.5);
        var end = panels.get(panels.size()-1).pos();
        helper.assertTrue(CommissionService.openAt(player,end)&&CommissionService.atBoard(player),"The far panel opens and authorizes the existing commission UI");
        helper.succeed();
    }
}
