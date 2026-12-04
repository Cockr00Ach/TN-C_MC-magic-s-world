package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.adventure.AdventureGameTests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("tncforge")
@PrefixGameTestTemplate(false)
public final class ForgeRangedGameTests {
    private static final BlockPos FIRING_POSITION = new BlockPos(2, 4, 3);
    private static final BlockPos TARGET_POSITION = new BlockPos(5, 4, 3);

    @GameTest(template = "building_test_empty", timeoutTicks = 40)
    public static void physicalShotsKeepTheFiredWeaponAfterSwitchingHands(GameTestHelper h) {
        // GameTest places its structure before its chunk tickets finish enabling entity tracking.
        // In that interval a bow consumes an arrow and posts EntityJoinLevelEvent, but spatial queries find none.
        h.startSequence().thenWaitUntil(() -> {
            requireTracked(h, FIRING_POSITION);
            requireTracked(h, TARGET_POSITION);
        }).thenExecute(() -> verifyShots(h)).thenSucceed();
    }

    private static void requireTracked(GameTestHelper h, BlockPos relativePos) {
        var pos = h.absolutePos(relativePos);
        var level = h.getLevel();
        h.assertTrue(level.isPositionEntityTicking(pos) && level.areEntitiesLoaded(ChunkPos.asLong(pos)),
                "Waiting for entity tracking at " + pos);
    }

    private static void verifyShots(GameTestHelper h) {
        var player = AdventureGameTests.player(h);
        player.setPos(Vec3.atCenterOf(h.absolutePos(FIRING_POSITION)));
        for (var item : new Item[]{Items.BOW, Items.CROSSBOW, Items.TRIDENT}) {
            var ordinary = new ItemStack(item);
            var forged = new ItemStack(item);
            var session = new ForgeSession(ForgePattern.SPEAR);
            session.handForged = true;
            session.shapeScore = 50;
            session.lastBonus = 2;
            ForgeWeaponData.finish(forged, new ItemStack(WarriorForgeContent.BILLET), session);
            float base = shootAndHit(h, player, ordinary, forged.copy());
            float improved = shootAndHit(h, player, forged, ItemStack.EMPTY);
            float expectedBase = item == Items.TRIDENT ? 8 : 2;
            float expectedForged = base * .86f + 2;
            h.assertTrue(base == expectedBase, "Plain " + item + " dealt " + base + ", expected " + expectedBase);
            h.assertTrue(Math.abs(improved - expectedForged) < .001f,
                    "Forged " + item + " dealt " + improved + ", expected " + expectedForged + " from one craft bonus");
        }
    }

    private static float shootAndHit(GameTestHelper h, ServerPlayer player, ItemStack fired, ItemStack heldOnHit) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ARROW, 4));
        player.setItemInHand(InteractionHand.OFF_HAND, fired);
        player.startUsingItem(InteractionHand.OFF_HAND);
        fired.releaseUsing(h.getLevel(), player, fired.getUseDuration() - 40);
        player.stopUsingItem();
        if (fired.getItem() instanceof CrossbowItem) {
            CrossbowItem.performShooting(h.getLevel(), player, InteractionHand.OFF_HAND, fired, 3, 0);
        }
        var shots = h.getLevel().getEntitiesOfClass(AbstractArrow.class, player.getBoundingBox().inflate(4),
                a -> a.getOwner() == player);
        h.assertTrue(shots.size() == 1, "Expected one native shot from " + fired.getItem() + " ("
                + (ForgeWeaponData.quality(fired) == null ? "ordinary" : "forged") + ", off hand) at "
                + player.blockPosition() + ", found " + shots.size() + ", ammo remaining " + player.getMainHandItem().getCount()
                + ", chunk status " + h.getLevel().getChunkAt(player.blockPosition()).getFullStatus());
        var shot = shots.get(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, heldOnHit);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var target = h.spawn(EntityType.POLAR_BEAR, TARGET_POSITION);
        target.setNoAi(true);
        shot.setCritArrow(false);
        shot.setPos(target.getX() - 1.5, target.getY() + .6, target.getZ());
        shot.setDeltaMovement(1, 0, 0);
        float before = target.getHealth();
        shot.tick();
        float damage = before - target.getHealth();
        shot.discard();
        target.discard();
        return damage;
    }
}
