package com.tnc.tnc.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.tnc.tnc.TNMod;

/**
 * 矮人同乡真的能生成、而且各自认得自己的皮肤和剧本。
 *
 * <p>这条测试盯的是"进游戏才炸"的两类问题：
 * <ul>
 *   <li>实体注册了但 {@code EntityAttributeCreationEvent} 里漏了一行 → 生成瞬间抛
 *       "Entity ... has no attributes"；</li>
 *   <li>{@code id()} 写错 → 头顶贴图找不到、右键提示"剧本加载失败"，客户端才会发现。</li>
 * </ul>
 */
@GameTestHolder(TNMod.MODID)
@PrefixGameTestTemplate(false)
public final class DwarfNpcGameTests {

    private DwarfNpcGameTests() {
    }

    @GameTest(template = "building_test_empty", timeoutTicks = 40)
    public static void dwarfSiblingsSpawnWithTheirOwnIdentity(GameTestHelper helper) {
        spawnAndCheck(helper, TNNpcs.DWARF_BROM.get(), "dwarf_brom", 2);
        spawnAndCheck(helper, TNNpcs.DWARF_KADI.get(), "dwarf_kadi", 4);
        spawnAndCheck(helper, TNNpcs.DWARF_ORN.get(), "dwarf_orn", 6);
        spawnAndCheck(helper, TNNpcs.DWARF_TORVI.get(), "dwarf_torvi", 8);
        spawnAndCheck(helper, TNNpcs.DWARF_HARGIN.get(), "dwarf_hargin", 10);
        helper.succeed();
    }

    private static void spawnAndCheck(GameTestHelper helper,
                                      net.minecraft.world.entity.EntityType<? extends DwarfNpcEntity> type,
                                      String expectedId, int x) {
        DwarfNpcEntity npc = helper.spawn(type, new BlockPos(x, 3, 3));
        helper.assertTrue(npc != null, expectedId + " 生成失败");
        helper.assertTrue(expectedId.equals(npc.id()),
                "生成的矮人 id 应该是 " + expectedId + "，实际 " + npc.id());
        helper.assertTrue(expectedId.equals(npc.skinName()),
                "皮肤名要跟着 id 走（现在 " + npc.skinName() + "），否则会贴错皮");
        helper.assertTrue(expectedId.equals(npc.dialogueId().getPath()),
                "剧本 id 要跟着 id 走（现在 " + npc.dialogueId() + "）");
        helper.assertTrue(npc.getHealth() > 0, expectedId + " 生成后应当有血量（属性表已注册）");
    }
}
