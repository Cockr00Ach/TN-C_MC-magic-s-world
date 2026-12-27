package com.tnc.tnc.equipment;

import com.mojang.logging.LogUtils;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import java.lang.reflect.Method;
import java.util.*;

/** Reflection bridge keeps the core mod loadable when Accessories is absent. */
public final class ElementalAccessoryBridge {
    private record Api(Method get, Method containers, Method accessories) {}
    private static final Api API = load();

    private static Api load() {
        if (!ModList.get().isLoaded("accessories")) return null;
        try {
            var cap = Class.forName("io.wispforest.accessories.api.AccessoriesCapability");
            var container = Class.forName("io.wispforest.accessories.api.AccessoriesContainer");
            return new Api(cap.getMethod("get", LivingEntity.class), cap.getMethod("getContainers"), container.getMethod("getAccessories"));
        } catch (ReflectiveOperationException e) {
            LogUtils.getLogger().warn("TN-C could not connect elemental accessory slots", e);
            return null;
        }
    }

    public static List<ElementalAccessoryContent.Definition> equipped(LivingEntity entity) {
        if (API == null) return List.of();
        try {
            Object cap = API.get.invoke(null, entity);
            if (cap == null) return List.of();
            Map<?, ?> groups = (Map<?, ?>) API.containers.invoke(cap);
            var result = new ArrayList<ElementalAccessoryContent.Definition>();
            for (var entry : groups.entrySet()) {
                String key = String.valueOf(entry.getKey());
                var container = (SimpleContainer) API.accessories.invoke(entry.getValue());
                for (int i = 0; i < container.getContainerSize(); i++) {
                    ItemStack stack = container.getItem(i);
                    if (stack.getItem() instanceof ElementalAccessoryItem item && item.definition.slot().key().equals(key)) result.add(item.definition);
                }
            }
            return result;
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return List.of();
        }
    }

    public static boolean has(LivingEntity entity, String id) {
        return equipped(entity).stream().anyMatch(d -> d.id().equals(id));
    }
    private ElementalAccessoryBridge() {}
}
