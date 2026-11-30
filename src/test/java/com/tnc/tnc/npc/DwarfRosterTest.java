package com.tnc.tnc.npc;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/**
 * 矮人同乡的"素材体检"：每个矮人都必须有皮肤、剧本、中英文名和刷怪蛋模型。
 *
 * <p>加一个 NPC 最容易漏的就是这几样，而且漏了都是**静默失败**：
 * 没 256 皮肤 → 模型贴着紫黑块；没剧本 → 右键只有一句"剧本加载失败"；
 * 没中文名 → 头顶显示 {@code entity.tnc.xxx}；没蛋模型 → 物品栏里是紫黑方块。
 * 这些在无头测试里都能查，所以直接钉死。
 */
class DwarfRosterTest {

    /** 四个新矮人（卡瓦自己不算，他早就有自己的一套）。 */
    private static final String[] DWARFS = {
            "dwarf_brom", "dwarf_kadi", "dwarf_orn", "dwarf_torvi", "dwarf_hargin"};

    private static InputStream resource(String path) {
        return DwarfRosterTest.class.getResourceAsStream(path);
    }

    @Test
    void everyDwarfHasBothSkins() throws IOException {
        for (String id : DWARFS) {
            String baked = "/assets/tnc/textures/entity/" + id + "_bedrock.png";
            try (InputStream in = resource(baked)) {
                assertNotNull(in, "缺矮人烘焙皮肤：" + baked);
                BufferedImage image = ImageIO.read(in);
                assertNotNull(image, baked + " 读不出来");
                assertTrue(image.getWidth() == 256 && image.getHeight() == 256,
                        baked + " 应该是 256×256，实际 " + image.getWidth() + "×" + image.getHeight());
            }
            String plain = "/assets/tnc/textures/entity/" + id + ".png";
            try (InputStream in = resource(plain)) {
                assertNotNull(in, "缺兜底皮肤（通用 NPC 渲染器用）：" + plain);
                BufferedImage image = ImageIO.read(in);
                assertNotNull(image, plain + " 读不出来");
                assertTrue(image.getWidth() == 64 && image.getHeight() == 64,
                        plain + " 应该是 64×64，实际 " + image.getWidth() + "×" + image.getHeight());
            }
        }
    }

    @Test
    void everyDwarfHasItsOwnDialogueScript() throws IOException {
        for (String id : DWARFS) {
            String path = "/data/tnc/dialogues/" + id + ".txt";
            try (InputStream in = resource(path)) {
                assertNotNull(in, "缺剧本：" + path);
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(text.contains("@id tnc:" + id),
                        path + " 里的 @id 必须和文件名一致（写成 tnc:" + id + "）");
                assertTrue(text.lines().anyMatch(line -> line.contains("|")),
                        path + " 里至少要有一行 '说话人|台词'");
            }
        }
    }

    @Test
    void everyDwarfHasALocalisedNameAndEgg() throws IOException {
        for (String id : DWARFS) {
            for (String lang : new String[]{"zh_cn", "en_us"}) {
                String path = "/assets/tnc/lang/" + lang + ".json";
                try (InputStream in = resource(path)) {
                    assertNotNull(in, "缺语言文件：" + path);
                    String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    assertTrue(json.contains("\"entity.tnc." + id + "\""),
                            lang + " 缺实体名 entity.tnc." + id);
                    assertTrue(json.contains("\"item.tnc." + id + "_spawn_egg\""),
                            lang + " 缺刷怪蛋名 item.tnc." + id + "_spawn_egg");
                }
            }
            String model = "/assets/tnc/models/item/" + id + "_spawn_egg.json";
            try (InputStream in = resource(model)) {
                assertNotNull(in, "缺刷怪蛋模型：" + model);
                String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(json.contains("template_spawn_egg"),
                        model + " 应该继承 minecraft:item/template_spawn_egg");
            }
        }
    }

    @Test
    void eachDwarfHasItsOwnSilhouetteAndStaysRenderable() throws IOException {
        // 一、四个人必须有各自的几何（不是只换皮）；
        // 二、几何里**不许出现新的骨骼名**：游戏里用的是 HumanoidModel，只画
        //     head/hat/body/armRight/armLeft/legRight/legLeft 这些固定部件，
        //     新开一根 pack/bucket 挂在 root 下是画不出来的（而且不会报错，纯静默）。
        String cavaGeo = read("/assets/tnc/geo/entity/cava.geo.json");
        java.util.Set<String> signatures = new java.util.HashSet<>();
        for (String id : DWARFS) {
            String geo = read("/assets/tnc/geo/entity/" + id + ".geo.json");
            assertTrue(!geo.equals(cavaGeo), id + " 的几何和卡瓦一模一样（只换了皮）");
            assertTrue(signatures.add(geo), id + " 的几何和另一个矮人重复");
            var root = com.google.gson.JsonParser.parseString(geo).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            // smithHammer 是卡瓦手里那把锤子（SmithModel 里单独取出来画的），沿用它是合法的；
            // 除此之外**不许**再出现新骨骼：SmithModel/HumanoidModel 只认这几根。
            java.util.Set<String> allowed = java.util.Set.of("head", "hat", "body",
                    "armRight", "armLeft", "legRight", "legLeft", "smithHammer");
            int cubes = 0;
            for (var element : root.getAsJsonArray("bones")) {
                var bone = element.getAsJsonObject();
                String name = bone.get("name").getAsString();
                assertTrue(allowed.contains(name),
                        id + " 里出现了新骨骼 '" + name + "' —— HumanoidModel 画不到它，等于白加"
                                + "（把方块塞进 body / armLeft 这些已有骨骼里）");
                cubes += bone.getAsJsonArray("cubes").size();
            }
            assertTrue(cubes >= 60, id + " 只有 " + cubes + " 个方块，模型不完整");
        }
    }

    private static String read(String path) throws IOException {
        try (InputStream in = resource(path)) {
            assertNotNull(in, "缺文件：" + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void dwarfsAreNotJustColourSwappedTwins() throws IOException {
        // 四个矮人的烘焙皮肤必须互不相同（否则"多做几个"就是复制粘贴）
        java.util.Set<String> signatures = new java.util.HashSet<>();
        for (String id : DWARFS) {
            try (InputStream in = resource("/assets/tnc/textures/entity/" + id + "_bedrock.png")) {
                assertNotNull(in, "缺皮肤 dwarf " + id);
                BufferedImage image = ImageIO.read(in);
                var builder = new StringBuilder();
                for (int y = 0; y < image.getHeight(); y += 8) {
                    for (int x = 0; x < image.getWidth(); x += 8) {
                        builder.append(Integer.toHexString(image.getRGB(x, y))).append(',');
                    }
                }
                assertTrue(signatures.add(builder.toString()),
                        "矮人 " + id + " 的皮肤和另一个矮人一样，换色没生效");
            }
        }
    }
}
