package com.tnc.tnc.warrior.forge;

import java.util.List;

/** The guide follows the workpiece from the hearth to the hafting stand. */
public final class ForgeGuidePages {
    private static final List<String> PAGES = List.of(
            """
            第一炉 · 汉式铁剑

            到左边的赤膛炉，拿4块铁锭右键炉口。投进去就开始加热。

            炉上若是别的名字，空手潜行右键空炉，搜「汉式铁剑」选中它。""",
            """
            看火候

            300度以内，游标几乎不动。右键炉旁风箱，一过300度就加速，越热越快。

            随时可取坯。游标压住右侧亮芯时空手右键炉口，火候分最高。""",
            """
            幻兽入炉 · 可选

            约战获胜可得对应幻兽碎片。九枚同种碎片铺满工作台，合成一颗幻兽珠。

            投铁后，首次达到860度前，手持珠子右键炉口。""",
            """
            一坯一珠

            投珠立即消耗，降温或复热都不能换珠。取坯后照常锻造、淬火、装柄。

            成品连招召唤珠中幻兽，替代原幻兽。所有武器共用10秒冷却。""",
            """
            初次上砧

            持热坯右键中间的百锻砧。现在才用到锻造锤。没有锤，去工作台的配方书搜索「锻造锤」，也可以照下页摆。""",
            """
            锻造锤
            工作台按格摆放

            空 铁 铁
            空 棍 铁
            空 棍 空

            铁是铁锭，棍是木棍。
            铁锭3、木棍2，得到锻造锤1把。""",
            """
            把厚处打薄

            对准坯身厚处，持锤按住右键，金带松手。看哪里已经薄了，把下一锤留给厚处。

            普通锤8锤，精工锤10锤。一锤只压薄落点附近。""",
            """
            末锤

            最后一锤落定，坯子立起。覆盖越匀，基础攻击越高。末锤另加攻击，满值会通告。

            空手取坯，持坯右键淬锋槽。""",
            """
            提坯

            空槽添水。持锤潜行右键调姿态，站直按住入水，约4秒到亮芯松手。

            白区一项初级附魔，金带一项较强，亮芯两至三项。先抽兵器适用的附魔，余位从轻身、稳握、护手里补齐。""",
            """
            最终装配

            空手右键水槽取坯。拿着它问布罗姆，或看装配座提示，查这件兵器要哪种柄。下一页有配方。

            想换附魔，先回炉夹出再淬。满意后把柄竖夹在座上，持坯插入。""",
            "工作台做柄件\n\n材料分放两格，位置随意。每次得到一个柄。\n\n"
                    + gripRecipe(ForgePattern.JIAN) + "\n" + gripRecipe(ForgePattern.SPEAR) + "\n"
                    + gripRecipe(ForgePattern.MACE),
            """
            原初·神铸

            火候、覆盖、力度和淬火都满分，末锤又抽中这件兵器的最高值，就能亲自命名。名字和制作者会跟着兵器传下去。"""
    );

    private ForgeGuidePages() {}

    public static List<String> pages() {
        return PAGES;
    }

    public static String gripRecipe(ForgePattern pattern) {
        return switch (pattern) {
            case JIAN -> "剑柄：木棍＋皮革";
            case GUANDAO, SPEAR -> "长柄：两根木棍分放两格";
            case MACE -> "锤柄：木棍＋铁粒";
        };
    }
}
