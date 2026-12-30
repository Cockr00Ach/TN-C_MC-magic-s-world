package com.tnc.tnc.warrior;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;

/** Stable visual IDs. The existing edge colour has 24 RGB bits and an unused high byte.
 * Older clients already mask each colour component. No change to packet length or trajectory. */
public enum WarriorWaveStyle {
    SWORD(1, "ashwood_jian", "yue_bronze_jian", "han_iron_jian", "star_rapier",
            "cloudridge_jian", "dragon_sword", "mythic_zhulong", "wind_relic_sword", "bronze_dagger",
            "frostgrave_wither_jian"),
    SABRE(2, "ring_pommel_dao", "willow_leaf_dao", "frost_katana", "bronze_dao", "maledictus_blood_dao"),
    GREAT(3, "bronze_greatsword", "greatsword", "monk_spade", "crimson_warblade", "mythic_sumeru",
            "skyfall_executioner"),
    GUANDAO(4, "crescent_guandao"),
    HAMMER(5, "ironwood_mallet", "hammer", "iron_jian_mace", "earthshaker_hammer",
            "ring_flange_hammer", "thunder_bronze_hammer", "stone_anvil_maul", "mythic_thunder",
            "ignis_solar_maul", "netherite_core_hammer"),
    SPEAR(6, "militia_spear", "qimei_staff", "bronze_spear", "red_tassel_spear",
            "spear", "silver_hook_spear", "coiled_dragon_spear", "mythic_yinglong", "wind_relic_spear",
            "leviathan_tide_spear"),
    HALBERD(7, "bronze_ge_halberd", "single_crescent_halberd", "fangtian_ji",
            "black_iron_halberd", "sky_halberd", "bronze_halberd", "ender_guardian_void_halberd"),
    SCYTHE(8, "field_scythe", "iron_crescent_scythe", "doom_scythe", "white_bone_scythe", "eclipse_scythe",
            "ancient_remnant_bone_scythe"),
    BOW(9, "bow", "storm_bow", "moon_bow", "laminated_horn_bow", "ember_bow", "mythic_solar_bow");

    public record Pattern(WarriorWaveStyle style, int variant) {
        public int pack(int rgb) {
            return (rgb & 0xffffff) | (style.code << 28) | (variant << 24);
        }
    }

    private final int code;
    private final String[] ids;
    private final Pattern plain;
    private static final Pattern[] BY_CODE = new Pattern[256];
    private static final Map<String, Pattern> WEAPONS = new HashMap<>();

    WarriorWaveStyle(int code, String... ids) {
        this.code = code;
        this.ids = ids;
        plain = new Pattern(this, 0);
    }
    static {
        for (var style : values()) {
            BY_CODE[style.code << 4] = style.plain;
            // Append only. The low nibble selects the ornament within a silhouette.
            for (int i = 0; i < style.ids.length; i++) {
                var pattern = new Pattern(style, i + 1);
                BY_CODE[pattern.pack(0) >>> 24] = pattern;
                WEAPONS.put(style.ids[i], pattern);
            }
        }
    }

    public static Pattern unpack(int edge) { return BY_CODE[edge >>> 24]; }
    public static Pattern select(String path, String family) {
        String id = path == null ? "" : path.toLowerCase(Locale.ROOT);
        var known = WEAPONS.get(id);
        if (known != null) return known;
        // Modded weapons are often added after the catalogue. Keep their silhouette
        // recognizable from the item id before falling back to the combo family.
        if (id.contains("scythe") || id.contains("sickle")) return SCYTHE.plain;
        if (id.contains("halberd") || id.contains("fangtian") || id.endsWith("_ji")) return HALBERD.plain;
        if (id.contains("guandao") || id.contains("guan_dao") || id.contains("yanyuedao")) return GUANDAO.plain;
        if (id.contains("dao") || id.contains("sabre") || id.contains("saber") || id.contains("katana")) return SABRE.plain;
        if (id.contains("hammer") || id.contains("mace") || id.contains("maul")) return HAMMER.plain;
        if (id.contains("spear") || id.contains("lance") || id.contains("qiang")) return SPEAR.plain;
        if (id.contains("bow") || id.contains("longbow")) return BOW.plain;
        String branch = family == null ? "" : family.toUpperCase(Locale.ROOT);
        return switch (branch) {
            case "GREATSWORD", "GREAT" -> GREAT.plain;
            case "HAMMER" -> HAMMER.plain;
            case "SPEAR" -> SPEAR.plain;
            case "BOW" -> BOW.plain;
            case "SABRE", "SABER", "DAO" -> SABRE.plain;
            case "GUANDAO" -> GUANDAO.plain;
            case "HALBERD" -> HALBERD.plain;
            case "SCYTHE" -> SCYTHE.plain;
            default -> SWORD.plain;
        };
    }
}
