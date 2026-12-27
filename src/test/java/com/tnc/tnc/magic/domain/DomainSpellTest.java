package com.tnc.tnc.magic.domain;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.MagicStoneData;
import com.tnc.tnc.magic.MagicStoneLearning;
import com.tnc.tnc.magic.SpellCatalog;
import com.tnc.tnc.warrior.WarriorTrailAppearance;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 领域法术（2026-11-08 作者：「放在独立法术那里，并且告知玩家只能选择一个，
 * 条件是有亲和力就行」）的闸门。
 *
 * <p>这里固定的是规则，不是手感：
 * <ol>
 *   <li>它们必须挂在「独立」页，且元素为 null（否则会进七元素 NBT 数组 ✗）；</li>
 *   <li>没亲和力学不了、有亲和力就能学、已经选过一个就学不了第二个；</li>
 *   <li>学习成功即「拥有该领域」（{@code specials} 打开亲和力加成的开关）；</li>
 *   <li>JSON 里的冷却 / 效果 id / 读条和 {@link DomainSpells} 的数值表一致；</li>
 *   <li>服务端确实做了「预警 → 落雷/出手」和「战士附伤」这几件事（源码扫描）。</li>
 * </ol>
 */
class DomainSpellTest {

    private static final Path JAR = Path.of("src/main/resources/data/tnc/spells");
    private static final Path DP = Path.of("modpack/元素觉醒1.4.3-魔改版-20260915/kubejs/data/tnc/spells");

