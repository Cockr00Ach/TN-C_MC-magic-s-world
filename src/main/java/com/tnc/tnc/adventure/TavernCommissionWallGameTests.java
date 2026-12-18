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
