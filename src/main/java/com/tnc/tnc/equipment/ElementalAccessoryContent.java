package com.tnc.tnc.equipment;

import com.tnc.tnc.magic.Element;
import java.util.*;

/**
 * The new accessory collection.  The old armour relics remain loadable for
 * existing worlds, but they are deliberately absent from this catalogue.
 */
public final class ElementalAccessoryContent {
    public enum Slot {
        HEAD("head", "头饰"), NECKLACE("necklace", "项链"), RING("ring", "戒指");
        private final String key;
        private final String cn;
        Slot(String key, String cn) { this.key = key; this.cn = cn; }
        public String key() { return key; }
        public String cn() { return cn; }
    }

    public record Definition(String id, Element element, int tier, Slot slot,
                             String name, int damagePercent, int penetrationPercent,
                             int resistancePercent, float toughness, boolean immunity,
                             int colour) {
        public String detail() {
            var out = new ArrayList<String>();
            if (damagePercent > 0) out.add("元素伤害 +" + damagePercent + "%");
            if (penetrationPercent > 0) out.add("元素抗性穿透 +" + penetrationPercent + "%");
            if (resistancePercent > 0) out.add("该元素伤害减免 " + resistancePercent + "%");
            if (toughness > 0) out.add("元素韧性 +" + Math.round(toughness * 100) + "%");
            if (immunity) out.add("免疫该元素伤害与对应异常");
            return String.join(" · ", out);
        }
    }

    public static final List<Definition> ALL;
    private static final Map<String, Definition> BY_ID = new LinkedHashMap<>();
    private static final int[] HEAD_DAMAGE = {4, 8, 14, 22, 32};
    private static final int[] NECK_DAMAGE = {0, 2, 4, 6, 9};
    private static final int[] PENETRATION = {3, 6, 10, 16, 24};
    private static final int[] RESISTANCE = {2, 4, 7, 11, 16};
    private static final float[] TOUGHNESS = {.04f, .08f, .14f, .22f, .32f};
    private static final int[] COLOURS = {0x4F9DB6, 0xE85C44, 0xA57BFF, 0xCDECF3, 0x88745C, 0xF8E6A2, 0x5B4A78};

    static {
        var list = new ArrayList<Definition>();
        for (Element element : Element.values()) {
            for (int tier = 1; tier <= 5; tier++) {
                for (Slot slot : Slot.values()) {
                    int damage = slot == Slot.HEAD ? HEAD_DAMAGE[tier - 1] : slot == Slot.NECKLACE ? NECK_DAMAGE[tier - 1] : 0;
                    int penetration = slot == Slot.NECKLACE ? PENETRATION[tier - 1] : 0;
                    int resistance = slot == Slot.RING ? RESISTANCE[tier - 1] : 0;
                    float toughness = slot == Slot.RING ? TOUGHNESS[tier - 1] : 0;
                    boolean immunity = tier == 5;
                    String id = "elemental_" + element.id() + "_" + slot.key() + "_t" + tier;
                    String name = element.cn() + "·" + Element.tierName(tier) + elementAccessoryName(element, slot);
                    var def = new Definition(id, element, tier, slot, name, damage, penetration, resistance, toughness, immunity, COLOURS[element.ordinal()]);
                    list.add(def);
                    BY_ID.put(id, def);
                }
            }
        }
        ALL = List.copyOf(list);
    }

    private static String elementAccessoryName(Element element, Slot slot) {
        return switch (slot) {
            case HEAD -> switch (element) {
                case FIRE -> "焰冠"; case WATER -> "潮冕"; case LIGHTNING -> "天雷冠";
                case WIND -> "岚羽冠"; case EARTH -> "山岳冠"; case LIGHT -> "晨辉冠"; case DARK -> "蚀夜冠";
            };
            case NECKLACE -> switch (element) {
                case FIRE -> "赤烬项链"; case WATER -> "深潮项链"; case LIGHTNING -> "雷纹项链";
                case WIND -> "回风项链"; case EARTH -> "玄岩项链"; case LIGHT -> "日轮项链"; case DARK -> "噬光项链";
            };
            case RING -> switch (element) {
                case FIRE -> "灼脉戒"; case WATER -> "澜心戒"; case LIGHTNING -> "落雷戒";
                case WIND -> "逐风戒"; case EARTH -> "磐石戒"; case LIGHT -> "圣痕戒"; case DARK -> "幽冕戒";
            };
        };
    }

    public static Definition byId(String id) { return BY_ID.get(id); }
    public static boolean isElemental(String id) { return BY_ID.containsKey(id); }
    private ElementalAccessoryContent() {}
}
