package com.tnc.tnc.tribe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;

@Mod.EventBusSubscriber(modid="tnc",bus=Mod.EventBusSubscriber.Bus.MOD)
public final class TribeTypes {
    @SubscribeEvent public static void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.ENTITY_TYPES, helper -> {
            for(Role role:Role.values()) {
                ResourceLocation id=new ResourceLocation("tnc",role.id);
                role.type=EntityType.Builder.<Resident>of((type,level)->new Resident(type,level,role),MobCategory.MISC)
                        .sized(role.width,role.height).clientTrackingRange(6).updateInterval(3).fireImmune().build(id.toString());
                helper.register(id,role.type);
            }
        });
    }

    @SubscribeEvent public static void attributes(EntityAttributeCreationEvent event) {
        var attributes=Mob.createMobAttributes().build();
        for(Role role:Role.values())event.put(role.type,attributes);
    }
}
