package com.tnc.tnc.library;

import com.tnc.tnc.adventure.ElementWands;
import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.MagicStone;
import com.tnc.tnc.magic.compat.SpellEngineBridge;
import com.tnc.tnc.magic.free.ElementalIntent;
import com.tnc.tnc.magic.free.EquippedSpellVoice;
import com.tnc.tnc.magic.free.FreeMagicIntent;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

/** A reader can examine a phrase with the same free-magic grammar without casting in the stacks. */
public final class LibraryRehearsal {
    private LibraryRehearsal() {}

    public static String read(String volume, String phrase) {
        return read(null, volume, phrase);
    }

    public static String read(Player reader, String volume, String phrase) {
        if (phrase == null || phrase.isBlank()) return "先写下想试读的咒语。";
        if (phrase.length() > 128) return "咒语过长，请缩短到 128 字以内。";
        if (reader != null) {
            var equipped = EquippedSpellVoice.match(phrase, MagicStone.getOrNull(reader));
            if (equipped.isPresent()) return "已装配技能「" + equipped.get().spell().displayName() + "」会优先响应。";
        }
        Element element = Element.byId(volume);
        if (element == null) element = Element.WATER;
        var six = ElementalIntent.parse(phrase, element);
        if (six.isPresent()) {
            var intent = six.get();
            return intent.description() + " · 需要 " + intent.tier() + " 阶。";
        }
        return FreeMagicIntent.parse(phrase)
                .map(intent -> intent.description() + " · 需要 " + intent.requiredTier() + " 阶。")
                .orElse("这句尚未形成术式。试把书页上的术名念在最后。");
    }

    public static String modifiers(Player player, String phrase) {
        if (phrase.isBlank()) return "";
        if (EquippedSpellVoice.match(phrase, MagicStone.getOrNull(player)).isPresent()) {
            return "固有技能按自身规则施放。";
        }
        var element = com.tnc.tnc.magic.free.ElementalRuntime.context(player);
        int supported = ElementalIntent.parse(phrase, element).map(intent -> intent.ability().supported)
                .orElseGet(() -> FreeMagicIntent.parse(phrase).isPresent() ? 127 : 0);
        String[] names = {"巨大", "急速", "强化", "持久", "震荡", "连续", "齐发"};
        var available = new java.util.ArrayList<String>();
        for (int index = 0; index < names.length; index++) {
            if ((supported & (1 << index)) != 0) available.add(names[index]);
        }
        return available.isEmpty() ? "当前咒词没有可叠加的附加词。" : String.join(" · ", available);
    }

    public static String capacity(Player player, String volume, String phrase) {
        Element element = Element.byId(volume);
        if (player == null || element == null) return "";
        int required = ElementalIntent.parse(phrase, element).map(ElementalIntent.Intent::tier)
                .orElseGet(() -> FreeMagicIntent.parse(phrase).map(FreeMagicIntent.Intent::requiredTier).orElse(0));
        if (required == 0) return "";
        var data = MagicStone.getOrNull(player);
        int affinity = data == null ? 0 : data.maxTierFor(element);
        var item = player.getMainHandItem().getItem();
        int wand = item instanceof ElementWands.Wand staff ? staff.design.tier()
                : item == ForgeRegistries.ITEMS.getValue(SpellEngineBridge.WAND) ? 5 : 0;
        return "需 " + required + " 阶 · 亲和可用 " + affinity + " 阶 · " +
                (wand == 0 ? "未持杖" : "持杖 " + wand + " 阶");
    }
}
