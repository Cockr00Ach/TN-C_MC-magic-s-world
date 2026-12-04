package com.tnc.tnc.warrior.forge;

import java.util.Arrays;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeRequenchGameTests {
    private static WarriorForgeEntity station(GameTestHelper h, int x, net.minecraft.world.level.block.Block block) {
        var pos = new BlockPos(x,2,2);
        h.setBlock(pos,block);
        return (WarriorForgeEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    private static void aim(ServerPlayer p, WarriorForgeEntity station) {
        var pos = station.getBlockPos();
        p.setPos(pos.getX()+.5,pos.getY()+2,pos.getZ()+.5);
        p.setXRot(90);
    }

    private static void click(ServerPlayer p, WarriorForgeEntity station) {
        aim(p,station);
        station.interact(p,new BlockHitResult(Vec3.atCenterOf(station.getBlockPos()),Direction.UP,station.getBlockPos(),false));
    }

    @GameTest(template="building_test_empty",timeoutTicks=50)
    public static void reheatedBilletReplacesOnlyItsLastSuccessfulQuench(GameTestHelper h) {
        var maker = com.tnc.tnc.adventure.AdventureGameTests.player(h);
        var visitor = com.tnc.tnc.adventure.AdventureGameTests.player(h);
        var furnace = station(h,2,WarriorForgeContent.HEARTH);
        var bellows = station(h,3,WarriorForgeContent.BELLOWS);
        var bath = station(h,5,WarriorForgeContent.BATH);
        var stand = station(h,7,WarriorForgeContent.PRESS);
        var first = new ForgeSession(ForgePattern.JIAN,ForgeMaterial.RADIANT);
        first.handForged = true;
        first.heat = 750;
        first.firePhase = ForgeSession.FIRE_TARGET;
        first.takeFromFire();
        for (int i=0;i<first.budget;i++) {
            first.activeTicks += 10;
            first.strikeAt((i%8+.5)/8,first.heavyThresholdTicks());
        }
        first.lastBonus = first.bonusForRoll(42);
        first.toQuench();
        var billet = new ItemStack(WarriorForgeContent.BILLET);
        UUID workId = UUID.randomUUID();
        var tag = billet.getOrCreateTag();
        tag.putUUID("Maker",maker.getUUID());
        tag.putString("MakerName",maker.getScoreboardName());
        tag.putUUID("WorkId",workId);
        tag.put(ForgeJobData.KEY,ForgeJobData.save(first));
        maker.setItemInHand(InteractionHand.MAIN_HAND,billet);
        bath.water = 2;
        click(maker,bath);
        maker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        h.assertTrue(bath.beginHold(maker),"Initial quench starts");
        bath.release(maker,65);
        var oldRunes = bath.work.getTag().getList("QuenchRunes",Tag.TAG_COMPOUND).copy();
        double oldScore = bath.session.quenchScore;
        h.assertTrue(oldRunes.size()==1 && bath.water==1,"First bath stores one rune and spends one water");
        maker.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        click(maker,bath);
        h.assertTrue(!furnace.accept(visitor,maker.getMainHandItem()),"A bystander cannot reheat the smith's billet");
        click(maker,furnace);
        WarriorForgeEntity.tick(h.getLevel(),furnace.getBlockPos(),furnace.getBlockState(),furnace);
        click(maker,furnace);
        h.assertTrue(oldRunes.equals(maker.getMainHandItem().getTag().get("QuenchRunes")),
                "A low-temperature reheat retains its enchantments until a successful fresh bath");
        var hot = ForgeJobData.from(maker.getMainHandItem());
        h.assertTrue(hot.stage==ForgeSession.Stage.QUENCHING && hot.reheatingForQuench
                        && hot.heatScore==first.heatScore && hot.quenchScore==oldScore,
                "Extraction goes directly to the bath without rescoring heat");
        click(maker,bath);
        maker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        bath.water = 0;
        h.assertTrue(!bath.beginHold(maker),"A dry bath cannot start a second quench");
        bath.release(maker,80);
        h.assertTrue(bath.water==0 && bath.session.reheatingForQuench && bath.session.quenchScore==oldScore
                        && oldRunes.equals(bath.work.getTag().get("QuenchRunes")),
                "Dry release preserves the billet, previous score and enchantments");
        bath.water = 1;
        h.assertTrue(bath.beginHold(maker),"A reheated billet can enter the bath");
        bath.release(maker,10);
        bath.release(maker,130);
        h.assertTrue(bath.water==1 && bath.session.quenchScore==oldScore && oldRunes.equals(bath.work.getTag().get("QuenchRunes")),
                "Short and cracked attempts preserve water, score and runes");
        maker.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        click(maker,bath);
        click(maker,bath);
        maker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.HAMMER));
        h.assertTrue(bath.beginHold(maker),"The interrupted quench resumes from the transferred billet");
        bath.release(maker,80);
        var updated = bath.work.getTag().getList("QuenchRunes",Tag.TAG_COMPOUND).copy();
        h.assertTrue(bath.water==0 && updated.size()>=2 && updated.size()<=3 && bath.session.quenchScore==100,
                "A precise second quench commits a complete fresh list");
        bath.water = 1;
        bath.release(maker,65);
        h.assertTrue(bath.water==1 && updated.equals(bath.work.getTag().get("QuenchRunes")) && bath.session.quenchScore==100,
                "Duplicate release cannot spend water or refresh the result again");
        maker.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        click(maker,bath);
        var finishedBillet = maker.getMainHandItem();
        maker.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(WarriorForgeContent.SWORD_GRIP));
        click(maker,stand);
        maker.setItemInHand(InteractionHand.MAIN_HAND,finishedBillet);
        click(maker,stand);
        var weapon = maker.getMainHandItem();
        var record = weapon.getTag().getCompound(ForgeWeaponData.KEY);
        var result = ForgeJobData.load(record);
        h.assertTrue(updated.equals(weapon.getEnchantmentTags()) && result.enchantCount==updated.size()
                        && result.quenchScore==100 && result.lastBonus==first.lastBonus && result.heatScore==first.heatScore
                        && result.hammerScore==first.hammerScore && result.shapeScore==first.shapeScore
                        && result.strikeTotal==first.strikeTotal && Arrays.equals(result.worked,first.worked)
                        && result.weaponId().equals(first.weaponId()) && record.getUUID("WeaponId").equals(workId)
                        && record.getUUID("Maker").equals(maker.getUUID()) && result.material==first.material
                        && bath.work.isEmpty() && furnace.work.isEmpty() && stand.work.isEmpty(),
                "Only the new runes reach one assembled weapon; all original craft and ownership survive");
        maker.discard();
        visitor.discard();
        h.succeed();
    }
}
