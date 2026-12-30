package com.tnc.tnc.journey;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 开局配点规则（作者 2026-11-15 口述 ＋ 2026-11-25 修正）：
 *
 * <ul>
 *   <li>元素亲和 <b>最多</b> {@code TOTAL = 12} 点，分摊到 7 系，每系 <b>0~6</b></li>
 *   <li><b>可以少于 12 点</b>（作者 2026-11-25：「可以少于12的，不是说非得填满12才能进」）✓</li>
 *   <li>最多只有一个元素到 6；最高亲和 + 战士天赋 ≤ 6；天赋 0~6</li>
 * </ul>
 *
 * <p>这条测试以前钉的是"必须刚好 12 点"，现在改成"**最多** 12 点" ——
 * 因为作者明确说可以不满 ✓（MIN 也从 1 改成了 0 ✗ 别改回去）。
 */
class JourneyProfileRulesTest {

    private static int[] of(int... v) {
        return v;
    }

    @Test
    void defaultsAreLegal() {
        int[] d = JourneyProfileRules.defaults();
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[7],d);
        assertEquals(0,JourneyProfileRules.defaultTalent());
        assertTrue(JourneyProfileRules.sum(d) <= JourneyProfileRules.TOTAL,
                "默认分配不能超过上限 12");
        assertNull(JourneyProfileRules.validate(d, JourneyProfileRules.defaultTalent()),
                "默认配点必须合法，否则玩家一进来就被卡住");
        assertTrue(JourneyProfileRules.max(d) + JourneyProfileRules.defaultTalent()
                <= JourneyProfileRules.BUDGET, "默认配点不能超过预算");
    }

    @Test
    void affinityIsACapNotARequirement() {
        // ★ 2026-11-25：少于 12 点也必须能进 ✓
        assertNull(JourneyProfileRules.validate(of(0, 0, 0, 0, 0, 0, 0), 0),
                "全 0（不点亲和、也不点天赋）必须合法 ✗");
        assertNull(JourneyProfileRules.validate(of(1, 1, 1, 1, 1, 1, 1), 0),
                "只有 7 点也必须合法（可以少于 12）✗");
        assertNull(JourneyProfileRules.validate(of(3, 0, 0, 0, 0, 0, 0), 0),
                "只点一系 3 点也必须合法 ✗");
        assertNull(JourneyProfileRules.validate(of(2, 2, 2, 2, 2, 1, 1), 2), "12 点：合法");
        // 超上限才不合法 ✓
        assertNotNull(JourneyProfileRules.validate(of(3, 3, 3, 3, 3, 1, 1), 0), "15 点：超上限 ✗");
        assertNotNull(JourneyProfileRules.validate(of(2, 2, 2, 2, 2, 2, 1), 0), "13 点：超上限 ✗");
    }

    @Test
    void aSingleSixIsAllowed() {
        assertNull(JourneyProfileRules.validate(of(6, 1, 1, 1, 1, 1, 1), 0),
                "只有一个 6、天赋 0 → 合法（6+0=6 刚好卡住预算）");
        assertNull(JourneyProfileRules.validate(of(6, 0, 0, 0, 0, 0, 0), 0),
                "只点一系到 6、其它全 0 → 合法 ✗");
    }

    @Test
    void twoSixesAreRejected() {
        assertNotNull(JourneyProfileRules.validate(of(6, 6, 1, 1, 1, 1, 1), 0), "两个 6：不合法");
    }

    @Test
    void affinityPlusTalentMustStayWithinBudget() {
        assertNull(JourneyProfileRules.validate(of(4, 2, 2, 1, 1, 1, 1), 2), "4+2=6：刚好卡住上限");
        assertNotNull(JourneyProfileRules.validate(of(5, 2, 1, 1, 1, 1, 1), 2), "5+2=7：超预算");
        assertNotNull(JourneyProfileRules.validate(of(2, 2, 2, 2, 2, 1, 1), 5), "2+5=7：超预算");
    }

    @Test
    void perElementRangeIsZeroToSix() {
        // ★ MIN 从 1 改成 0 ✓
        assertEquals(0, JourneyProfileRules.MIN, "每系最小亲和必须是 0（作者 2026-11-25）✗");
        assertNull(JourneyProfileRules.validate(of(0, 2, 2, 2, 2, 2, 2), 0),
                "有一系是 0 也必须合法 ✗");
        assertNotNull(JourneyProfileRules.validate(of(7, 1, 1, 1, 1, 1, 0), 0), "单系 7 点：不合法");
    }

    @Test
    void talentRangeIsZeroToSix() {
        assertNotNull(JourneyProfileRules.validate(of(2, 2, 2, 2, 2, 1, 1), 7), "天赋 7：不合法");
        assertNotNull(JourneyProfileRules.validate(of(2, 2, 2, 2, 2, 1, 1), -1), "天赋 -1：不合法");
    }

    @Test
    void summaryShowsTheLiveNumbers() {
        String s = JourneyProfileRules.summary(of(2, 2, 2, 2, 2, 1, 1), 2);
        assertTrue(s.contains("12") && s.contains("上限"), "总结要显示已分配/上限");
        assertTrue(s.contains("4 / 6"), "总结要显示 最高+天赋 / 预算");
    }
}
