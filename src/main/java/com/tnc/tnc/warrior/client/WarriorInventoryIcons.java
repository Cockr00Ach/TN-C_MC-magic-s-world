package com.tnc.tnc.warrior.client;

import com.tnc.tnc.TNMod;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = TNMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WarriorInventoryIcons {
    private record Icon(ResourceLocation base, List<ResourceLocation> pullStages) {}

    private static final Map<ResourceLocation, Icon> ICONS = new HashMap<>();

    static {
        add(false, "frost_katana", "star_rapier", "dragon_sword", "yue_bronze_jian", "willow_leaf_dao",
            "ring_pommel_dao", "han_iron_jian", "bronze_dao", "bronze_dagger", "bronze_halberd",
            "ashwood_jian", "cloudridge_jian", "greatsword", "crimson_warblade", "doom_scythe",
            "crescent_guandao", "monk_spade", "bronze_greatsword", "field_scythe", "iron_crescent_scythe",
            "white_bone_scythe", "eclipse_scythe", "hammer", "earthshaker_hammer", "iron_jian_mace",
            "ironwood_mallet", "ring_flange_hammer", "thunder_bronze_hammer", "spear", "sky_halberd",
            "fangtian_ji", "red_tassel_spear", "qimei_staff", "bronze_spear", "militia_spear",
            "silver_hook_spear", "coiled_dragon_spear", "bronze_ge_halberd", "single_crescent_halberd",
            "black_iron_halberd");
        add(true, "bow", "moon_bow", "storm_bow", "ember_bow", "laminated_horn_bow");
        // Keep every authored progression weapon on the same icon language. The old
        // hand-maintained list predates the mythic weapons and the stone-anvil maul.
        for (var entry : com.tnc.tnc.warrior.WarriorWeaponRanks.catalogue())
            add(entry.branch() == com.tnc.tnc.warrior.WarriorWeaponRanks.Branch.BOW, entry.id());
        add(false, "stone_anvil_maul", "wind_relic_sword", "wind_relic_spear");
    }

    private WarriorInventoryIcons() {}

    private static ResourceLocation model(String path) {
        return ResourceLocation.fromNamespaceAndPath("tnc", "item/arsenal_icons/" + path);
    }

    private static void add(boolean bow, String... ids) {
        for (String id : ids) {
            List<ResourceLocation> stages = bow ? List.of(model(id + "_pulling_0"),
                model(id + "_pulling_1"), model(id + "_pulling_2")) : List.of();
            ICONS.put(ResourceLocation.fromNamespaceAndPath("tnc", id), new Icon(model(id), stages));
        }
    }

    private static boolean hasStandaloneIcons() {
        return ModList.get().isLoaded("tnc_arsenal_icons");
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        if (hasStandaloneIcons()) return;
        for (Icon icon : ICONS.values()) {
            event.register(icon.base);
            icon.pullStages.forEach(event::register);
        }
    }

    public static BakedModel forStack(BakedModel original, ItemStack stack, @Nullable Level level,
            @Nullable LivingEntity entity, int seed, boolean alreadyResolvedByGui) {
        Icon icon = ICONS.get(ForgeRegistries.ITEMS.getKey(stack.getItem()));
        if (icon == null || hasStandaloneIcons()) return original;
        ModelManager models = Minecraft.getInstance().getModelManager();
        BakedModel base = models.getModel(icon.base);
        if (base == models.getMissingModel() || base == original) return original;
        // Other GUI renderers (e.g. EMI) can call ItemRenderer directly. In the normal path the
        // GuiGraphics hook already resolved the icon using the actual owner and stack seed.
        if (alreadyResolvedByGui) {
            for (ResourceLocation stage : icon.pullStages) {
                if (original == models.getModel(stage) && original != models.getMissingModel()) return original;
            }
        }
        BakedModel result = base.getOverrides().resolve(base, stack,
            level instanceof ClientLevel clientLevel ? clientLevel : null, entity, seed);
        return result == null || result == models.getMissingModel() ? base : result;
    }
}