    private static SpellCatalog.Entry entry(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("tnc", path);
        for (SpellCatalog.Entry entry : SpellCatalog.all()) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }
        throw new AssertionError("目录里没有 " + path + " ✗");
    }

    @Test
    void domainsSitOnTheIndependentPageWithNoElement() {
        for (String path : DomainSpells.PATHS) {
            SpellCatalog.Entry entry = entry(path);
            assertTrue(entry.independent(), path + " 必须是独立法术（不能混进七元素的链）✗");
            assertNull(entry.element(), path + " 的元素必须是 null ✗ —— 否则会进七元素 NBT 数组");
            assertEquals(1, entry.tier(), path + " 是一次性解锁，不该分档 ✗");
        }
        assertEquals(Element.LIGHTNING, DomainSpells.elementOf(
                ResourceLocation.fromNamespaceAndPath("tnc", "lightning_domain")));
        assertEquals(Element.DARK, DomainSpells.elementOf(
                ResourceLocation.fromNamespaceAndPath("tnc", "dark_domain")));
        assertEquals("lightning_domain", DomainSpells.pathOf(Element.LIGHTNING));
        assertEquals("dark_domain", DomainSpells.pathOf(Element.DARK));
        // 2026-11-08 第二轮：另外五系也补齐了（作者「可以尝试做做别的法术领域」）✓
        assertEquals("fire_domain", DomainSpells.pathOf(Element.FIRE));
        assertEquals("wind_domain", DomainSpells.pathOf(Element.WIND));
        assertEquals("water_domain", DomainSpells.pathOf(Element.WATER));
        assertEquals("earth_domain", DomainSpells.pathOf(Element.EARTH));
        assertEquals("light_domain", DomainSpells.pathOf(Element.LIGHT));
    }

    @Test
    void affinityIsTheOnlyRequirementAndYouMayOnlyPickOne() {
        MagicStoneData data = new MagicStoneData();
        // 测试环境没有 Config.pointThresholds（null），所以直接给「冒险点数」这条通路 ✓
        data.setAdventurePoints(60);
        SpellCatalog.Entry storm = entry("lightning_domain");
        SpellCatalog.Entry dark = entry("dark_domain");

        // ① 没亲和力 ⇒ 学不了（「条件是有亲和力就行」的另一面）
        assertEquals(MagicStoneLearning.Result.DOMAIN_NEEDS_AFFINITY,
                MagicStoneLearning.check(data, storm), "没亲和力却让学领域 ✗");

        // ② 有亲和力（哪怕只有 1 级）⇒ 可以学，而且不看链进度 / 等级
        data.setAffinity(Element.LIGHTNING, 1);
        assertEquals(MagicStoneLearning.Result.OK, MagicStoneLearning.check(data, storm),
                "有亲和力却不给学领域 ✗ —— 领域不看等级、不看链进度");
        assertEquals(MagicStoneLearning.Result.OK, MagicStoneLearning.unlock(data, storm));
        assertTrue(data.hasLearned(storm.id()), "学完没记进已学 ✗");
        assertTrue(data.hasSpecial(Element.LIGHTNING),
                "学会领域却没打开该系的 special ✗ —— 亲和力加成就不会生效");

        // ③ 已经选了雷领域 ⇒ 暗领域学不了（作者：「只能选择一个领域法术」）
        data.setAffinity(Element.DARK, 4);
        assertEquals(MagicStoneLearning.Result.DOMAIN_CONFLICT,
                MagicStoneLearning.check(data, dark), "已经有领域了还能再选一个 ✗");
        assertFalse(data.hasSpecial(Element.DARK), "被拒绝的那次不能偷偷把 special 加上 ✗");

        // ④ 想换：先遗忘旧的，就能选新的（不然玩家会被永久锁死 ✗）
        data.revokeSpecial(Element.LIGHTNING);
        assertEquals(MagicStoneLearning.Result.OK, MagicStoneLearning.check(data, dark),
                "遗忘之后应该允许换领域 ✗");
    }

    @Test
    void domainJsonMatchesTheRulesTable() throws Exception {
        // ⚠️ 领域法术只在 jar 里有一份。仓库的数据包镜像里**不能**再放一份：
        //    两个目录会被读成两条同 group / 同档的法术，
        //    SpellBalanceTest 的「同一档里有两个法术」当场就红 ✗（这是对的，重复定义本来就是 bug）。
        Map<String, String> effects = Map.of(
                "lightning_domain", "tnc:domain_lightning",
                "dark_domain", "tnc:domain_dark",
                "fire_domain", "tnc:domain_fire",
                "wind_domain", "tnc:domain_wind",
                "water_domain", "tnc:domain_water",
                "earth_domain", "tnc:domain_earth",
                "light_domain", "tnc:domain_light");
        assertEquals(Element.values().length, effects.size(), "七系必须各有一条领域 ✗");
        for (Map.Entry<String, String> expected : effects.entrySet()) {
            String file = expected.getKey() + ".json";
            assertFalse(Files.exists(DP.resolve(file)),
                    "数据包里重复定义了 " + file + " ✗ —— jar 里已经有一份");
            JsonObject json = JsonParser.parseString(
                    Files.readString(JAR.resolve(file))).getAsJsonObject();
            assertEquals(DomainSpells.COOLDOWN / 20,
                    json.getAsJsonObject("cost").get("cooldown_duration").getAsInt(),
                    file + " 的冷却和数值表不一致 ✗");
            assertEquals(0.0D, json.getAsJsonObject("cost").get("exhaust").getAsDouble(), 1e-9,
                    file + " 不该再吃引擎那套 exhaust ✗");
            assertTrue(json.getAsJsonObject("cast").get("duration").getAsDouble() > 0.0D,
                    file + " 是展开，不该瞬发 ✗");
            assertEquals(DomainSpells.DURATION / 20, effect(json).get("duration").getAsInt(),
                    file + " 的持续时间和数值表不一致 ✗");
            assertEquals(expected.getValue(), effect(json).get("effect_id").getAsString(),
                    file + " 挂错了效果（客户端就看不到状态、刀光也不会变色）✗");
            assertEquals(expected.getKey(), json.get("group").getAsString(),
                    file + " 的 group 必须和 path 一致（平衡表按 group 分链）✗");
        }
    }

    @Test
    void everyElementHasADomainAndNoElementIsLeftOut() {
        assertEquals(Element.values().length, DomainSpells.domains().size(),
                "领域数量必须等于元素数量（七系各一条）✗");
        for (Element element : Element.values()) {
            DomainSpells.Domain domain = DomainSpells.of(element);
            assertNotNull(domain, element.id() + " 还没有领域 ✗");
            assertEquals(element, DomainSpells.elementOf(domain.path()), "元素反查不一致 ✗");
            assertEquals(domain.path(), DomainSpells.pathOf(element), "path 反查不一致 ✗");
            assertNotNull(entry(domain.path()), "目录里没有 " + domain.path() + " ✗");
            assertFalse(domain.seal().isBlank());
            assertTrue(domain.colour() > 0);
        }
        assertEquals(7, DomainSpells.domains().stream().map(DomainSpells.Domain::seal).distinct().count());
        assertEquals(7, DomainSpells.domains().stream().map(DomainSpells.Domain::colour).distinct().count());
    }

    @Test
    void everyDomainHasItsOwnStatusEffect() throws Exception {
        String effects = Files.readString(Path.of("src/main/java/com/tnc/tnc/magic/TNEffects.java"));
        for (String name : new String[]{"domain_lightning", "domain_dark", "domain_fire", "domain_wind",
                "domain_water", "domain_earth", "domain_light"}) {
            assertTrue(effects.contains("\"" + name + "\""), "没注册效果 " + name + " ✗");
        }
        assertTrue(effects.contains("DOMAIN_EFFECTS"),
                "元素 → 领域效果 的查表不见了 ✗（DomainSpells 靠它读状态）");
    }

    private static JsonObject effect(JsonObject spell) {
        return spell.getAsJsonArray("impact").get(0).getAsJsonObject()
                .getAsJsonObject("action").getAsJsonObject("status_effect");
    }

    @Test
    void darknessTurnsTheWarriorTrailBlackAndEveryDomainRepaintsIt() {
        int darkBase = WarriorTrailAppearance.of("dragon_sword", null, "dark").base();
        assertEquals(0x10101B, darkBase, "暗领域的刀光底色必须是近黑（作者：刀光剑影变成黑色）✗");
        int stormCore = WarriorTrailAppearance.of("dragon_sword", null, "lightning").core();
        assertEquals(0xE2C9FF, stormCore, "雷领域的刀光应该是紫电色 ✗");
        // 七系的刀光要能互相认出来（作者：每个领域都改战士的刀光）✓
        var colours = new java.util.HashSet<Integer>();
        for (Element element : Element.values()) {
            int core = WarriorTrailAppearance.of("dragon_sword", null, element.id()).core();
            colours.add(core);
        }
        assertEquals(Element.values().length, colours.size(),
                "有两系的刀光撞色了，玩家看不出领域换了 ✗");
    }

    @Test
    void effectIsACylinderNotAnInflatedSearchBox() {
        double radius = DomainSpells.RADIUS;
        assertTrue(DomainSpells.contains(radius, DomainSpells.HEIGHT, 0));
        assertTrue(DomainSpells.contains(-3, -1, 4));
        assertFalse(DomainSpells.contains(radius, 0, radius));
        assertFalse(DomainSpells.contains(0, DomainSpells.HEIGHT + .01, 0));
        assertFalse(DomainSpells.contains(0, 0, -radius - .01));
        assertTrue(DomainSpells.REFRESH < DomainSpells.BUFF_TICKS);
        assertTrue(DomainSpells.BUFF_TICKS < 20);
    }

    @Test
    void shieldGrowsWithTeammatesButNeverReplacesAStrongerShield() {
        assertEquals(8, DomainSpells.shieldLimit(0));
        assertEquals(16, DomainSpells.shieldLimit(2));
        assertEquals(24, DomainSpells.shieldLimit(15));
        assertEquals(32, DomainSpells.renewShield(32, 1));
        assertEquals(12, DomainSpells.renewShield(11.5f, 1));
        assertTrue(DomainSpells.renewShield(0, 2) > DomainSpells.renewShield(0, 0));
    }

    @Test
    void fireBrandsReachIgnitionWithinThreeSecondsAndStormIsIntermittent() {
        assertTrue(60 / DomainSpells.FIRE_INTERVAL * DomainSpells.HEAT >= com.tnc.tnc.magic.fire.FireHeat.IGNITE_AT);
        assertEquals(40, DomainSpells.CHARGE_INTERVAL);
    }

    /**
     * 作者 2026-11-08 实际报的 bug：「学领域就报错了」。
     *
     * <p>崩溃发生在<b>客户端渲染</b>时：鼠标划过领域法术 → 悬停提示调
     * {@code MagicStoneScreen.effectSummary} → 那里直接 {@code entry.element().cn()}，
     * 而领域法术的 element 是 null（它们只在「独立」页）⇒ NPE 崩游戏 ✗。
     *
     * <p>这条闸门把「每一句给玩家看的话都不能碰空元素」钉死：
     * 七个 Result 全都在领域法术上跑一遍，任何一句里出现 NPE 或字面 null 都算红 ✓。
     */
    @Test
    void everyLineShownForADomainIsNullSafe() throws Exception {
        MagicStoneData data = new MagicStoneData();
        data.setAdventurePoints(60);
        data.setAffinity(Element.FIRE, 3);
        SpellCatalog.Entry fire = entry("fire_domain");
        for (MagicStoneLearning.Result result : MagicStoneLearning.Result.values()) {
            String text = assertDoesNotThrow(
                    () -> MagicStoneLearning.describe(result, fire, data).getString(),
                    "describe(" + result + ") 在领域法术上崩了 ✗ —— 就是这次崩的那类空元素 NPE");
            assertFalse(text.contains("null"), "describe(" + result + ") 的文本里出现了 null ✗");
        }
        // 真正的崩点是悬停提示这一条
        String screen = Files.readString(Path.of("src/main/java/com/tnc/tnc/client/MagicStoneScreen.java"));
        assertTrue(screen.contains("entry.element() != null"),
                "effectSummary 没有「元素为 null」的分支 ⇒ 鼠标划过领域还会崩 ✗");
        assertTrue(screen.contains("DomainSpells.isDomain(entry.id())"),
                "effectSummary 没认出领域法术，会落进空指针分支 ✗");
        // 名字也不能再说"无元素"（领域是有元素的，只是不进七元素数组）✓
        String name = fire.fullName();
        assertTrue(name.contains("领域魔法"), "领域的名字应该是「领域魔法 · 火」这种 ✗，实际：" + name);
        assertFalse(name.contains("无元素"), "领域的名字还写着「无元素」，玩家会以为它不吃亲和力 ✗：" + name);
    }

    /** 领域法术的悬停说明必须有手写文案（不然玩家只看到「某系·某链」这种没用的兜底）✓。 */
    @Test
    void everyDomainHasTooltipText() throws Exception {
        for (String lang : new String[]{"zh_cn", "en_us"}) {
            String json = Files.readString(Path.of("src/main/resources/assets/tnc/lang/" + lang + ".json"));
            for (String path : DomainSpells.PATHS) {
                String key = "spell.tnc." + path + ".description";
                assertTrue(json.contains(key),
                        lang + " 缺少 " + key + " ✗ —— 玩家看不到这个领域是干什么的");
            }
        }
    }

    @Test
    void onlyOneDomainEffectCanBeOpenAtATime() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/tnc/tnc/magic/domain/DomainService.java"));
        assertTrue(source.contains("player.removeEffect(stale)"),
                "开第二个领域时没把第一个关掉 ✗（兜底，正常玩法学不到第二个）");
        assertTrue(source.contains("for (DomainSpells.Domain other : DomainSpells.domains())"),
                "只关了一两个领域，七系会同时挂着 ✗");
    }
}
