package com.tnc.tnc.warrior;

import com.tnc.tnc.TNMod;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** The only source of the special relic weapons is the named boss death roll. */
@Mod.EventBusSubscriber(modid = TNMod.MODID)
public final class BossRelicWeapons {
    public record Profile(String id, String bossKey, String bossName, WarriorWeaponRanks.Branch branch, int rank,
                          Tier tier, int damage, float speed, int durability, boolean cursed, float chance, String trait) {}

    private static final Map<String, Profile> PROFILES = new LinkedHashMap<>();
    private static final Map<String, Profile> BY_BOSS = new LinkedHashMap<>();

    static {
        add(new Profile("skyfall_executioner", "minecraft:ender_dragon", "末影龙", WarriorWeaponRanks.Branch.GREATSWORD, 5,
                Tiers.NETHERITE, 10, -3.25F, 2400, false, .16F, "斩击命中有概率获得短暂力量"));
        add(new Profile("leviathan_tide_spear", "cataclysm:the_leviathan", "利维坦", WarriorWeaponRanks.Branch.SPEAR, 5,
                Tiers.NETHERITE, 8, -2.45F, 2200, false, .14F, "连续命中时获得短暂速度"));
        add(new Profile("ignis_solar_maul", "cataclysm:ignis", "伊格尼斯", WarriorWeaponRanks.Branch.HAMMER, 5,
                Tiers.NETHERITE, 11, -3.6F, 2500, false, .14F, "重击命中有概率获得短暂抗火"));
        add(new Profile("netherite_core_hammer", "cataclysm:netherite_monstrosity", "下界合金巨兽", WarriorWeaponRanks.Branch.HAMMER, 5,
                Tiers.NETHERITE, 12, -3.8F, 1900, false, .12F, "伤害极高，但挥动极慢"));
        add(new Profile("maledictus_blood_dao", "cataclysm:maledictus", "马勒迪克图斯", WarriorWeaponRanks.Branch.LONGSWORD, 5,
                Tiers.NETHERITE, 13, -2.5F, 720, true, .16F, "每次挥砍都有概率反噬自身"));
        add(new Profile("ancient_remnant_bone_scythe", "cataclysm:ancient_remnant", "远古残骸", WarriorWeaponRanks.Branch.SCYTHE, 5,
                Tiers.DIAMOND, 10, -3.4F, 560, true, .18F, "持握时持续虚弱，耐久极差"));
        add(new Profile("ender_guardian_void_halberd", "cataclysm:ender_guardian", "末影守卫", WarriorWeaponRanks.Branch.HALBERD, 5,
                Tiers.NETHERITE, 12, -3.15F, 820, true, .15F, "高伤害换来虚空诅咒"));
        add(new Profile("frostgrave_wither_jian", "minecraft:wither", "凋灵", WarriorWeaponRanks.Branch.LONGSWORD, 5,
                Tiers.DIAMOND, 9, -2.35F, 680, true, .20F, "伤害稳定，但持握时会削弱力量"));
    }

    private BossRelicWeapons() {}

    private static void add(Profile profile) {
        PROFILES.put(profile.id(), profile);
        BY_BOSS.put(profile.bossKey(), profile);
    }

    public static Profile profile(String id) {
        return PROFILES.get(id);
    }

    public static boolean isBossOnly(String id) {
        return PROFILES.containsKey(id);
    }

    public static Item create(String id) {
        Profile profile = profile(id);
        if (profile == null) throw new IllegalArgumentException("Unknown boss relic: " + id);
        return new BossRelicWeaponItem(profile);
    }

    public static Map<String, Profile> profiles() {
        return Map.copyOf(PROFILES);
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        if (event.getEntity().level().isClientSide()
                || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || player.isCreative() || player.isSpectator()
                || !event.getEntity().level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)) return;
        var key = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntity().getType());
        Profile profile = key == null ? null : BY_BOSS.get(key.toString());
        if (profile == null) return;
        float chance = Math.min(.60F, profile.chance() + event.getLootingLevel() * .035F);
        if (event.getEntity().getRandom().nextFloat() >= chance) return;
        var itemId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(TNMod.MODID, profile.id());
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null) return;
        ItemEntity drop = new ItemEntity(event.getEntity().level(), event.getEntity().getX(),
                event.getEntity().getY() + .35D, event.getEntity().getZ(), new ItemStack(item));
        drop.setGlowingTag(true);
        event.getDrops().add(drop);
    }
}
