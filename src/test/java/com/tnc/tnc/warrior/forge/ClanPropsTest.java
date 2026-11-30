package com.tnc.tnc.warrior.forge;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 氏族道具（矿堆 / 煤堆 / 酒桶）的素材体检。
 *
 * <p>装饰方块最容易"做了但没生效"：少 blockstate → 紫黑块；少 item model → 物品栏里是紫黑块；
 * 少 loot table → 挖了什么都不掉；少语言 → 显示 {@code block.tnc.xxx}；少配方 → 生存里拿不到。
 * 这五样一次全查。
 */
class ClanPropsTest {

    private static final String[] PROPS = {
            "dwarf_ore_heap", "dwarf_coal_heap", "dwarf_ale_barrel", "clan_banner"};

    private static String read(String path) throws IOException {
        try (InputStream in = ClanPropsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "缺文件：" + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everyPropBlockHasItsFullAssetChain() throws IOException {
        for (String id : PROPS) {
            String blockstate = read("/assets/tnc/blockstates/" + id + ".json");
            assertTrue(blockstate.contains("tnc:block/" + id), id + " 的 blockstate 没指向自己的模型");

            String blockModel = read("/assets/tnc/models/block/" + id + ".json");
            String itemModel = read("/assets/tnc/models/item/" + id + ".json");
            assertTrue(itemModel.contains("tnc:block/" + id), id + " 的 item model 应该继承方块模型");

            // 模型引用的贴图必须真的存在
            List<String> textures = new ArrayList<>();
            for (String line : blockModel.split("\n")) {
                int idx = line.indexOf("tnc:block/");
                if (idx < 0) {
                    continue;
                }
                String value = line.substring(idx).replaceAll("[\",].*", "").trim();
                if (value.startsWith("tnc:block/")) {
                    textures.add(value.substring("tnc:block/".length()));
                }
            }
            assertTrue(!textures.isEmpty(), id + " 的模型没有引用任何 tnc 贴图");
            for (String texture : textures) {
                read("/assets/tnc/textures/block/" + texture + ".png");
            }
        }
    }

    @Test
    void propsAreShapedBlocksNotPlainCubes() throws IOException {
        // 三件道具都是"有形状的"：矿堆/煤堆是小丘，酒桶有桶沿。
        // 退回 cube_all 的满方块 = 失去体积感，也会挡住走路 —— 这里钉死。
        for (String id : PROPS) {
            String model = read("/assets/tnc/models/block/" + id + ".json");
            assertTrue(model.contains("\"elements\""), id + " 的方块模型没有 elements（退回了满方块）");
            assertTrue(!model.contains("block/cube_all"), id + " 又用回 cube_all 了");
            assertTrue(model.contains("\"from\"") && model.contains("\"faces\""),
                    id + " 的 elements 结构不对（少了 from/faces）");
        }
        // 酒桶必须有桶沿（三个 element 以上），矿堆/煤堆必须是三层小丘
        String barrel = read("/assets/tnc/models/block/dwarf_ale_barrel.json");
        assertTrue(barrel.split("\"from\"", -1).length - 1 >= 3, "酒桶应该有桶身 + 上下桶沿三段");
        for (String heap : new String[]{"dwarf_ore_heap", "dwarf_coal_heap"}) {
            String model = read("/assets/tnc/models/block/" + heap + ".json");
            int parts = model.split("\"from\"", -1).length - 1;
            assertTrue(parts >= 3, heap + " 应该是三层小丘，现在只有 " + parts + " 层");
        }
    }

    @Test
    void everyPropDropsItselfAndIsCraftable() throws IOException {
        for (String id : PROPS) {
            String loot = read("/data/tnc/loot_tables/blocks/" + id + ".json");
            assertTrue(loot.contains("tnc:" + id), id + " 的 loot table 没有掉自己");
            String recipe = read("/data/tnc/recipes/" + id + ".json");
            assertTrue(recipe.contains("tnc:" + id), id + " 的配方产物不对");
        }
    }

    @Test
    void everyPropIsLocalised() throws IOException {
        for (String id : PROPS) {
            for (String lang : new String[]{"zh_cn", "en_us"}) {
                String json = read("/assets/tnc/lang/" + lang + ".json");
                assertTrue(json.contains("\"block.tnc." + id + "\""),
                        lang + " 缺方块名 block.tnc." + id);
            }
        }
    }

    @Test
    void propsAreMinedWithTheRightTool() throws IOException {
        // 石头类进 pickaxe、木头的酒桶进 axe，否则挖起来手感不对（挖掘速度按木头算）
        String pickaxe = read("/data/minecraft/tags/blocks/mineable/pickaxe.json");
        assertTrue(pickaxe.contains("tnc:dwarf_ore_heap"), "矿堆应该算镐类");
        assertTrue(pickaxe.contains("tnc:dwarf_coal_heap"), "煤堆应该算镐类");
        String axe = read("/data/minecraft/tags/blocks/mineable/axe.json");
        assertTrue(axe.contains("tnc:dwarf_ale_barrel"), "酒桶应该算斧类");
        assertTrue(axe.contains("tnc:clan_banner"), "氏族旗应该算斧类");
    }
}
