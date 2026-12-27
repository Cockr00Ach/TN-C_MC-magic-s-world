package com.tnc.tnc.magic.domain;

import com.tnc.tnc.magic.Element;
import com.tnc.tnc.magic.TNEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** Spell IDs stay stable: saved learning, bindings and warrior infusions use these same seven entries. */
public final class DomainSpells {
    public static final String LIGHTNING = "lightning_domain", DARK = "dark_domain", FIRE = "fire_domain",
            WIND = "wind_domain", WATER = "water_domain", EARTH = "earth_domain", LIGHT = "light_domain";
    public static final int DURATION = 600, COOLDOWN = 1800;
    public static final double RADIUS = 7, HEIGHT = 4;
    public static final int REFRESH = 5, BUFF_TICKS = 12, FIRE_INTERVAL = 10, CHARGE_INTERVAL = 40;
    public static final float HEAT = 10, MELEE_BONUS = .30F, MELEE_BONUS_CAP = 12;

    public record Domain(Element element, String path, String name, int colour, String seal) {}

    private static final List<Domain> DOMAINS = List.of(
            new Domain(Element.LIGHTNING, LIGHTNING, "雷霆领域", 0xAD96FF, "storm"),
            new Domain(Element.DARK, DARK, "暗黑领域", 0xA46ACA, "dark"),
            new Domain(Element.FIRE, FIRE, "焚天领域", 0xFF6824, "fire"),
            new Domain(Element.WIND, WIND, "风神领域", 0x68F1BA, "wind"),
            new Domain(Element.WATER, WATER, "深海领域", 0x3CBFFF, "water"),
            new Domain(Element.EARTH, EARTH, "大地领域", 0xEFAD51, "earth"),
            new Domain(Element.LIGHT, LIGHT, "圣光领域", 0xFFEB9C, "light"));

    public static boolean contains(double dx, double dy, double dz) {
        return Math.abs(dy) <= HEIGHT && dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    public static float shieldLimit(int teammates) {
        return Math.min(24, 8 + 4 * Math.max(0, teammates));
    }

    public static float renewShield(float existing, int teammates) {
        return Math.max(existing, Math.min(shieldLimit(teammates), existing + 2 + Math.min(4, teammates)));
    }

    /** 全部领域法术的 path（顺序 = 魔法石「独立」页的显示顺序 ✓）。 */
    public static final List<String> PATHS;

    static {
        List<String> paths = new ArrayList<>();
        for (Domain domain : DOMAINS) {
            paths.add(domain.path());
        }
        PATHS = List.copyOf(paths);
    }

    private DomainSpells() {
    }

    // ------------------------------------------------------------------
    //  查询
    // ------------------------------------------------------------------

    /** 七条领域。 */
    public static List<Domain> domains() {
        return DOMAINS;
    }

    /** 这个 id 是不是领域法术。 */
    public static boolean isDomain(ResourceLocation id) {
        return id != null && byPath(id.getPath()) != null;
    }

    /** 这个 path 是不是领域法术。 */
    public static boolean isDomain(String path) {
        return path != null && byPath(path) != null;
    }

    /** 按 path 找一条领域（找不到返回 {@code null}）。 */
    public static Domain byPath(String path) {
        if (path == null) {
            return null;
        }
        for (Domain domain : DOMAINS) {
            if (domain.path().equals(path)) {
                return domain;
            }
        }
        return null;
    }

    /** 按元素找一条领域（找不到返回 {@code null}）。 */
    public static Domain of(Element element) {
        if (element == null) {
            return null;
        }
        for (Domain domain : DOMAINS) {
            if (domain.element() == element) {
                return domain;
            }
        }
        return null;
    }

    /** 领域法术 → 它属于哪一系（不认识的返回 {@code null}）。 */
    public static Element elementOf(ResourceLocation id) {
        return id == null ? null : elementOf(id.getPath());
    }

    /** 同上，按 path 查。 */
    public static Element elementOf(String path) {
        Domain domain = byPath(path);
        return domain == null ? null : domain.element();
    }

    /** 元素 → 领域法术的 path（不认识的返回 {@code null}）。 */
    public static String pathOf(Element element) {
        Domain domain = of(element);
        return domain == null ? null : domain.path();
    }

    /** 界面上给玩家看的名字。 */
    public static String nameOf(Element element) {
        Domain domain = of(element);
        return domain == null ? "领域" : domain.name();
    }

    // ------------------------------------------------------------------
    //  状态（= 效果）
    // ------------------------------------------------------------------

    /** 玩家现在开着哪个领域：元素 id（{@code "lightning"}…）/ {@code null}（没开）。 */
    public static String activeElementId(Entity entity) {
        for (Domain domain : DOMAINS) {
            MobEffect effect = TNEffects.domainEffect(domain.element());
            if (effect != null && entity instanceof net.minecraft.world.entity.LivingEntity living
                    && living.hasEffect(effect)) {
                return domain.element().id();
            }
        }
        return null;
    }

    /** 同上，但返回领域本体。 */
    public static Domain active(Entity entity) {
        for (Domain domain : DOMAINS) {
            MobEffect effect = TNEffects.domainEffect(domain.element());
            if (effect != null && entity instanceof net.minecraft.world.entity.LivingEntity living
                    && living.hasEffect(effect)) {
                return domain;
            }
        }
        return null;
    }

    /** 同上，但返回元素本体。 */
    public static Element activeElement(Entity entity) {
        Domain domain = active(entity);
        return domain == null ? null : domain.element();
    }
}
