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

    private static final java.util.concurrent.atomic.AtomicBoolean WARNED=new java.util.concurrent.atomic.AtomicBoolean();
    public static void visit(LivingEntity entity, java.util.function.BiConsumer<String,SimpleContainer> visitor) {
        if (API == null) return;
        try {
            Object cap = API.get.invoke(null, entity);
            if (cap == null) return;
            Map<?, ?> groups = (Map<?, ?>) API.containers.invoke(cap);
            for (var entry : groups.entrySet())
                visitor.accept(String.valueOf(entry.getKey()),(SimpleContainer) API.accessories.invoke(entry.getValue()));
        } catch (ReflectiveOperationException | ClassCastException ex) {
            if(WARNED.compareAndSet(false,true))LogUtils.getLogger().error("Unable to access equipped slots",ex);
        }
    }

    public static List<ElementalAccessoryContent.Definition> equipped(LivingEntity entity) {
        if (!(entity instanceof net.minecraft.world.entity.player.Player)||API==null)return List.of();
        var result = new ArrayList<ElementalAccessoryContent.Definition>();
        visit(entity,(key,container)->{
            for(int i=0;i<container.getContainerSize();i++){
                if(container.getItem(i).getItem() instanceof ElementalAccessoryItem item &&
                        item.definition.slot().container().equals(key))result.add(item.definition);
            }
        });
        return result;
    }

    public static boolean has(LivingEntity entity, String id) {
        return equipped(entity).stream().anyMatch(d -> d.id().equals(id));
    }
    private ElementalAccessoryBridge() {}
}
