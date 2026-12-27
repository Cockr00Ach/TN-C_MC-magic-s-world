package com.tnc.tnc.warrior.forge;

import com.tnc.tnc.warrior.WarriorWeaponRanks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** Designs owned by this smithy. The menu, player commissions and furnace all resolve this same list. */
public final class ForgeWeaponCatalog {
    public enum Group {
        JIAN("单手刃", ForgePattern.JIAN),
        HEAVY("重刃", ForgePattern.GUANDAO),
        POLEARM("枪戟长兵", ForgePattern.SPEAR),
        IMPACT("锤锏", ForgePattern.MACE),
        BOW("弓", ForgePattern.SPEAR),
        CROSSBOW("弩", ForgePattern.MACE),
        THROWN("投掷兵器", ForgePattern.JIAN);

        public final String title;
        public final ForgePattern pattern;

        Group(String title, ForgePattern pattern) {
            this.title = title;
            this.pattern = pattern;
        }

        public String title() { return title; }
    }

    public record Entry(ResourceLocation id, Item item, Group group) {
        public int rank() {
            var entry = id.getNamespace().equals("tnc") ? WarriorWeaponRanks.entry(id.getPath()) : null;
            return entry == null ? 0 : entry.rank();
        }
        public Item blank() { return rank()<2 ? null : WarriorForgeContent.CORES[rank()]; }
        public String extraCost() { return rank() < 2 ? "" : " + " + rank() + "级武器胚 ×1"; }
        public ForgePattern pattern() { return group.pattern; }
        public Component title() { return item.getDescription(); }
        public ItemStack newStack() { return item.getDefaultInstance().copyWithCount(1); }
    }

    private record Index(List<Entry> ordered, Map<ResourceLocation, Entry> byId) {}
    private static class Catalog {
        // Resolved on the first smithy interaction, after Forge has bound optional pack items.
        static final Index INDEX = build();
    }

    private ForgeWeaponCatalog() {}

    public static List<Entry> ordered() { return Catalog.INDEX.ordered(); }

    @Nullable
    public static Entry find(@Nullable ResourceLocation id) {
        return id == null ? null : Catalog.INDEX.byId().get(id);
    }

    private static Index build() {
        var designs = new HashMap<ResourceLocation, Entry>();
        for (var rank : WarriorWeaponRanks.catalogue()) {
            // Boss relics deliberately never enter the smithy catalogue. Their only
            // acquisition route is the named boss death roll.
            if (com.tnc.tnc.warrior.BossRelicWeapons.isBossOnly(rank.id())) continue;
            var group = switch (rank.branch()) {
                case LONGSWORD -> Group.JIAN;
                case GREATSWORD, SCYTHE -> Group.HEAVY;
                case SPEAR, HALBERD -> Group.POLEARM;
                case HAMMER -> Group.IMPACT;
                case BOW -> Group.BOW;
            };
            add(designs, "tnc", group, rank.id());
        }
        add(designs, "tnc", Group.JIAN, "bronze_dagger", "bronze_dao", "wind_relic_sword", "living_fish_sword");
        add(designs, "tnc", Group.POLEARM, "bronze_halberd", "wind_relic_spear");
        add(designs, "tnc", Group.CROSSBOW, "rune_crossbow");

        // Five physical weapons in the pack author's separate Elemental Awakening content mod.
        add(designs, "ysjx_weapons", Group.JIAN, "oath_sword", "paladin_sword", "liemo_dagger");
        add(designs, "ysjx_weapons", Group.HEAVY, "battle_axe");
        add(designs, "ysjx_weapons", Group.BOW, "phoenix_god_bow");

        for (String material : List.of("wooden", "stone", "iron", "golden", "diamond", "netherite")) {
            add(designs, "minecraft", Group.JIAN, material + "_sword");
            add(designs, "minecraft", Group.HEAVY, material + "_axe");
        }
        add(designs, "minecraft", Group.BOW, "bow");
        add(designs, "minecraft", Group.CROSSBOW, "crossbow");
        add(designs, "minecraft", Group.THROWN, "trident");

        var entries = new ArrayList<>(designs.values());
        entries.sort(Comparator.comparingInt((Entry e) -> originalIndex(e.id()))
                .thenComparing(Entry::group).thenComparing(e -> e.id().toString()));
        return new Index(List.copyOf(entries), Map.copyOf(designs));
    }

    private static void add(Map<ResourceLocation, Entry> designs, String namespace, Group group, String... paths) {
        for (var path : paths) {
            var id = ResourceLocation.fromNamespaceAndPath(namespace, path);
            if (ForgeRegistries.ITEMS.containsKey(id)) {
                designs.put(id, new Entry(id, ForgeRegistries.ITEMS.getValue(id), group));
            }
        }
    }

    private static int originalIndex(ResourceLocation id) {
        if (id.getNamespace().equals("tnc")) {
            for (var pattern : ForgePattern.values()) {
                if (pattern.item.equals(id.getPath())) return pattern.ordinal();
            }
        }
        return ForgePattern.values().length;
    }
}
